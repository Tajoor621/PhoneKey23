package com.phonekey.vpn.data.parser

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.phonekey.vpn.domain.model.VpnProfile
import java.util.UUID

data class BundleImportReport(
    val profiles: List<VpnProfile>,
    val imported: Int,
    val skipped: Int,
    val failed: Int,
    val removedDirectives: List<String> = emptyList(),
)

object BundleCodec {
    private val gson = Gson()

    fun export(profiles: List<VpnProfile>): String {
        val root = com.google.gson.JsonObject()
        root.addProperty("phonekey", 1)
        root.add("profiles", gson.toJsonTree(profiles))
        return gson.toJson(root)
    }

    /**
     * Assigns a new id to every accepted profile. A profile whose WireGuard
     * configuration matches one in [existingConfigs], or one already seen in
     * this file, is skipped. Distinct client configs sharing a server key
     * remain separate profiles.
     */
    fun import(text: String, existingConfigs: Set<String> = emptySet()): Result<BundleImportReport> {
        if (text.toByteArray().size > ConfigTexts.MAX_BYTES) {
            return Result.failure(IllegalArgumentException("Config is larger than 1 MB."))
        }
        val root = try {
            JsonParser.parseString(text).asJsonObject
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("That file is not a PhoneKey profile export."))
        }
        if (runCatching { root.get("phonekey")?.asInt }.getOrNull() != 1 || !root.has("profiles")) {
            return Result.failure(IllegalArgumentException("That file is not a PhoneKey profile export."))
        }
        val array = try {
            root.getAsJsonArray("profiles")
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("The export has no profiles."))
        } ?: return Result.failure(IllegalArgumentException("The export has no profiles."))
        val imported = mutableListOf<VpnProfile>()
        val seen = existingConfigs.map(ConfigTexts::configIdentity).filter { it.isNotEmpty() }.toMutableSet()
        val removed = linkedSetOf<String>()
        var skipped = 0
        var failed = 0
        array.forEach { element ->
            if (!element.isJsonObject) {
                failed += 1
                return@forEach
            }
            val obj = element.asJsonObject
            val raw = obj.get("rawConfig")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString.orEmpty()
            val suggested = obj.get("name")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val parsed = ConfigTexts.import(raw, suggested)
            parsed.onSuccess { profile ->
                val key = ConfigTexts.configIdentity(profile.rawConfig)
                if (key in seen) {
                    skipped += 1
                } else {
                    seen += key
                    removed += ConfigTexts.stripQuickDirectives(raw).removed
                    imported += profile.copy(
                        id = UUID.randomUUID().toString(),
                        name = suggested?.ifBlank { profile.name } ?: profile.name,
                    )
                }
            }
            parsed.onFailure { failed += 1 }
        }
        if (imported.isEmpty() && skipped == 0) {
            return Result.failure(IllegalArgumentException("Nothing in that file could be imported."))
        }
        return Result.success(
            BundleImportReport(
                profiles = imported,
                imported = imported.size,
                skipped = skipped,
                failed = failed,
                removedDirectives = removed.toList(),
            ),
        )
    }
}
