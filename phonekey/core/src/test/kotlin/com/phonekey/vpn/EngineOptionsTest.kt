package com.phonekey.vpn

import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.engine.EngineOptions
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EngineOptionsTest {
    @Test fun includeOnlyRejectsEmptyBeforeEngineCanOpenTunnel() {
        assertFailsWith<IllegalArgumentException> { EngineOptions(emptyList(), true) }
        assertFailsWith<IllegalArgumentException> { EngineOptions(listOf(" ", ""), true) }
        assertFailsWith<IllegalArgumentException> { ConfigTexts.withApplicationFilter("[Interface]", emptyList(), true) }
        assertTrue(EngineOptions(listOf("com.app"), true).includeOnly)
        assertTrue(!EngineOptions(emptyList(), false).includeOnly)
    }
}
