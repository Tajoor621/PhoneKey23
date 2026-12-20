package com.phonekey.vpn

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

/**
 * Handoff from the public setup guide. Open the actual app rather than showing
 * a second landing screen. Never forward untrusted intent extras or request a
 * connection from this exported entry point.
 */
class ActivateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.data
        if (intent?.action == Intent.ACTION_VIEW &&
            uri?.scheme == "phonekey" && uri.host == "activate" &&
            uri.path.isNullOrEmpty() && uri.query == null && uri.fragment == null
        ) {
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        }
        finish()
    }
}
