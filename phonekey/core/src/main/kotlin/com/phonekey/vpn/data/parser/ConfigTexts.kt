package com.phonekey.vpn.data.parser

import com.phonekey.vpn.domain.model.Protocol
import com.phonekey.vpn.domain.model.VpnProfile
import java.util.Base64

data class WireGuardFields(
    val privateKey: String = "",
    val address: String = "",
    val dns: String = "",
    val mtu: String = "",
    val publicKey: String = "",
    val presharedKey: String = "",
    val endpoint: String = "",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val keepalive: String = "25",
    val listenPort: String = "",
)

object ConfigTexts {
    const val MAX_BYTES = 1_000_000
    // Explicit client-side range; server/path MTU may need a lower value.
    const val MIN_MTU = 576
    const val MAX_MTU = 65535

    private fun ipv4(value: String): Boolean {
        val parts = value.split('.')
        return parts.size == 4 && parts.all {
            it.matches(Regex("0|[1-9][0-9]{0,2}")) && (it.toIntOrNull() ?: 256) <= 255
        }
    }

    // Literal-only IPv6 parser. Never resolve a hostname or make a DNS request.
    private fun ipv6(value: String): Boolean {
        if (!value.contains(':') || value.contains('%')) return false
        var text = value
        if (text.contains('.')) {
            if (!ipv4(text.substringAfterLast(':'))) return false
            text = text.substringBeforeLast(':') + ":0:0"
        }
        fun groups(part: String): List<String> = if (part.isEmpty()) emptyList() else part.split(':')
        val sides = text.split("::")
        if (sides.size > 2) return false
        val segments = sides.flatMap(::groups)
        if (!segments.all { it.matches(Regex("[0-9a-fA-F]{1,4}")) }) return false
        return if (sides.size == 2) segments.size < 8 else segments.size == 8
    }

    private fun ip(value: String): Boolean = ipv4(value) || ipv6(value)

    private fun unsigned(value: String, min: Int, max: Int): Boolean =
        value.matches(Regex("[0-9]+")) && value.toIntOrNull()?.let { it in min..max } == true

    private fun cidr(value: String): Boolean {
        val parts = value.split('/')
        if (parts.size != 2) return false
        val max = when {
            ipv4(parts[0]) -> 32
            ipv6(parts[0]) -> 128
            else -> return false
        }
        return unsigned(parts[1], 0, max)
    }

    private fun validList(values: List<String>, valid: (String) -> Boolean): Boolean =
        values.isNotEmpty() && values.all { value -> value.split(',').all { valid(it.trim()) } }


    private val quickDirectives = listOf("PreUp", "PostUp", "PreDown", "PostDown", "Table", "SaveConfig")
    data class SanitizedConfig(val text: String, val removed: List<String>)

    /** wg-quick desktop options are not part of the native Android config.
     * Never store or export their executable values. Only show fixed field names. */
    fun stripQuickDirectives(text: String): SanitizedConfig {
        val removed = linkedSetOf<String>()
        val lines = text.lines().filterNot { line ->
            val active = line.substringBefore('#').trim()
            val key = active.substringBefore('=').trim()
            val directive = quickDirectives.firstOrNull { it.equals(key, true) }
            if ('=' in active && directive != null) {
                removed += directive
                true
            } else false
        }
        return SanitizedConfig(lines.joinToString("\n"), removed.toList())
    }

    fun quickDirectiveNotice(removed: List<String>): String =
        if (removed.isEmpty()) "" else " Removed unsupported wg-quick options: ${removed.joinToString(", ")}. They are not stored or executed."

    fun scannedName(profile: VpnProfile, existingNames: List<String>): String {
        val host = profile.endpoint?.substringBeforeLast(':')?.removePrefix("[")?.removeSuffix("]")?.ifBlank { null }
            ?: "WireGuard"
        val names = existingNames.map { it.lowercase() }.toSet()
        var index = 1
        while ("$host $index".lowercase() in names) index++
        return "$host $index"
    }

    fun tunnelName(profile: VpnProfile): String {
        val slug = profile.name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.take(8)
        val tail = profile.id.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.take(6).lowercase()
        val raw = (if (slug.isEmpty()) "pk" else slug) + tail
        return raw.take(15).ifEmpty { "phonekey" }
    }

