package com.phonekey.vpn

import com.google.gson.JsonParser
import com.phonekey.vpn.data.parser.ConfigTexts
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertTrue

class SharedWireGuardFixturesTest {
    @Test
    fun sameCasesAsBrowserParser() {
        val fixtures = javaClass.getResourceAsStream("/wireguard-fixtures.json")!!
            .bufferedReader().use { JsonParser.parseReader(it).asJsonArray }
        val privateKey = Base64.getEncoder().encodeToString(ByteArray(32) { 19 })
        for (fixture in fixtures) {
            val c = fixture.asJsonObject
            val id = c.get("id").asString
            val expected = c.get("expected").asString
            val config = c.get("raw")?.asString ?: buildString {
                appendLine("[Interface]")
                appendLine("PrivateKey = $privateKey")
                val iface = c.getAsJsonArray("interface")?.map { it.asString } ?: listOf("Address = 10.0.0.2/32")
                iface.forEach { appendLine(it) }
                val peers = c.getAsJsonArray("peers")?.map { p -> p.asJsonArray.map { it.asString } }
                    ?: listOf(listOf("AllowedIPs = 0.0.0.0/0", "Endpoint = localhost:51820"))
                peers.forEachIndexed { index, peer ->
                    appendLine("[Peer]")
                    val publicKey = Base64.getEncoder().encodeToString(ByteArray(32) { (27 + index).toByte() })
                    appendLine("PublicKey = $publicKey")
                    peer.forEach { appendLine(it) }
                }
            }
            val result = ConfigTexts.import(config)
            if (expected == "valid") assertTrue(result.isSuccess, id)
            else assertTrue(result.exceptionOrNull()?.message?.contains(expected, ignoreCase = true) == true, id)
        }
    }
}
