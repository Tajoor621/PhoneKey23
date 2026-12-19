package com.phonekey.vpn.data.store

import com.phonekey.vpn.domain.ProfileSource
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

/**
 * Profile list sealed at rest. Load runs on [scope], not on the caller of the
 * constructor, so Application.onCreate does not decrypt on the main thread.
 *
 * A file that cannot be parsed is never overwritten. An entry that cannot be
 * decrypted is kept byte-for-byte, and the original file is copied to
 * profiles.json.bak-<timestamp> before the first later write.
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
    val profiles: StateFlow<List<VpnProfile>> = _profiles.asStateFlow()
    val broken: StateFlow<List<BrokenProfile>> = _broken.asStateFlow()
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    val error: StateFlow<String?> = _error.asStateFlow()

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
                _profiles.value = parsed.profiles
                _broken.value = parsed.broken
                _error.value = parsed.error
                if (!unreadableFile && preserved.isEmpty() && original != null && parsed.needsMigration) {
                    writeUnlocked(parsed.profiles)
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            unreadableFile = true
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

    private suspend fun writeUnlocked(list: List<VpnProfile>) {
        if (unreadableFile) return
        withContext(io) {
            if (preserved.isNotEmpty() && !backedUp && file.exists()) {
                val stamp = System.currentTimeMillis()
                val bak = File(file.parentFile, "profiles.json.bak-$stamp")
                file.copyTo(bak, overwrite = false)
                backedUp = true
            }
            val text = ProfileDocuments.serialize(list, preserved, sealer)
            val tmp = File(file.parentFile, "profiles.json.tmp")
            try {
                FileOutputStream(tmp).use { stream ->
                    stream.write(text.toByteArray(Charsets.UTF_8))
                    stream.flush()
                    syncFile(stream)
                }
                // Same filesystem rename replaces the destination atomically.
                // Never fall back to truncating the only copy of the profiles.
                check(tmp.renameTo(file)) { "Could not replace encrypted profile file." }
            } finally {
                tmp.delete()
            }
        }
    }
}
