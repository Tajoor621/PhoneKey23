package com.phonekey.vpn.data.store

import com.phonekey.vpn.domain.ProfileSource
import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.model.VpnProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import java.util.UUID

/**
 * Profile list sealed at rest. Load runs on [scope], not on the caller of the
 * constructor, so Application.onCreate does not decrypt on the main thread.
 *
 * An unreadable file is never overwritten without explicit, confirmed recovery.
 * Undecryptable entries are preserved; prior storage is backed up in an outer
 * encrypted envelope before the first later write.
 */
class ProfileRepository(
    private val file: File,
    private val scope: CoroutineScope,
    private val sealer: ProfileSealer,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val syncFile: (FileOutputStream) -> Unit = { it.fd.sync() },
) : ProfileSource {
    private val gate = Mutex()
    private val _profiles = MutableStateFlow<List<VpnProfile>>(emptyList())
    private val _broken = MutableStateFlow<List<BrokenProfile>>(emptyList())
    private val _loading = MutableStateFlow(true)
    private val _error = MutableStateFlow<String?>(null)
    private val _recoveryAvailable = MutableStateFlow(false)
    val profiles: StateFlow<List<VpnProfile>> = _profiles.asStateFlow()
    val broken: StateFlow<List<BrokenProfile>> = _broken.asStateFlow()
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    val error: StateFlow<String?> = _error.asStateFlow()
    val recoveryAvailable: StateFlow<Boolean> = _recoveryAvailable.asStateFlow()

    private var preserved: List<com.google.gson.JsonObject> = emptyList()
    private var unreadableFile = false
    private var backedUp = false
    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch { reload() }
    }

    suspend fun awaitLoaded() {
        loaded.await()
    }

    override suspend fun find(id: String): VpnProfile? {
        awaitLoaded()
        return _profiles.value.firstOrNull { it.id == id }
    }

    sealed interface ImportResult {
        data class Saved(val profile: VpnProfile, val replaced: Boolean) : ImportResult
        data class Duplicate(val existing: VpnProfile) : ImportResult
        data class Failed(val reason: String) : ImportResult
    }

    /** Atomically check identity and save. Replacing requires the exact id the
     * user saw; concurrent imports cannot silently replace another profile. */
    suspend fun importProfile(profile: VpnProfile, replaceId: String? = null): ImportResult {
        awaitLoaded()
        return gate.withLock {
            if (unreadableFile) return@withLock ImportResult.Failed("Profile storage is unreadable.")
            val identity = ConfigTexts.configIdentity(profile.rawConfig)
            val duplicate = _profiles.value.firstOrNull { ConfigTexts.configIdentity(it.rawConfig) == identity }
            if (duplicate != null && duplicate.id != replaceId) return@withLock ImportResult.Duplicate(duplicate)
            if (replaceId != null && duplicate == null) return@withLock ImportResult.Failed("Matching profile changed. Import again.")
            val replacement = if (duplicate != null) profile.copy(
                id = duplicate.id, createdAt = duplicate.createdAt, updatedAt = System.currentTimeMillis(),
            ) else profile
            val next = listOf(replacement) + _profiles.value.filterNot { it.id == replacement.id }
            try {
                writeUnlocked(next)
                _profiles.value = next
                if (_broken.value.isEmpty()) _error.value = null
                ImportResult.Saved(replacement, duplicate != null)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                val reason = "Could not save encrypted profiles. The previous file was kept."
                _error.value = reason
                ImportResult.Failed(reason)
            }
        }
    }

    suspend fun upsert(profile: VpnProfile): Boolean = upsertAll(listOf(profile))

    suspend fun upsertAll(incoming: List<VpnProfile>): Boolean = mutate { list ->
        incoming.forEach { profile ->
            val index = list.indexOfFirst { it.id == profile.id }
            if (index >= 0) list[index] = profile else list.add(0, profile)
        }
    }

    suspend fun delete(id: String) = mutate { list ->
        list.removeAll { it.id == id }
    }

    private suspend fun reload() {
        try {
            val original = withContext(io) { if (file.exists()) file.readText() else null }
            val parsed = withContext(io) { ProfileDocuments.parse(original ?: "[]", sealer) }
            gate.withLock {
                preserved = parsed.preserved
                unreadableFile = parsed.unreadableFile
                _recoveryAvailable.value = unreadableFile
                _profiles.value = parsed.profiles
                _broken.value = parsed.broken
                _error.value = parsed.error
                if (!unreadableFile && original != null && parsed.needsMigration) {
                    writeUnlocked(parsed.profiles)
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            unreadableFile = true
            _recoveryAvailable.value = true
            _error.value = "Profile storage could not be opened or encrypted. The existing file was kept."
        } finally {
            _loading.value = false
            loaded.complete(Unit)
        }
    }

    private suspend fun mutate(block: (MutableList<VpnProfile>) -> Unit): Boolean {
        awaitLoaded()
        return gate.withLock {
            if (unreadableFile) {
                _error.value = "profiles.json could not be read, so it was not overwritten."
                return@withLock false
            }
            val next = _profiles.value.toMutableList()
            block(next)
            try {
                writeUnlocked(next)
                _profiles.value = next.toList()
                if (_broken.value.isEmpty()) _error.value = null
                true
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _error.value = "Could not save encrypted profiles. The previous file was kept."
                false
            }
        }
    }

    /** Explicitly confirmed recovery never replaces the only copy. If
     * encryption, fsync or backup creation fails, leave the original alone. */
    suspend fun recoverUnreadable(confirmed: Boolean): Boolean {
        if (!confirmed) return false
        awaitLoaded()
        return gate.withLock {
            if (!unreadableFile || !file.exists()) return@withLock false
            try {
                withContext(io) {
                    backupBytes(file.readBytes())
                    writeAtomic(file, "[]")
                }
                unreadableFile = false
                _recoveryAvailable.value = false
                backedUp = false
                preserved = emptyList()
                _profiles.value = emptyList()
                _broken.value = emptyList()
                _error.value = null
                true
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _error.value = "Could not create a secure recovery backup. The original file was kept."
                false
            }
        }
    }

    private suspend fun writeUnlocked(list: List<VpnProfile>) {
        if (unreadableFile) return
        withContext(io) {
            if (preserved.isNotEmpty() && !backedUp && file.exists()) {
                // Migrate readable entries into sealed envelopes before backup.
                // Also encrypt the complete document so opaque broken entries
                // can never expose plaintext or other sensitive fields.
                val original = file.readBytes()
                val parsed = ProfileDocuments.parse(original.toString(Charsets.UTF_8), sealer)
                val migrated = if (parsed.unreadableFile) original else
                    ProfileDocuments.serialize(parsed.profiles, parsed.preserved, sealer).toByteArray(Charsets.UTF_8)
                backupBytes(migrated)
                backedUp = true
            }
            writeAtomic(file, ProfileDocuments.serialize(list, preserved, sealer))
        }
    }

    private fun backupBytes(original: ByteArray) {
        val envelope = ProfileDocuments.envelope(Base64.getEncoder().encodeToString(original), sealer).apply {
            addProperty("kind", "profile-backup")
            addProperty("encoding", "base64")
        }
        val backup = File(file.parentFile, "profiles.json.bak-${System.currentTimeMillis()}-${UUID.randomUUID()}")
        writeAtomic(backup, envelope.toString())
        val older = file.parentFile?.listFiles { candidate ->
            candidate.isFile && candidate.name.startsWith("profiles.json.bak-") &&
                !candidate.name.endsWith(".tmp") && candidate != backup
        }.orEmpty().sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
        // Convert retained older copies to the same outer sealed format.
        older.take(BACKUP_LIMIT - 1).forEach { existing ->
            val bytes = existing.readBytes()
            val alreadySealed = runCatching {
                val obj = com.google.gson.JsonParser.parseString(bytes.toString(Charsets.UTF_8)).asJsonObject
                obj.get("kind")?.asString == "profile-backup" &&
                    obj.get("encoding")?.asString == "base64" &&
                    obj.get("version")?.asInt == 1 &&
                    obj.get("ciphertext")?.asString?.startsWith(ProfileSealFormat.PREFIX) == true &&
                    runCatching { Base64.getDecoder().decode(ProfileDocuments.openEnvelope(obj, sealer)); true }.getOrDefault(false)
            }.getOrDefault(false)
            if (!alreadySealed) {
                val sealed = ProfileDocuments.envelope(Base64.getEncoder().encodeToString(bytes), sealer).apply {
                    addProperty("kind", "profile-backup")
                    addProperty("encoding", "base64")
                }
                writeAtomic(existing, sealed.toString())
            }
        }
        older.drop(BACKUP_LIMIT - 1).forEach { it.delete() }
    }

    private fun writeAtomic(target: File, text: String) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        try {
            FileOutputStream(tmp).use { stream ->
                stream.write(text.toByteArray(Charsets.UTF_8))
                stream.flush()
                syncFile(stream)
            }
            check(tmp.renameTo(target)) { "Could not replace encrypted profile file." }
        } finally {
            tmp.delete()
        }
    }

    companion object {
        const val BACKUP_LIMIT = 5
    }
}
