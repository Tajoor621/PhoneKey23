package com.phonekey.vpn

import android.content.Intent
import android.os.Bundle
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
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
    private var incomingUris by mutableStateOf<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        connectTick = savedInstanceState?.getInt("connectTick") ?: 0
        if (savedInstanceState == null && intent?.action == PhoneKeyVpnService.ACTION_CONNECT) connectTick++
        incomingUris = if (savedInstanceState != null) {
            savedInstanceState.getStringArrayList("pendingImports").orEmpty().map(Uri::parse).filter { it.scheme == "content" }
        } else importUrisFrom(intent)
        setContent {
            PhoneKeyRoot(connectTick = connectTick, incomingUris = incomingUris, onIncomingHandled = { incomingUris = emptyList() })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("connectTick", connectTick)
        outState.putStringArrayList("pendingImports", ArrayList(incomingUris.map { it.toString() }))
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == PhoneKeyVpnService.ACTION_CONNECT) connectTick++
        val documents = importUrisFrom(intent)
        if (documents.isNotEmpty()) incomingUris = documents
    }

    @Suppress("DEPRECATION")
    private fun importUrisFrom(intent: Intent?): List<Uri> = runCatching {
        if (intent == null) return@runCatching emptyList()
        val uriList = when (intent.action) {
            Intent.ACTION_VIEW -> listOfNotNull(intent.data)
            Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            else -> return@runCatching emptyList()
        }
        val clips = intent.clipData?.let { clip -> (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri } }.orEmpty()
        (uriList + clips).filter { it.scheme == "content" }.distinct()
    }.getOrDefault(emptyList())
}
