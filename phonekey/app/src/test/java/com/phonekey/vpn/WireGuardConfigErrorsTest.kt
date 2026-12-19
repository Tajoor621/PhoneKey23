package com.phonekey.vpn

import com.phonekey.vpn.data.vpn.WireGuardConfigErrors
import com.wireguard.config.BadConfigException
import com.wireguard.config.Interface
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WireGuardConfigErrorsTest {
    @Test fun retainsNativeReasonAndNeverIncludesUntrustedText() {
        val raw = "a-disposable-invalid-key-that-must-not-appear"
        val error = BadConfigException(BadConfigException.Section.INTERFACE,
            BadConfigException.Location.PRIVATE_KEY, BadConfigException.Reason.INVALID_KEY, raw)
        val message = WireGuardConfigErrors.describe(error)
        assertTrue(message.contains("interface", ignoreCase = true))
        assertTrue(message.contains("private key", ignoreCase = true))
        assertTrue(message.contains("invalid key", ignoreCase = true))
        assertFalse(message.contains(raw))
    }

    @Test fun genuineLibraryErrorIsCategorizedWithoutItsInput() {
        val error = runCatching { Interface.parse(listOf("UnsupportedOption = sensitive text")) }.exceptionOrNull() as BadConfigException
        val message = WireGuardConfigErrors.describe(error)
        assertTrue(message.contains("unknown attribute", ignoreCase = true))
        assertFalse(message.contains("sensitive text"))
        assertFalse(message.contains("UnsupportedOption"))
    }
}
