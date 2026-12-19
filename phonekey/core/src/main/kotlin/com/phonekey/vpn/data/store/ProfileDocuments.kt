package com.phonekey.vpn.data.store

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonElement
import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.model.VpnProfile

data class BrokenProfile(
    val id: String,
    val name: String,
)

/**
 * Parses and writes profiles.json one entry at a time.
 * A sealed entry that cannot be opened is preserved verbatim and never logged.
 */
object ProfileDocuments {
    private val gson = Gson()

    data class Parsed(
        val profiles: List<VpnProfile>,
        val broken: List<BrokenProfile>,
        val preserved: List<JsonObject>,
        val unreadableFile: Boolean,
        val error: String?,
        val needsMigration: Boolean = false,
    )

    fun parse(json: String, sealer: ProfileSealer): Parsed {
        val root = try {
            JsonParser.parseString(json)
        } catch (_: Exception) {
            return unreadable()
        }
        if (!root.isJsonArray) return unreadable()
        val profiles = mutableListOf<VpnProfile>()
        val broken = mutableListOf<BrokenProfile>()
        val preserved = mutableListOf<JsonObject>()
        var needsMigration = false
        root.asJsonArray.forEach { element ->
            if (!element.isJsonObject) {
                // A non-object cannot be preserved in the object list. Refuse
                // to rewrite the entire document rather than drop that entry.
                return unreadable()
            }
            val obj = element.asJsonObject
            val id = stringField(obj, "id") ?: "unknown"
            val name = stringField(obj, "name") ?: "Unnamed profile"
            try {
                val stored = obj.get("rawConfig") ?: throw IllegalArgumentException("missing config")
                val legacy = stored.isJsonPrimitive && stored.asJsonPrimitive.isString
                val opened = if (legacy) {
                    val value = stored.asString
                    // Old files used a string prefix as a type tag. A valid plaintext
                    // config beginning with this prefix is distinguishable by its
                    // actual WireGuard structure; never interpret arbitrary failed
                    // ciphertext as plaintext.
                    if (!value.startsWith(ProfileSealFormat.PREFIX)) value
                    else try {
                        sealer.open(value)
                    } catch (error: Exception) {
                        if (ConfigTexts.import(value).isSuccess) value else throw error
                    }
                } else openEnvelope(stored, sealer)
                require(id != "unknown" && stringField(obj, "name") != null)
                val decoded = obj.deepCopy().apply { addProperty("rawConfig", opened) }
                val profile = gson.fromJson(decoded, VpnProfile::class.java)
                require(profile.protocol in com.phonekey.vpn.domain.model.Protocol.entries)
                profiles += profile
                needsMigration = needsMigration || legacy
            } catch (_: Exception) {
                broken += BrokenProfile(id = id, name = name)
                preserved += obj
            }
        }
        val error = if (broken.isNotEmpty()) {
            "Some profiles could not be decrypted. They were left in the file."
        } else {
            null
        }
        return Parsed(profiles, broken, preserved, unreadableFile = false, error = error, needsMigration = needsMigration)
    }

    fun serialize(
        profiles: List<VpnProfile>,
        preserved: List<JsonObject>,
        sealer: ProfileSealer,
    ): String {
        val array = JsonArray()
        profiles.forEach { profile ->
            val sealed = gson.toJsonTree(profile).asJsonObject
            sealed.add("rawConfig", envelope(profile.rawConfig, sealer))
            array.add(sealed)
        }
        preserved.forEach { array.add(it) }
        return gson.toJson(array)
    }

    /** Versioned JSON object, not a prefix heuristic. The legacy cipher
     * payload remains compatible with existing Android Keystore keys. */
    fun envelope(plain: String, sealer: ProfileSealer): JsonObject {
        val cipher = sealer.seal(plain)
        require(cipher.startsWith(ProfileSealFormat.PREFIX) && cipher != plain) { "Profile sealing failed." }
        return JsonObject().apply {
            addProperty("version", 1)
            addProperty("ciphertext", cipher)
        }
    }

    fun openEnvelope(stored: JsonElement, sealer: ProfileSealer): String {
        require(stored.isJsonObject)
        val obj = stored.asJsonObject
        require(obj.get("version")?.asInt == 1)
        val cipher = obj.get("ciphertext")?.asString ?: error("Missing ciphertext.")
        require(cipher.startsWith(ProfileSealFormat.PREFIX))
        return sealer.open(cipher)
    }

    private fun unreadable() = Parsed(
        profiles = emptyList(),
        broken = emptyList(),
        preserved = emptyList(),
        unreadableFile = true,
        error = "profiles.json could not be read. It was not overwritten.",
    )

    private fun stringField(obj: JsonObject, key: String): String? {
        val value = obj.get(key) ?: return null
        if (value.isJsonNull || !value.isJsonPrimitive) return null
        return value.asString.trim().ifBlank { null }
    }
}
