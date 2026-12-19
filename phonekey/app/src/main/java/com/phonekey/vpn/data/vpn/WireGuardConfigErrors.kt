package com.phonekey.vpn.data.vpn

import com.wireguard.config.BadConfigException

/** The native exception may contain user input (including keys) in text or its
 * cause. Expose only the library's enum metadata, never its text or message. */
object WireGuardConfigErrors {
    fun describe(error: Exception): String {
        if (error !is BadConfigException) return "WireGuard could not read this config."
        fun label(value: Enum<*>): String = value.name.lowercase().replace('_', ' ')
        return "WireGuard rejected ${label(error.section)} / ${label(error.location)}: ${label(error.reason)}."
    }
}
