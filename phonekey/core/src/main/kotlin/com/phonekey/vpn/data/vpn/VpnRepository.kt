package com.phonekey.vpn.data.vpn

import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.ProfileSource
import com.phonekey.vpn.domain.SettingsSource
import com.phonekey.vpn.domain.TunnelLimits
import com.phonekey.vpn.domain.TunnelMachine
import com.phonekey.vpn.domain.engine.EndpointProber
import com.phonekey.vpn.domain.engine.EngineOptions
import com.phonekey.vpn.domain.engine.TunnelRuntime
import com.phonekey.vpn.domain.engine.VpnEngine
import com.phonekey.vpn.domain.engine.WakeHandle
import com.phonekey.vpn.domain.model.AppSettings
import com.phonekey.vpn.domain.model.Protocol
import com.phonekey.vpn.domain.model.ProtocolPolicy
import com.phonekey.vpn.domain.model.Session
import com.phonekey.vpn.domain.model.TunnelStatus
import com.phonekey.vpn.domain.model.VpnProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One operation owns the native backend and service at a time. A stop request
 * invalidates queued retries and interrupts the handshake wait immediately;
 * the next operation cannot reuse the backend until cleanup has completed.
 */
class VpnRepository(
    private val scope: CoroutineScope,
    private val profiles: ProfileSource,
    private val settings: SettingsSource,
    private val runtime: TunnelRuntime,
    private val probe: EndpointProber = EndpointProber { null },
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
) {
    private val gate = Mutex()
    private val machine = TunnelMachine()
    private val stops = MutableStateFlow(0)
    private val _session = MutableStateFlow(Session())
    val session: StateFlow<Session> = _session.asStateFlow()

    @Volatile private var publishedGeneration = 0
    private var activeEngine: VpnEngine? = null
    private var pollJob: Job? = null
    private var lastConnectionSettings: AppSettings? = null

    private suspend fun connectionSettings(recovering: Boolean): AppSettings {
        return try {
            settings.snapshot().also { lastConnectionSettings = it }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            // During an outage, keep the last successfully read recovery
            // policy. A settings I/O failure must not silently drop the block.
            if (recovering) lastConnectionSettings ?: throw error else throw error
        }
    }

    fun connectSelected(serviceAlreadyUp: Boolean = false) {
        val token = stops.value
        scope.launch { connectAwait(null, serviceAlreadyUp, null, token) }
    }

    suspend fun connectSelectedAndAwait(serviceAlreadyUp: Boolean = false) {
        connectAwait(null, serviceAlreadyUp, null, stops.value)
    }

    fun disconnect() {
        stops.update { it + 1 }
        scope.launch { stop(revoked = false) }
    }

    fun toggle() {
        val current = session.value
        if (current.status == TunnelStatus.CONNECTED ||
            current.status == TunnelStatus.CONNECTING || current.killSwitchHold || current.reconnecting
        ) disconnect() else connectSelected()
    }

    fun onAlwaysOnTriggered() = connectSelected(serviceAlreadyUp = true)

    fun onVpnRevoked() {
        stops.update { it + 1 }
        scope.launch { stop(revoked = true) }
    }

    fun onTunnelDown(profileId: String) {
        val generation = publishedGeneration
        val token = stops.value
        scope.launch { handleDown(profileId, generation, token) }
    }

    private suspend fun connectAwait(
        profileId: String?,
        serviceAlreadyUp: Boolean,
        expectedGeneration: Int?,
        stopToken: Int,
    ) {
        // Do not queue a second Connect behind an in-flight user connect.
        if (expectedGeneration == null && (session.value.status == TunnelStatus.CONNECTED ||
                session.value.status == TunnelStatus.CONNECTING || session.value.reconnecting)) return
        gate.lock()
        var retry: TunnelMachine.Down? = null
        try {
            if (stopped(stopToken)) return
            if (expectedGeneration != null && !machine.isCurrent(expectedGeneration)) return
            if (machine.session.status == TunnelStatus.CONNECTED ||
                machine.session.status == TunnelStatus.CONNECTING ||
                (expectedGeneration == null && machine.session.reconnecting)
            ) return

            val prefs = connectionSettings(expectedGeneration != null)
            if (expectedGeneration != null && !prefs.autoReconnect && !prefs.killSwitch) {
                runtime.releaseBlackhole()
                runtime.stopService()
                machine.disconnect()
                publish()
                return
            }
            val id = profileId ?: prefs.selectedProfileId
            val profile = id?.let { profiles.find(it) }
            val blocked = when {
                id == null -> "Choose a profile first."
                profile == null -> "The selected profile is gone."
                else -> ProtocolPolicy.connectBlockReason(profile)
                    ?: if (prefs.splitTunnelEnabled && prefs.splitIncludeOnly &&
                        prefs.splitTunnelPackages.none { it.isNotBlank() }
                    ) "Select at least one app for include-only split tunneling." else null
            }
            if (blocked != null || profile == null) {
                if (machine.session.killSwitchHold) {
                    // Keep the existing block visible until an explicit Disconnect.
                    machine.noteBlackhole(held = true, terminal = true)
                    publish()
                    return
                }
                machine.failBeforeStart(blocked ?: "Choose a profile first.", profile)
                if (serviceAlreadyUp || expectedGeneration != null) runtime.stopService()
                publish()
                return
            }
            if (stopped(stopToken)) return
            val begin = machine.beginConnect(profile, resetAttempts = expectedGeneration == null)
                as? TunnelMachine.Begin.Started ?: return
            val generation = begin.generation
            publish()
            if (profile.protocol == Protocol.WIREGUARD) launchProbe(profile, generation)

            var wake: WakeHandle? = null
            var engine: VpnEngine? = null
            try {
                wake = runtime.acquireConnectWakeLock()
                val ready = if (serviceAlreadyUp) runtime.awaitServiceReady() else runtime.startServiceAndAwait()
                if (stopped(stopToken)) return
                if (!ready) throw IllegalStateException("VPN service did not start. Open PhoneKey and tap Connect.")
                engine = runtime.engine(profile.protocol)
                // Record before connect: native setup may partially succeed and throw.
                activeEngine = engine
                runtime.releaseBlackhole()
                engine.connect(profile, EngineOptions(
                    packages = if (prefs.splitTunnelEnabled) prefs.splitTunnelPackages else emptyList(),
                    includeOnly = prefs.splitTunnelEnabled && prefs.splitIncludeOnly,
                ))
                if (stopped(stopToken)) return
                machine.noteHandshakeWait()
                publish()
                val ok = awaitHandshakeOrStop(engine, stopToken)
                if (stopped(stopToken)) return
                if (!ok) throw IllegalStateException(
                    "WireGuard started, but no peer handshake was confirmed within 25 seconds. " +
                        "Check the server endpoint, peer keys, UDP port, and server status.",
                )
                machine.markConnected(runtime.now(), null)
                publish()
                startPolling(engine, profile.id, generation, ConfigTexts.handshakeStaleAfterMs(profile.rawConfig))
            } catch (cancel: CancellationException) {
                withContext(NonCancellable) {
                    cleanUp(engine, restart = false)
                    runtime.stopService()
                    machine.disconnect()
                    publish()
                }
                throw cancel
            } catch (error: Exception) {
                if (stopped(stopToken)) return
                val recovery = expectedGeneration != null && (prefs.killSwitch || prefs.autoReconnect)
                retry = if (recovery) machine.onReconnectAttemptFailed(prefs.killSwitch, false, prefs.autoReconnect) else null
                if (retry == null) machine.fail(error.message ?: "Could not connect.")
                cleanUp(engine, restart = retry?.reconnect == true || (recovery && prefs.killSwitch))
                if (recovery && prefs.killSwitch && retry != null && !stopped(stopToken)) {
                    val held = runtime.startServiceAndAwait() && runtime.holdBlackhole()
                    machine.noteBlackhole(held, terminal = retry?.reconnect != true)
                    if (!held && retry?.reconnect != true) runtime.stopService()
                } else if (retry?.reconnect != true || stopped(stopToken)) {
                    runtime.stopService()
                }
                publish()
            } finally {
                wake?.release()
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            if (!stopped(stopToken) && machine.session.status != TunnelStatus.CONNECTED) {
                machine.fail("Could not read settings or start the VPN. Check your profile and try again.")
                cleanUp(activeEngine, restart = false)
                runtime.stopService()
                publish()
            }
        } finally {
            gate.unlock()
        }
        retry?.takeIf { it.reconnect }?.let { retryAfter(it, stopToken) }
    }

    private suspend fun awaitHandshakeOrStop(engine: VpnEngine, token: Int): Boolean = coroutineScope {
        val handshake = async { engine.awaitConnection(TunnelLimits.HANDSHAKE_TIMEOUT_MS) }
        val stop = async { stops.first { it != token } }
        try {
            select {
                handshake.onAwait { it }
                stop.onAwait { false }
            }
        } finally {
            handshake.cancel()
            stop.cancel()
        }
    }

    private fun launchProbe(profile: VpnProfile, generation: Int) {
        scope.launch {
            val host = try {
                withTimeoutOrNull(TunnelLimits.PROBE_TIMEOUT_MS) { probe.unresolvedHost(profile.rawConfig) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                null
            }
            if (host.isNullOrBlank()) return@launch
            gate.withLock {
                if (!machine.isCurrent(generation)) return@withLock
                machine.noteAdvisory(profile.id, host)
                publish()
            }
        }
    }

    private suspend fun handleDown(profileId: String, generation: Int, token: Int) {
        val decision = gate.withLock {
            if (stopped(token) || !machine.isCurrent(generation)) return@withLock null
            val prefs = connectionSettings(recovering = true)
            val down = machine.onTunnelDown(profileId, prefs.killSwitch, false, prefs.autoReconnect) ?: return@withLock null
            stopPolling()
            publish()
            cleanUp(activeEngine, restart = prefs.killSwitch || down.reconnect)
            if (prefs.killSwitch && !stopped(token)) {
                val held = runtime.startServiceAndAwait() && runtime.holdBlackhole()
                machine.noteBlackhole(held, terminal = !down.reconnect)
                if (!held && !down.reconnect) runtime.stopService()
            } else if (!down.reconnect || stopped(token)) {
                runtime.stopService()
            }
            publish()
            down
        } ?: return
        if (decision.reconnect) retryAfter(decision, token)
    }

    private suspend fun retryAfter(decision: TunnelMachine.Down, token: Int) {
        sleeper(decision.delayMs)
        if (!stopped(token)) connectAwait(decision.profileId, false, decision.generation, token)
    }

    private suspend fun cleanUp(engine: VpnEngine?, restart: Boolean) {
        if (restart) runCatching { engine?.prepareForRelaunch() }
        runCatching { engine?.disconnect() }
        if (activeEngine === engine) activeEngine = null
    }

    private fun stopped(token: Int): Boolean = stops.value != token

    private suspend fun stop(revoked: Boolean) {
        gate.withLock {
            stopPolling()
            runtime.releaseBlackhole()
            cleanUp(activeEngine, restart = false)
            runtime.stopService()
            if (revoked) machine.onRevoked() else machine.disconnect()
            publish()
        }
    }

    private fun publish() {
        publishedGeneration = machine.generation
        val previous = _session.value
        val next = machine.session
        _session.value = if (next.status == TunnelStatus.CONNECTED &&
            next.sinceEpochMs == previous.sinceEpochMs && next.profileId == previous.profileId
        ) next.copy(
            rxBytes = previous.rxBytes, txBytes = previous.txBytes,
            rxSpeedBps = previous.rxSpeedBps, txSpeedBps = previous.txSpeedBps,
        ) else next
    }

    private fun startPolling(engine: VpnEngine, profileId: String, generation: Int, staleAfterMs: Long) {
        stopPolling()
        val token = stops.value
        pollJob = scope.launch {
            var lastRx = 0L
            var lastTx = 0L
            var lastSampleAt = 0L
            var missed = 0
            while (isActive) {
                delay(1_000)
                val dropped = gate.withLock {
                    if (stopped(token) || !machine.isCurrent(generation) ||
                        machine.session.status != TunnelStatus.CONNECTED
                    ) return@withLock false
                    val now = runtime.now()
                    val latest = engine.latestHandshakeEpochMillis()
                    val snap = engine.snapshot()
                    missed = if (snap == null || latest <= 0L) missed + 1 else 0
                    // Keepalives ensure an endpoint configured for this client is
                    // periodically contacted. Do not claim a dead peer is connected.
                    if (missed >= 5 || (latest > 0L && now - latest > staleAfterMs)) {
                        return@withLock true
                    }
                    if (snap != null) {
                        val seconds = ((now - lastSampleAt).coerceAtLeast(1L)) / 1000.0
                        val rx = if (lastSampleAt == 0L) 0.0 else ((snap.rxBytes - lastRx) / seconds).coerceAtLeast(0.0)
                        val tx = if (lastSampleAt == 0L) 0.0 else ((snap.txBytes - lastTx) / seconds).coerceAtLeast(0.0)
                        lastRx = snap.rxBytes
                        lastTx = snap.txBytes
                        lastSampleAt = now
                        _session.update { it.copy(rxBytes = snap.rxBytes, txBytes = snap.txBytes, rxSpeedBps = rx, txSpeedBps = tx) }
                    }
                    false
                }
                if (dropped) {
                    // The down path cancels polling; run it independently.
                    scope.launch { handleDown(profileId, generation, token) }
                    return@launch
                }
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }
}
