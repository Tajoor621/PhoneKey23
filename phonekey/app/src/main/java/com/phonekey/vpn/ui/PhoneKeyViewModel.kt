package com.phonekey.vpn.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.phonekey.vpn.PhoneKeyApp
import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.data.parser.WireGuardFields
import com.phonekey.vpn.data.vpn.WireGuardConfigErrors
import com.phonekey.vpn.data.store.ProfileRepository
import com.phonekey.vpn.domain.model.AppSettings
import com.phonekey.vpn.domain.model.ProtocolPolicy
import com.phonekey.vpn.domain.model.TunnelStatus
import com.wireguard.config.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.phonekey.vpn.domain.model.VpnProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PhoneKeyViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as PhoneKeyApp).container
    private val bannerFlow = MutableStateFlow<String?>(null)
    private val savedFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    data class PendingDuplicate(val incoming: VpnProfile, val existing: VpnProfile, val notice: String)
    val pendingDuplicate = MutableStateFlow<PendingDuplicate?>(null)
    val fileImportResults = MutableStateFlow<List<String>?>(null)
    private var fileImportBusy = false

    val session = container.vpnRepository.session
    val profiles = container.profileRepository.profiles
    val brokenProfiles = container.profileRepository.broken
    val profilesLoading = container.profileRepository.loading
    val profileError = container.profileRepository.error
    val recoveryAvailable = container.profileRepository.recoveryAvailable
    val settings = container.settingsRepository.settings.catch { note("Could not read saved settings.") }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings(),
    )
    val banner = bannerFlow
    val saved = savedFlow.asSharedFlow()

    val selected = combine(profiles, settings) { list, prefs ->
        list.firstOrNull { it.id == prefs.selectedProfileId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun dismissBanner() {
        bannerFlow.value = null
    }

    fun note(message: String) {
        bannerFlow.value = message
    }

    fun connectSelected() = container.vpnRepository.connectSelected()

    fun disconnect() = container.vpnRepository.disconnect()

    private fun tunnelActive(): Boolean = session.value.let {
        it.status == TunnelStatus.CONNECTED || it.status == TunnelStatus.CONNECTING || it.killSwitchHold || it.reconnecting
    }

    private fun canChangeActive(id: String? = null): Boolean {
        if (!tunnelActive() || (id != null && session.value.profileId != id)) return true
        bannerFlow.value = "Disconnect before changing the active profile."
        return false
    }

    private fun savedSuccessfully(success: Boolean): Boolean {
        if (!success) bannerFlow.value = container.profileRepository.error.value ?: "Could not save profiles."
        return success
    }

    private suspend fun validationError(profile: VpnProfile): String? = withContext(Dispatchers.Default) { try {
        Config.parse(ByteArrayInputStream(
            ConfigTexts.withApplicationFilter(profile.rawConfig, emptyList(), false).toByteArray(Charsets.UTF_8),
        ))
        null
    } catch (error: Exception) {
        WireGuardConfigErrors.describe(error)
    } }

    private suspend fun validate(profile: VpnProfile): Boolean {
        val reason = validationError(profile)
        if (reason != null) note(reason)
        return reason == null
    }

    fun select(id: String) {
        if (!canChangeActive()) return
        viewModelScope.launch {
            val profile = container.profileRepository.find(id) ?: return@launch
            val blocked = ProtocolPolicy.connectBlockReason(profile)
            if (blocked != null) {
                bannerFlow.value = blocked
                return@launch
            }
            saveSettings { it.copy(selectedProfileId = id) }
        }
    }

    fun delete(id: String) {
        if (!canChangeActive(id)) return
        viewModelScope.launch {
            if (!savedSuccessfully(container.profileRepository.delete(id))) return@launch
            saveSettings { prefs ->
                if (prefs.selectedProfileId == id) prefs.copy(selectedProfileId = null) else prefs
            }
        }
    }

    private suspend fun saveSettings(transform: (AppSettings) -> AppSettings): Boolean {
        return try {
            container.settingsRepository.update(transform)
            true
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            note("Could not save settings. Previous settings were kept.")
            false
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { saveSettings(transform) }
    }

    fun recoverProfiles() {
        if (tunnelActive()) {
            note("Disconnect before recovering profile storage.")
            return
        }
        viewModelScope.launch {
            if (!savedSuccessfully(container.profileRepository.recoverUnreadable(confirmed = true))) return@launch
            saveSettings { it.copy(selectedProfileId = null) }
            note("Storage reset after creating a secure backup. Import a new profile.")
        }
    }

    fun importText(text: String, suggestedName: String? = null) {
        viewModelScope.launch {
            val trimmed = text.trim().removePrefix("\uFEFF")
            if (trimmed.startsWith("{") && "\"phonekey\"" in trimmed) {
                importBundle(trimmed)
                return@launch
            }
            val result = ConfigTexts.import(trimmed, suggestedName)
            result.onSuccess { saveNew(it, ConfigTexts.quickDirectiveNotice(ConfigTexts.stripQuickDirectives(trimmed).removed)) }
            result.onFailure { bannerFlow.value = it.message }
        }
    }

    fun importQr(text: String) {
        viewModelScope.launch {
            container.profileRepository.awaitLoaded()
            val result = ConfigTexts.import(text)
            result.onSuccess { profile ->
                val name = ConfigTexts.scannedName(profile, profiles.value.map { it.name })
                saveNew(profile.copy(name = name), ConfigTexts.quickDirectiveNotice(ConfigTexts.stripQuickDirectives(text).removed))
            }.onFailure { note(it.message ?: "Could not read QR config.") }
        }
    }

    fun resolveDuplicate(replace: Boolean) {
        val pending = pendingDuplicate.value ?: return
        pendingDuplicate.value = null
        if (!replace) {
            note("Skipped duplicate profile.")
            return
        }
        if (!canChangeActive(pending.existing.id)) return
        viewModelScope.launch { saveNew(pending.incoming, pending.notice, pending.existing.id) }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                container.profileRepository.awaitLoaded()
                val json = com.phonekey.vpn.data.parser.BundleCodec.export(container.profileRepository.profiles.value)
                withContext(Dispatchers.IO) {
                    val stream = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("Could not open export file.")
                    stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                bannerFlow.value = "Profiles exported. The file contains private keys."
            } catch (_: Exception) {
                bannerFlow.value = "Could not export profiles."
            }
        }
    }

    private suspend fun importBundle(text: String, announce: Boolean = true): String {
        container.profileRepository.awaitLoaded()
        val existing = container.profileRepository.profiles.value.map { it.rawConfig }.toSet()
        val result = com.phonekey.vpn.data.parser.BundleCodec.import(text, existing)
        if (result.isFailure) {
            val reason = result.exceptionOrNull()?.message ?: "Could not import profile list."
            if (announce) note(reason)
            return "Failed: $reason"
        }
        val report = result.getOrThrow()
        var failed = report.failed
        var skipped = report.skipped
        val reasons = linkedSetOf<String>()
        val accepted = mutableListOf<VpnProfile>()
        for (profile in report.profiles) {
            val reason = validationError(profile)
            if (reason != null) {
                failed++; reasons += reason; continue
            }
            when (val saved = container.profileRepository.importProfile(profile)) {
                is ProfileRepository.ImportResult.Saved -> accepted += saved.profile
                is ProfileRepository.ImportResult.Duplicate -> skipped++
                is ProfileRepository.ImportResult.Failed -> { failed++; reasons += saved.reason }
            }
        }
        val selectable = accepted.firstOrNull { ProtocolPolicy.connectBlockReason(it) == null }
        if (selectable != null && !tunnelActive()) saveSettings { it.copy(selectedProfileId = selectable.id) }
        val summary = "Imported ${accepted.size}, skipped $skipped duplicate(s), failed $failed." +
            ConfigTexts.quickDirectiveNotice(report.removedDirectives) +
            if (reasons.isNotEmpty()) " ${reasons.joinToString(" ")}" else ""
        if (announce) {
            note(summary)
            if (accepted.isNotEmpty()) savedFlow.tryEmit(Unit)
        }
        return summary
    }

    private suspend fun readDocument(uri: Uri): Pair<String, String?> = withContext(Dispatchers.IO) {
        require(uri.scheme == "content") { "Only content documents can be imported." }
        val resolver = getApplication<Application>().contentResolver
        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val input = resolver.openInputStream(uri) ?: error("Could not open the selected file.")
        val text = input.use {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = it.read(buffer)
                if (count == -1) break
                require(out.size() + count <= ConfigTexts.MAX_BYTES) { "That file is larger than 1 MB." }
                out.write(buffer, 0, count)
            }
            out.toString(Charsets.UTF_8.name())
        }
        text to name
    }

    fun dismissFileImportResults() { fileImportResults.value = null }

    /** The UI must explicitly confirm before invoking this method, especially
     * when URIs arrived from an exported external intent. */
    fun importUris(uris: List<Uri>, replaceDuplicates: Boolean) {
        if (fileImportBusy || uris.isEmpty()) return
        fileImportBusy = true
        viewModelScope.launch {
            val results = mutableListOf<String>()
            var imported = false
            try {
                for ((index, uri) in uris.distinct().withIndex()) {
                    var display = "Document ${index + 1}"
                    try {
                        val (text, name) = readDocument(uri)
                        if (!name.isNullOrBlank()) display = name.take(160)
                        val raw = text.trim().removePrefix("\uFEFF")
                        if (raw.startsWith("{") && "\"phonekey\"" in raw) {
                            val summary = importBundle(raw, announce = false)
                            results += "$display: $summary"
                            if (summary.startsWith("Imported ") && !summary.startsWith("Imported 0,")) imported = true
                            continue
                        }
                        val parsedResult = ConfigTexts.import(raw, name?.substringBeforeLast('.'))
                        if (parsedResult.isFailure) {
                            results += "$display: Failed — ${parsedResult.exceptionOrNull()?.message ?: "Invalid WireGuard config."}"
                            continue
                        }
                        val parsed = parsedResult.getOrThrow()
                        val error = validationError(parsed)
                        if (error != null) { results += "$display: Failed — $error"; continue }
                        var outcome = container.profileRepository.importProfile(parsed)
                        if (outcome is ProfileRepository.ImportResult.Duplicate && replaceDuplicates) {
                            val existing = outcome.existing
                            if (canChangeActive(existing.id)) outcome = container.profileRepository.importProfile(parsed, existing.id)
                        }
                        when (outcome) {
                            is ProfileRepository.ImportResult.Saved -> {
                                imported = true
                                val savedId = outcome.profile.id
                                if (!tunnelActive()) saveSettings { it.copy(selectedProfileId = savedId) }
                                results += "$display: ${if (outcome.replaced) "Imported (replaced)" else "Imported"}." +
                                    ConfigTexts.quickDirectiveNotice(ConfigTexts.stripQuickDirectives(raw).removed)
                            }
                            is ProfileRepository.ImportResult.Duplicate -> results += "$display: Skipped — duplicate."
                            is ProfileRepository.ImportResult.Failed -> results += "$display: Failed — ${outcome.reason}"
                        }
                    } catch (cancel: kotlinx.coroutines.CancellationException) {
                        throw cancel
                    } catch (error: Exception) {
                        val reason = if (error.message == "That file is larger than 1 MB.") error.message else "Could not read the selected content document."
                        results += "$display: Failed — $reason"
                    }
                }
            } finally {
                fileImportBusy = false
                fileImportResults.value = results.toList()
                if (imported) savedFlow.tryEmit(Unit)
            }
        }
    }

    fun saveManual(name: String, fields: WireGuardFields) {
        viewModelScope.launch {
            val result = ConfigTexts.generateWireGuard(name, fields)
            result.onSuccess { saveNew(it) }
            result.onFailure { bannerFlow.value = it.message }
        }
    }

    fun saveRaw(id: String?, name: String, raw: String) {
        if (id != null && !canChangeActive(id)) return
        viewModelScope.launch {
            val imported = ConfigTexts.import(raw, name.ifBlank { null })
            imported.onFailure {
                bannerFlow.value = it.message
                return@launch
            }
            val parsed = imported.getOrThrow()
            val directiveNotice = ConfigTexts.quickDirectiveNotice(ConfigTexts.stripQuickDirectives(raw).removed)
            if (id == null) {
                saveNew(parsed.copy(name = name.ifBlank { parsed.name }), directiveNotice)
            } else {
                val existing = container.profileRepository.find(id) ?: parsed
                if (!validate(parsed)) return@launch
                if (!savedSuccessfully(container.profileRepository.upsert(
                    parsed.copy(
                        id = id,
                        name = name.ifBlank { parsed.name },
                        createdAt = existing.createdAt,
                        updatedAt = System.currentTimeMillis(),
                    ),
                ))) return@launch
                val selectedSaved = tunnelActive() || saveSettings { it.copy(selectedProfileId = id) }
                bannerFlow.value = (if (selectedSaved) "Profile saved." else "Profile saved, but selection could not be saved.") + directiveNotice
                savedFlow.tryEmit(Unit)
            }
        }
    }

    private suspend fun saveNew(profile: VpnProfile, directiveNotice: String = "", replaceId: String? = null) {
        if (!validate(profile)) return
        if (replaceId != null && !canChangeActive(replaceId)) return
        when (val result = container.profileRepository.importProfile(profile, replaceId)) {
            is ProfileRepository.ImportResult.Duplicate -> pendingDuplicate.value = PendingDuplicate(profile, result.existing, directiveNotice)
            is ProfileRepository.ImportResult.Failed -> note(result.reason)
            is ProfileRepository.ImportResult.Saved -> {
                val saved = result.profile
                val selectedSaved = tunnelActive() || saveSettings { it.copy(selectedProfileId = saved.id) }
                bannerFlow.value = (if (selectedSaved) "${if (result.replaced) "Replaced" else "Saved"} ${saved.name}." else "Profile saved, but selection could not be saved.") + directiveNotice
                savedFlow.tryEmit(Unit)
            }
        }
    }
}