    fun isPlausibleKey(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.length !in 42..44) return false
        return try {
            Base64.getDecoder().decode(trimmed).size == 32
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun generateWireGuard(name: String, fields: WireGuardFields): Result<VpnProfile> {
        val privateKey = fields.privateKey.trim()
        val address = fields.address.trim()
        val publicKey = fields.publicKey.trim()
        val allowed = fields.allowedIps.trim()
        val endpoint = fields.endpoint.trim()
        when {
            name.isBlank() -> return Result.failure(IllegalArgumentException("Name the profile."))
            !isPlausibleKey(privateKey) ->
                return Result.failure(IllegalArgumentException("Private key must be a 32-byte WireGuard key."))
            address.isBlank() -> return Result.failure(IllegalArgumentException("Address is required, for example 10.0.0.2/32."))
            !isPlausibleKey(publicKey) ->
                return Result.failure(IllegalArgumentException("Peer public key must be a 32-byte WireGuard key."))
            allowed.isBlank() -> return Result.failure(IllegalArgumentException("Allowed IPs are required."))
            endpoint.isNotBlank() && !endpointLooksValid(endpoint) ->
                return Result.failure(IllegalArgumentException("Endpoint should look like host:51820."))
            endpoint.isNotBlank() && com.phonekey.vpn.domain.model.ProtocolPolicy.isDocumentationEndpoint(endpoint) ->
                return Result.failure(IllegalArgumentException(com.phonekey.vpn.domain.model.ProtocolPolicy.DOCUMENTATION_ENDPOINT))
            fields.presharedKey.isNotBlank() && !isPlausibleKey(fields.presharedKey) ->
                return Result.failure(IllegalArgumentException("Preshared key must be a 32-byte key, or left empty."))
        }
        val lines = buildList {
            add("[Interface]")
            add("PrivateKey = $privateKey")
            add("Address = $address")
            if (fields.dns.isNotBlank()) add("DNS = ${fields.dns.trim()}")
            if (fields.mtu.isNotBlank()) add("MTU = ${fields.mtu.trim()}")
            if (fields.listenPort.isNotBlank()) add("ListenPort = ${fields.listenPort.trim()}")
            add("")
            add("[Peer]")
            add("PublicKey = $publicKey")
            if (fields.presharedKey.isNotBlank()) add("PresharedKey = ${fields.presharedKey.trim()}")
            add("AllowedIPs = $allowed")
            if (endpoint.isNotBlank()) add("Endpoint = $endpoint")
            if (fields.keepalive.isNotBlank()) add("PersistentKeepalive = ${fields.keepalive.trim()}")
        }
        val raw = lines.joinToString("\n") + "\n"
        return import(raw, name.trim())
    }

    fun import(text: String, suggestedName: String? = null): Result<VpnProfile> {
        val raw = text.trim().removePrefix("\uFEFF")
        if (raw.isEmpty()) return Result.failure(IllegalArgumentException("That file was empty."))
        if (raw.toByteArray().size > MAX_BYTES) {
            return Result.failure(IllegalArgumentException("Config is larger than 1 MB."))
        }
        if (raw.startsWith("{")) {
            return Result.failure(
                IllegalArgumentException("Xray and V2Ray are not implemented. PhoneKey only imports WireGuard configs."),
            )
        }
        if (raw.contains("[Interface]", ignoreCase = true)) return importWireGuard(stripQuickDirectives(raw).text, suggestedName)
        if (isSstp(raw)) {
            return Result.failure(
                IllegalArgumentException("SSTP is not implemented. PhoneKey only imports WireGuard configs."),
            )
        }
        return Result.failure(
            IllegalArgumentException("Unrecognized config. Paste a WireGuard .conf."),
        )
    }

    fun endpointHost(configText: String): String? = endpoints(configText).firstOrNull()

    fun endpoints(configText: String): List<String> = parseSections(configText)
        .filter { it.name.equals("Peer", ignoreCase = true) }
        .mapNotNull { it.value("Endpoint")?.ifBlank { null } }

    /**
     * A passive, idle WireGuard peer does not initiate a handshake on UP.
     * For client peers with an endpoint, use a 15s keepalive when the config
     * omits it or sets zero. Positive values are preserved. Change the
     * connection copy only, never the user's saved/exported configuration.
     */
    fun withHandshakeKeepalive(configText: String): String {
        val lines = configText.lines()
        val output = mutableListOf<String>()
        val section = mutableListOf<String>()
        fun flush() {
            val peer = section.firstOrNull()?.substringBefore('#')?.trim()
                ?.equals("[Peer]", ignoreCase = true) == true
            if (peer && section.any { it.substringBefore('#').substringBefore('=').trim().equals("Endpoint", true) }) {
                val index = section.indexOfFirst {
                    it.substringBefore('#').substringBefore('=').trim().equals("PersistentKeepalive", true)
                }
                if (index < 0) section.add("PersistentKeepalive = 15")
                else if (section[index].substringBefore('#').substringAfter('=').trim().let { it.toIntOrNull() == 0 || it.equals("off", true) }) {
                    section[index] = "PersistentKeepalive = 15"
                }
            }
            output.addAll(section)
            section.clear()
        }
        lines.forEach { line ->
            val header = line.substringBefore('#').trim()
            if (header.startsWith("[") && header.endsWith("]")) flush()
            section.add(line)
        }
        flush()
        return output.joinToString("\n")
    }

    fun handshakeStaleAfterMs(configText: String): Long {
        val maxInterval = parseSections(configText)
            .filter { it.name.equals("Peer", ignoreCase = true) }
            .mapNotNull { it.value("PersistentKeepalive")?.toLongOrNull()?.coerceIn(0, 65535) }
            .maxOrNull() ?: 0L
        return com.phonekey.vpn.domain.TunnelLimits.STALE_HANDSHAKE_MS + maxInterval * 1000L
    }

    /**
     * Writes IncludedApplications (include-only) or ExcludedApplications (bypass).
     * Those are the keys com.wireguard.config.Interface parses (verified on
     * tunnel 1.0.20260102). AllowedApplications is not a parsed key and is removed.
     */
    fun withApplicationFilter(configText: String, packages: List<String>, includeOnly: Boolean): String {
        val cleaned = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        require(!includeOnly || cleaned.isNotEmpty()) {
            "Include-only split tunneling requires at least one application."
        }
        require(cleaned.all { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*")) }) {
            "Split tunneling contains an invalid Android package name."
        }
        val keep = if (includeOnly) "IncludedApplications" else "ExcludedApplications"
        val drop = if (includeOnly) "ExcludedApplications" else "IncludedApplications"
        var text = configText
        for (legacy in listOf(drop, "AllowedApplications")) {
            text = Regex("(?im)^[ \\t]*$legacy[ \\t]*=.*(?:\\R)?").replace(text, "")
        }
        if (cleaned.isEmpty()) {
            return Regex("(?im)^[ \\t]*$keep[ \\t]*=.*(?:\\R)?").replace(text, "")
        }
        val line = "$keep = ${cleaned.joinToString(", ")}"
        val pattern = Regex("(?im)^[ \\t]*$keep[ \\t]*=.*$")
        if (pattern.containsMatchIn(text)) return pattern.replace(text, line)
        val interfaceHeader = Regex("(?im)^[ \\t]*\\[Interface][ \\t]*(?:#.*)?$")
        if (!interfaceHeader.containsMatchIn(text)) return text
        return interfaceHeader.replace(text) { "${it.value}\n$line" }
    }

    /** Canonical local comparison; contains private keys, so never persist or log it.
     * A provider may reuse the same server public key across different client
     * configs; comparing only that key would lose legitimate profiles. */
    fun configIdentity(configText: String): String = parseSections(stripQuickDirectives(configText).text)
        .joinToString("\n") { section ->
            "[${section.name.lowercase()}]\n" + section.entries.joinToString("\n") {
                "${it.first.lowercase()}=${it.second.trim()}"
            }
        }

    fun peerPublicKey(configText: String): String? {
        val peer = parseSections(configText).firstOrNull { it.name.equals("Peer", ignoreCase = true) } ?: return null
        return peer.value("PublicKey")?.trim()?.ifBlank { null }
    }

    private fun importWireGuard(raw: String, suggestedName: String?): Result<VpnProfile> {
        val sections = parseSections(raw)
        val interfaces = sections.filter { it.name.equals("Interface", ignoreCase = true) }
        if (interfaces.size != 1) return Result.failure(IllegalArgumentException("WireGuard config requires exactly one [Interface]."))
        val iface = interfaces.single()
        val peers = sections.filter { it.name.equals("Peer", ignoreCase = true) }
        if (peers.isEmpty()) return Result.failure(IllegalArgumentException("WireGuard config is missing [Peer]."))
        val privateKey = iface.value("PrivateKey").orEmpty()
        val address = iface.values("Address").joinToString(", ")
        fun invalid(message: String) = Result.failure<VpnProfile>(IllegalArgumentException(message))
        if (iface.hasRepeated("PrivateKey") || iface.hasRepeated("MTU") || iface.hasRepeated("ListenPort"))
            return invalid("Interface contains a repeated singleton setting.")
        if (!isPlausibleKey(privateKey)) return invalid("Interface private key is missing or not a WireGuard key.")
        if (!validList(iface.values("Address"), ::cidr)) return invalid("Address must contain IPv4 or IPv6 CIDR literals.")
        if (iface.values("DNS").isNotEmpty() && !validList(iface.values("DNS"), ::ip))
            return invalid("DNS must contain IPv4 or IPv6 address literals.")
        if (iface.value("MTU")?.let { !unsigned(it, MIN_MTU, MAX_MTU) } == true)
            return invalid("MTU must be an integer from $MIN_MTU to $MAX_MTU.")
        if (iface.value("ListenPort")?.let { !unsigned(it, 0, 65535) } == true)
            return invalid("ListenPort must be an integer from 0 to 65535.")
        for (peer in peers) {
            if (listOf("PublicKey", "PresharedKey", "Endpoint", "PersistentKeepalive").any(peer::hasRepeated))
                return invalid("Peer contains a repeated singleton setting.")
            if (!isPlausibleKey(peer.value("PublicKey").orEmpty())) return invalid("Peer public key is missing or not a WireGuard key.")
            if (!validList(peer.values("AllowedIPs"), ::cidr))
                return invalid("AllowedIPs must contain IPv4 or IPv6 CIDR literals.")
            val endpoint = peer.value("Endpoint")
            if (!endpoint.isNullOrBlank()) {
                if (!endpointLooksValid(endpoint)) return invalid("Endpoint should look like host:51820 or [IPv6]:51820.")
                if (com.phonekey.vpn.domain.model.ProtocolPolicy.isDocumentationEndpoint(endpoint)) {
                    return invalid(com.phonekey.vpn.domain.model.ProtocolPolicy.DOCUMENTATION_ENDPOINT)
                }
            }
            val preshared = peer.value("PresharedKey")
            if (!preshared.isNullOrBlank() && !isPlausibleKey(preshared)) return invalid("Peer preshared key is not a WireGuard key.")
            val keepalive = peer.value("PersistentKeepalive")
            if (!keepalive.isNullOrBlank() && !keepalive.equals("off", true) && (keepalive.toIntOrNull()?.let { it !in 0..65535 } != false)) {
                return invalid("PersistentKeepalive must be between 0 and 65535 seconds.")
            }
        }
        val endpoint = peers.firstNotNullOfOrNull { it.value("Endpoint")?.ifBlank { null } }
        val host = endpoint?.substringBeforeLast(':')?.removePrefix("[")?.removeSuffix("]")?.ifBlank { null }
        val name = suggestedName?.trim().takeUnless { it.isNullOrEmpty() }
            ?: host
            ?: "WireGuard"
        return Result.success(
            VpnProfile(
                name = name,
                protocol = Protocol.WIREGUARD,
                rawConfig = raw.trim() + "\n",
                endpoint = endpoint,
                address = address,
            ),
        )
    }

    private fun isSstp(raw: String): Boolean {
        val lower = raw.lowercase()
        return "sstp://" in lower || "<sstp" in lower || "protocol = sstp" in lower || "protocol=sstp" in lower
    }

    private fun endpointLooksValid(endpoint: String): Boolean {
        val trimmed = endpoint.trim()
        val host: String
        val port: String
        if (trimmed.startsWith("[")) {
            val end = trimmed.indexOf(']')
            if (end < 1 || !trimmed.substring(end).startsWith("]:")) return false
            host = trimmed.substring(1, end)
            port = trimmed.substring(end + 2)
        } else {
            host = trimmed.substringBeforeLast(':', "")
            port = trimmed.substringAfterLast(':', "")
            if (host.contains(':')) return false
        }
        val portNumber = port.toIntOrNull() ?: return false
        return host.isNotBlank() && host.none { it.isWhitespace() || it == '/' } && portNumber in 1..65535
    }

    private data class Section(val name: String, val entries: List<Pair<String, String>>) {
        fun values(key: String): List<String> = entries.filter { it.first.equals(key, ignoreCase = true) }.map { it.second }
        fun hasRepeated(key: String): Boolean = entries.count { it.first.equals(key, ignoreCase = true) } > 1
        fun value(key: String): String? =
            entries.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second
    }

    private fun parseSections(text: String): List<Section> {
        val sections = mutableListOf<Section>()
        var currentName: String? = null
        val entries = mutableListOf<Pair<String, String>>()
        fun flush() {
            val name = currentName ?: return
            sections += Section(name, entries.toList())
            entries.clear()
        }
        text.lineSequence().forEach { line ->
            val trimmed = line.substringBefore('#').trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) return@forEach
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                flush()
                currentName = trimmed.substring(1, trimmed.length - 1).trim()
                return@forEach
            }
            val eq = trimmed.indexOf('=')
            if (eq <= 0 || currentName == null) return@forEach
            entries += trimmed.substring(0, eq).trim() to trimmed.substring(eq + 1).trim()
        }
        flush()
        return sections
    }
}
