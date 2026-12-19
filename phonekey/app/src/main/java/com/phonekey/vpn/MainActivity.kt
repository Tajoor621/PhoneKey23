package com.phonekey.vpn

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.phonekey.vpn.service.PhoneKeyVpnService
import com.phonekey.vpn.ui.PhoneKeyRoot

class MainActivity : ComponentActivity() {
    private var connectTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        connectTick = savedInstanceState?.getInt("connectTick") ?: 0
        if (savedInstanceState == null && intent?.action == PhoneKeyVpnService.ACTION_CONNECT) connectTick++
        setContent {
            PhoneKeyRoot(connectTick = connectTick)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("connectTick", connectTick)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == PhoneKeyVpnService.ACTION_CONNECT) connectTick++
    }
}
