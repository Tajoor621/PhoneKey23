package com.phonekey.vpn

import com.phonekey.vpn.data.store.ProfileDocuments
import com.phonekey.vpn.data.store.ProfileRepository
import com.phonekey.vpn.data.store.ProfileSealFormat
import com.phonekey.vpn.data.store.ProfileSealer
import com.phonekey.vpn.domain.model.Protocol
import com.phonekey.vpn.domain.model.VpnProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileRepositoryTest {
    @Test
    fun duplicateImportOffersSkipOrReplaceAndPreservesDistinctClients() = runBlocking {
        val file = File(java.nio.file.Files.createTempDirectory("phonekey-dupes").toFile(), "profiles.json")
        val repo = ProfileRepository(file, CoroutineScope(SupervisorJob() + Dispatchers.Default), FakeSealer())
        repo.awaitLoaded()
        val original = VpnProfile(name = "Original", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE)
        val match = original.copy(id = "new-id", name = "Replacement", rawConfig = SAMPLE.replace("Address = ", "ADDRESS= "))
        val first = repo.importProfile(original)
        assertTrue(first is ProfileRepository.ImportResult.Saved)
        val duplicate = repo.importProfile(match)
        assertTrue(duplicate is ProfileRepository.ImportResult.Duplicate)
        assertEquals(original.id, (duplicate as ProfileRepository.ImportResult.Duplicate).existing.id)
        assertEquals("Original", repo.profiles.value.single().name)
        val replacement = repo.importProfile(match, replaceId = original.id)
        assertTrue(replacement is ProfileRepository.ImportResult.Saved)
        assertEquals(original.id, repo.profiles.value.single().id)
        assertEquals("Replacement", repo.profiles.value.single().name)
        assertTrue(repo.importProfile(match.copy(id = "distinct", rawConfig = SAMPLE.replace("10.0.0.2", "10.0.0.3"))) is ProfileRepository.ImportResult.Saved)
        assertEquals(2, repo.profiles.value.size)
    }

    @Test
    fun confirmedRecoveryPreservesEncryptedExactBackupAndAllowsWrites() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-recovery").toFile()
        val original = "broken document containing sensitive profile text: " + SAMPLE
        val file = File(dir, "profiles.json").apply { writeText(original) }
        val sealer = FakeSealer()
        val repo = ProfileRepository(file, CoroutineScope(SupervisorJob() + Dispatchers.Default), sealer)
        repo.awaitLoaded()
        assertTrue(repo.recoveryAvailable.value)
        assertFalse(repo.recoverUnreadable(confirmed = false))
        assertEquals(original, file.readText())
        assertTrue(repo.recoverUnreadable(confirmed = true))
        assertFalse(repo.recoveryAvailable.value)
        assertEquals("[]", file.readText())
        val backup = dir.listFiles { f -> f.name.startsWith("profiles.json.bak-") }!!.single()
        assertFalse(backup.readText().contains("PrivateKey"))
        val decoded = ProfileDocuments.openEnvelope(com.google.gson.JsonParser.parseString(backup.readText()), sealer)
        assertEquals(original, Base64.getDecoder().decode(decoded).toString(Charsets.UTF_8))
        assertTrue(repo.upsert(VpnProfile(name = "Fresh", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE)))
    }

    @Test
    fun retainsOnlyFiveEncryptedRecoveryBackups() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-retention").toFile()
        val file = File(dir, "profiles.json")
        repeat(7) { index ->
            file.writeText("unreadable-" + index + SAMPLE)
            val repo = ProfileRepository(file, CoroutineScope(SupervisorJob() + Dispatchers.Default), FakeSealer())
            repo.awaitLoaded()
            assertTrue(repo.recoverUnreadable(confirmed = true))
        }
        val backups = dir.listFiles { f -> f.name.startsWith("profiles.json.bak-") }!!
        assertEquals(5, backups.size)
        assertTrue(backups.all { !it.readText().contains("PrivateKey") })
        assertTrue(backups.any { backup ->
            val decoded = ProfileDocuments.openEnvelope(com.google.gson.JsonParser.parseString(backup.readText()), FakeSealer())
            Base64.getDecoder().decode(decoded).toString(Charsets.UTF_8).startsWith("unreadable-6")
        })
    }

    @Test
    fun syncOccursBeforeRenameAndFailureKeepsPreviousFile() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-sync").toFile()
        val file = File(dir, "profiles.json").apply { writeText("[]") }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        var synced = false
        var fail = false
        var before = "[]"
        val repo = ProfileRepository(file, scope, FakeSealer(), syncFile = { stream ->
            assertEquals(before, file.readText(), "the original is not replaced before sync")
            assertTrue(File(dir, "profiles.json.tmp").length() > 0)
            if (fail) throw java.io.IOException("simulated fsync failure")
            stream.fd.sync()
            synced = true
        })
        repo.awaitLoaded()
        assertTrue(repo.upsert(VpnProfile(name = "Saved", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE)))
        assertTrue(synced)
        before = file.readText()
        fail = true
        assertFalse(repo.upsert(VpnProfile(name = "Not saved", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE)))
        assertEquals(before, file.readText())
        assertFalse(File(dir, "profiles.json.tmp").exists())
    }

    @Test
    fun prefixAtStartOfPlainConfigIsAlwaysSealedAndRoundTrips() {
        val sealer = FakeSealer()
        val plain = "pk1:\n" + SAMPLE
        val profile = VpnProfile(name = "Prefix", protocol = Protocol.WIREGUARD, rawConfig = plain)
        val document = ProfileDocuments.serialize(listOf(profile), emptyList(), sealer)
        assertFalse(document.contains("PrivateKey"))
        assertTrue(com.google.gson.JsonParser.parseString(document).asJsonArray[0].asJsonObject.get("rawConfig").isJsonObject)
        assertEquals(plain, ProfileDocuments.parse(document, sealer).profiles.single().rawConfig)
    }

    @Test
    fun legacyPrefixPlaintextIsMigratedRatherThanLost() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-prefix-migration").toFile()
        val plain = "pk1:\n" + SAMPLE
        val profile = VpnProfile(name = "Legacy prefix", protocol = Protocol.WIREGUARD, rawConfig = plain)
        val file = File(dir, "profiles.json").apply { writeText(com.google.gson.Gson().toJson(listOf(profile))) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = ProfileRepository(file, scope, FakeSealer())
        repo.awaitLoaded()
        assertEquals(plain, repo.profiles.value.single().rawConfig)
        assertFalse(file.readText().contains("PrivateKey"))
        assertTrue(com.google.gson.JsonParser.parseString(file.readText()).asJsonArray[0].asJsonObject.get("rawConfig").isJsonObject)
    }

    @Test
    fun corruptEntryIsReportedAndPreserved() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-profiles").toFile()
        val file = File(dir, "profiles.json")
        val sealer = FakeSealer()
        val good = VpnProfile(
            id = "ok",
            name = "Good",
            protocol = Protocol.WIREGUARD,
            rawConfig = SAMPLE,
            endpoint = "wg.internal.lan:51820",
            address = "10.0.0.2/32",
        )
        val sealed = ProfileDocuments.serialize(listOf(good), emptyList(), sealer).trim()
        val corrupt = """{"id":"bad","name":"Broken","protocol":"WIREGUARD","rawConfig":"pk1:CORRUPT","createdAt":1,"updatedAt":1}"""
        val body = sealed.removeSuffix("]") + "," + corrupt + "]"
        file.writeText(body)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = ProfileRepository(file, scope, sealer)
        repo.awaitLoaded()
        assertEquals(1, repo.profiles.value.size)
        assertEquals("Good", repo.profiles.value[0].name)
        assertTrue(repo.profiles.value[0].rawConfig.contains("PrivateKey"))
        assertEquals(1, repo.broken.value.size)
        assertEquals("bad", repo.broken.value[0].id)
        assertEquals("Broken", repo.broken.value[0].name)
        assertTrue(repo.error.value?.contains("decrypted") == true)
        repo.upsert(repo.profiles.value[0].copy(name = "Renamed"))
        val saved = file.readText()
        assertTrue(saved.contains("pk1:CORRUPT"))
        assertTrue(saved.contains("Renamed"))
        val backups = dir.listFiles { candidate -> candidate.name.startsWith("profiles.json.bak-") }.orEmpty()
        assertEquals(1, backups.size)
        // Backups now have an outer encryption envelope. Verify the preserved
        // corrupt record after decoding, rather than requiring exposed bytes.
        assertFalse(backups[0].readText().contains("pk1:CORRUPT"))
        val decoded = ProfileDocuments.openEnvelope(com.google.gson.JsonParser.parseString(backups[0].readText()), sealer)
        assertTrue(Base64.getDecoder().decode(decoded).toString(Charsets.UTF_8).contains("pk1:CORRUPT"))
    }

    @Test
    fun unreadableFileIsNotOverwritten() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-profiles-bad").toFile()
        val file = File(dir, "profiles.json")
        file.writeText("not json at all")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = ProfileRepository(file, scope, FakeSealer())
        repo.awaitLoaded()
        assertTrue(repo.profiles.value.isEmpty())
        assertTrue(repo.error.value?.contains("not overwritten") == true)
        assertFalse(repo.upsert(
            VpnProfile(name = "New", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE),
        ))
        assertEquals("not json at all", file.readText())
        assertTrue(repo.error.value?.contains("not overwritten") == true)
    }
    @Test
    fun failedEncryptionNeverPublishesUnsavedProfile() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("phonekey-profiles-write").toFile()
        val file = File(dir, "profiles.json").apply { writeText("[]") }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val repo = ProfileRepository(file, scope, object : ProfileSealer {
            override fun open(stored: String) = stored
            override fun seal(plain: String): String = error("simulated encryption failure")
        })
        repo.awaitLoaded()
        assertFalse(repo.upsert(VpnProfile(name = "Unsaved", protocol = Protocol.WIREGUARD, rawConfig = SAMPLE)))
        assertTrue(repo.profiles.value.isEmpty())
        assertEquals("[]", file.readText())
        assertTrue(repo.error.value?.contains("Could not save") == true)
    }

}

private class FakeSealer : ProfileSealer {
    override fun seal(plain: String): String {
        return ProfileSealFormat.PREFIX + Base64.getEncoder().encodeToString(plain.toByteArray())
    }

    override fun open(stored: String): String {
        if (!stored.startsWith(ProfileSealFormat.PREFIX)) return stored
        val body = stored.removePrefix(ProfileSealFormat.PREFIX)
        if (body == "CORRUPT") throw IllegalArgumentException("bad")
        return String(Base64.getDecoder().decode(body))
    }
}

private const val SAMPLE = """
[Interface]
PrivateKey = yAnz5TF+lXXJte14tji3zlMNq+hd2rYUIgJBgB3fBmk=
Address = 10.0.0.2/32

[Peer]
PublicKey = HIgo9xNzJMWLKASShiTqIybxZ0U3wGLiUeJ1PKf8ykw=
AllowedIPs = 0.0.0.0/0
Endpoint = wg.internal.lan:51820
"""

