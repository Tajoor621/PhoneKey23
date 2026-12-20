package com.phonekey.vpn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.phonekey.vpn.data.store.ProfileCipher
import com.phonekey.vpn.service.PhoneKeyVpnService
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.phonekey.vpn.domain.model.Session
import com.phonekey.vpn.domain.model.TunnelStatus
import com.phonekey.vpn.ui.home.HomeScreen
import com.phonekey.vpn.ui.profiles.ProfilesScreen
import com.phonekey.vpn.ui.theme.PhoneKeyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs on a device or emulator (`connectedDebugAndroidTest`). Not part of the
 * headless unit-test job.
 */
@RunWith(AndroidJUnit4::class)
class ConnectFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun nativeActivitySetsSecureWindow() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            }
        }
    }

    @Test
    fun guideHandoffOpensMainActivityWithoutForwardingExtras() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val monitor = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("phonekey://activate"))
                    .setClass(context, ActivateActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra("untrusted", "ignored"),
            )
            val opened = instrumentation.waitForMonitorWithTimeout(monitor, 10_000)
            assertNotNull("Guide must open the main native activity", opened)
            instrumentation.runOnMainSync {
                val main = opened as MainActivity
                assertNull(main.intent.action)
                assertTrue(!main.intent.hasExtra("untrusted"))
                main.finish()
            }
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    @Test
    fun prefixInPlaintextDoesNotBypassKeystoreEncryption() {
        val cipher = ProfileCipher()
        val plain = "pk1:plain text for a disposable test"
        val stored = cipher.seal(plain)
        assertTrue(stored != plain)
        assertEquals(plain, cipher.open(stored))
    }

    @Test
    fun homeShowsOffUntilAProfileIsChosen() {
        compose.setContent {
            PhoneKeyTheme {
                HomeScreen(
                    session = Session(status = TunnelStatus.DISCONNECTED),
                    selected = null,
                    onToggle = {},
                    onChooseProfile = {},
                )
            }
        }
        compose.onNodeWithText("Off").assertIsDisplayed()
        compose.onNodeWithText("None selected").assertIsDisplayed()
        compose.onNodeWithText("Tap to connect").assertIsDisplayed()
    }
    @Test
    fun pendingConnectionCanBeCancelled() {
        var cancelled = false
        compose.setContent {
            PhoneKeyTheme {
                HomeScreen(
                    session = Session(status = TunnelStatus.CONNECTING),
                    selected = null,
                    onToggle = { cancelled = true },
                    onChooseProfile = {},
                )
            }
        }
        compose.onNodeWithText("Tap to cancel").assertIsDisplayed()
        compose.onNodeWithContentDescription("Disconnect").performClick()
        compose.runOnIdle { assertTrue(cancelled) }
    }

    @Test
    fun platformKeystoreRoundTrip() {
        val cipher = ProfileCipher()
        val plain = "synthetic profile data"
        val first = cipher.seal(plain)
        val second = cipher.seal(plain)
        assertTrue(first.startsWith(ProfileCipher.PREFIX))
        assertNotEquals(plain, first)
        assertNotEquals(first, second)
        assertEquals(plain, cipher.open(first))
        assertEquals(plain, cipher.open(second))
    }

    @Test
    fun manifestDeclaresOnlyPhoneKeyVpnService() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        @Suppress("DEPRECATION")
        val services = context.packageManager.queryIntentServices(
            Intent(VpnService.SERVICE_INTERFACE).setPackage(context.packageName), 0,
        )
        assertEquals(1, services.size)
        assertEquals(PhoneKeyVpnService::class.java.name, services.single().serviceInfo.name)
        assertEquals("android.permission.BIND_VPN_SERVICE", services.single().serviceInfo.permission)
    }

    @Test
    fun emptyProfilesOffersProviderSetupAndImport() {
        var providerOpened = false
        var importOpened = false
        compose.setContent {
            PhoneKeyTheme {
                ProfilesScreen(
                    profiles = emptyList(), selectedId = null,
                    onSelect = {}, onEdit = {}, onDelete = {}, onQr = {},
                    onAdd = { importOpened = true },
                    onProviders = { providerOpened = true },
                )
            }
        }
        compose.onNodeWithText("Get a VPN profile").performClick()
        compose.onNodeWithText("Import your own").performClick()
        compose.runOnIdle {
            assertTrue(providerOpened)
            assertTrue(importOpened)
        }
    }
}
