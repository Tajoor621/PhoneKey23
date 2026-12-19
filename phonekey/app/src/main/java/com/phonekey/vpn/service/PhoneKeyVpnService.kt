package com.phonekey.vpn.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.phonekey.vpn.MainActivity
import com.phonekey.vpn.PhoneKeyApp
import com.phonekey.vpn.R
import com.phonekey.vpn.domain.model.Session
import com.phonekey.vpn.domain.model.TunnelStatus
import com.wireguard.android.backend.GoBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.os.ParcelFileDescriptor
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Foreground [android.net.VpnService] that GoBackend actually drives.
 *
 * GoBackend completes a static future with whichever VpnService instance reaches
 * onCreate first. This subclass is started before setState(), shows the ongoing
 * notification, and is the only VpnService declared in the manifest.
 */
class PhoneKeyVpnService : GoBackend.VpnService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var latest: Session = Session()
    @Volatile private var boundGeneration = 0
    @Volatile private var blackhole: ParcelFileDescriptor? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        startForegroundCompat(buildNotification(latest))
        val app = application as PhoneKeyApp
        scope.launch {
            app.container.vpnRepository.session.collect { session ->
                latest = session
                if (boundGeneration != liveGeneration) return@collect
                val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                manager.notify(NOTIFICATION_ID, buildNotification(session))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val token = intent?.getIntExtra(EXTRA_GENERATION, NO_TOKEN) ?: NO_TOKEN
        val startedByUs = token != NO_TOKEN && token == liveGeneration
        if (token != NO_TOKEN && !startedByUs) {
            startForegroundCompat(buildNotification(latest))
            // An older start intent must not stop a newer, valid VPN service.
            if (boundGeneration != liveGeneration && pendingGeneration == 0) stopQuietly()
            return START_NOT_STICKY
        }
        if (token != NO_TOKEN) {
            boundGeneration = token
            if (pendingGeneration == token) pendingGeneration = 0
        } else if (boundGeneration == 0) {
            boundGeneration = liveGeneration
        }
        // Parent completes GoBackend's service future. Its Always-on check looks for a
        // component whose package is not ours. The system starts Always-on with our
        // component set, so that check does not fire. A start without our generation
        // token is Always-on or a restart after the process died.
        val result = super.onStartCommand(intent, flags, startId)
        startForegroundCompat(buildNotification(latest))
        val boot = intent?.getBooleanExtra(EXTRA_BOOT, false) == true
        if (!startedByUs) {
            (application as PhoneKeyApp).container.vpnRepository.onAlwaysOnTriggered()
        } else if (boot) {
            (application as PhoneKeyApp).container.vpnRepository.connectSelected(serviceAlreadyUp = true)
        }
        return result
    }

    override fun onRevoke() {
        restartOnDestroy = false
        (application as PhoneKeyApp).container.vpnRepository.onVpnRevoked()
        super.onRevoke()
    }

    override fun onDestroy() {
        releaseBlackhole()
        scope.cancel()
        val dying = this
        if (restartOnDestroy) {
            restartOnDestroy = false
            try {
                val token = armStart()
                start(
                    this,
                    Intent(this, PhoneKeyVpnService::class.java)
                        .putExtra(EXTRA_GENERATION, token),
                )
            } catch (_: Exception) {
                // API 31+ can refuse a background start. ensureRunning reports that.
            }
        }
        super.onDestroy()
        if (instance === dying) instance = null
        // GoBackend.VpnService.onDestroy replaces the static service future.
        // If a newer instance already completed that future, the dying instance
        // just wiped it. onStartCommand completes it again with the live service.
        val newer = instance
        if (newer != null && newer !== dying) {
            newer.recompleteFuture()
        }
    }

    private fun recompleteFuture() {
        super.onStartCommand(Intent(this, PhoneKeyVpnService::class.java), 0, 0)
    }

    /** Holds a tunnel that routes everything and forwards nothing. Replaces any WireGuard fd. */
    @Synchronized
    fun engageBlackhole(): Boolean {
        releaseBlackhole()
        if (establishBlackhole(includeIpV6 = true)) return true
        return establishBlackhole(includeIpV6 = false)
    }

    private fun establishBlackhole(includeIpV6: Boolean): Boolean {
        return try {
            val builder = Builder()
                .setSession("PhoneKey block")
                .addAddress("10.255.255.2", 32)
                .addRoute("0.0.0.0", 0)
                .setMtu(1280)
                .setBlocking(true)
            if (includeIpV6) {
                builder.addAddress("fd00:ffff::2", 128)
                builder.addRoute("::", 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setMetered(false)
            blackhole = builder.establish()
            blackhole != null
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun releaseBlackhole() {
        val held = blackhole
        blackhole = null
        runCatching { held?.close() }
    }

    private fun stopQuietly() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(session: Session): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val disconnect = actionPending(ACTION_DISCONNECT, 1)
        val connect = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java)
                .setAction(ACTION_CONNECT)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = session.profileName ?: getString(R.string.app_name)
        val blocking = hasBlackhole()
        val text = when {
            blocking && session.status != TunnelStatus.CONNECTED -> getString(R.string.notif_blocking)
            session.status == TunnelStatus.CONNECTED -> buildString {
                append(getString(R.string.notif_connected))
                append(" · ")
                append(formatRate(session.rxSpeedBps))
                append(" down · ")
                append(formatRate(session.txSpeedBps))
                append(" up")
            }
            session.status == TunnelStatus.CONNECTING ->
                session.message ?: getString(R.string.notif_starting)
            session.status == TunnelStatus.ERROR -> session.message ?: getString(R.string.notif_disconnected)
            else -> getString(R.string.notif_disconnected)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_key)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(
                blocking || session.status == TunnelStatus.CONNECTED || session.status == TunnelStatus.CONNECTING || session.reconnecting,
            )
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (session.status == TunnelStatus.CONNECTED || session.status == TunnelStatus.CONNECTING || blocking || session.reconnecting) {
            builder.addAction(0, getString(R.string.action_disconnect), disconnect)
        } else {
            builder.addAction(0, getString(R.string.action_connect), connect)
        }
        return builder.build()
    }

    private fun actionPending(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, NotificationActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ID = "phonekey_vpn"
        const val ACTION_DISCONNECT = "com.phonekey.vpn.action.DISCONNECT"
        const val ACTION_CONNECT = "com.phonekey.vpn.action.CONNECT"
        const val EXTRA_GENERATION = "generation"
        const val EXTRA_BOOT = "boot"
        private const val NO_TOKEN = -1
        private const val NOTIFICATION_ID = 42
        private const val READY_TIMEOUT_MS = 5_000L

        private val generation = AtomicInteger(0)

        @Volatile
        private var liveGeneration = 0

        @Volatile
        private var instance: PhoneKeyVpnService? = null

        @Volatile
        private var pendingGeneration = 0

        @Volatile
        private var restartOnDestroy = false

        fun restartOnNextDestroy() {
            restartOnDestroy = true
        }

        /** Android 8+ requires startForegroundService. Android 7 only has startService. */
        fun start(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** Call immediately before [start]. */
        fun armStart(): Int {
            val token = generation.incrementAndGet()
            liveGeneration = token
            pendingGeneration = token
            return token
        }

        /**
         * Start this service if GoBackend's future is not pointing at a live instance.
         * Never starts GoBackend.VpnService: that class is removed from the manifest.
         */
        suspend fun ensureRunning(context: android.content.Context): Boolean {
            if (instance?.boundGeneration == liveGeneration) return true
            // A start requested by onDestroy or boot may already be in flight.
            if (pendingGeneration != 0 && pendingGeneration == liveGeneration && awaitReady()) {
                return true
            }
            // Do not reuse a stopped service. It must finish onDestroy before
            // the parent's static GoBackend service future can be replaced.
            val deadline = SystemClock.elapsedRealtime() + READY_TIMEOUT_MS
            while (instance != null && instance?.boundGeneration != liveGeneration) {
                if (SystemClock.elapsedRealtime() >= deadline) return false
                delay(20)
            }
            if (instance?.boundGeneration == liveGeneration) return true
            return try {
                val token = armStart()
                val intent = Intent(context, PhoneKeyVpnService::class.java)
                    .putExtra(EXTRA_GENERATION, token)
                start(context, intent)
                awaitReady()
            } catch (_: Exception) {
                false
            }
        }

        fun currentGeneration(): Int = liveGeneration

        /**
         * Wait until [onDestroy] has started the replacement service.
         * [previousGeneration] is the token from before [restartOnNextDestroy].
         */
        suspend fun awaitRelaunch(previousGeneration: Int): Boolean {
            val start = SystemClock.elapsedRealtime()
            while (SystemClock.elapsedRealtime() - start < 2_000L) {
                val running = instance
                if (liveGeneration != previousGeneration &&
                    running != null &&
                    running.boundGeneration == liveGeneration
                ) {
                    return true
                }
                delay(20)
            }
            return false
        }

        fun requestStop() {
            restartOnDestroy = false
            pendingGeneration = 0
            liveGeneration = generation.incrementAndGet()
            instance?.releaseBlackhole()
            instance?.stopIfStale()
        }

        fun holdBlackhole(): Boolean = instance?.engageBlackhole() == true

        fun releaseBlackhole() {
            instance?.releaseBlackhole()
        }

        fun isBlocking(): Boolean = instance?.hasBlackhole() == true

        private fun PhoneKeyVpnService.stopIfStale() {
            if (boundGeneration != liveGeneration && !hasBlackhole()) stopQuietly()
        }

        private fun PhoneKeyVpnService.hasBlackhole(): Boolean = blackhole != null

        suspend fun awaitReady(): Boolean {
            val start = SystemClock.elapsedRealtime()
            while (SystemClock.elapsedRealtime() - start < READY_TIMEOUT_MS) {
                val running = instance
                if (running != null && running.boundGeneration == liveGeneration) return true
                delay(20)
            }
            val running = instance
            return running != null && running.boundGeneration == liveGeneration
        }

        private fun formatRate(bps: Double): String {
            val value = bps.coerceAtLeast(0.0)
            return when {
                value < 1024 -> String.format(Locale.US, "%.0f B/s", value)
                value < 1024 * 1024 -> String.format(Locale.US, "%.1f KB/s", value / 1024)
                else -> String.format(Locale.US, "%.1f MB/s", value / (1024 * 1024))
            }
        }
    }
}
