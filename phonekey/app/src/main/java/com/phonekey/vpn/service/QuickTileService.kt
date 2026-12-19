package com.phonekey.vpn.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.model.ProtocolPolicy
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.phonekey.vpn.MainActivity
import com.phonekey.vpn.PhoneKeyApp
import com.phonekey.vpn.domain.model.TunnelStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class QuickTileService : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        scope?.cancel()
        val app = application as PhoneKeyApp
        val next = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = next
        next.launch {
            combine(
                app.container.vpnRepository.session,
                app.container.settingsRepository.settings,
            ) { session, settings -> session to settings.selectedProfileId }
                .catch { /* Settings unavailable: keep the last tile state. */ }
                .collect { (session, selectedId) ->
                    val tile = qsTile ?: return@collect
                    tile.state = when {
                        session.status == TunnelStatus.CONNECTED ||
                            session.status == TunnelStatus.CONNECTING || session.killSwitchHold || session.reconnecting -> Tile.STATE_ACTIVE
                        selectedId == null -> Tile.STATE_INACTIVE
                        else -> Tile.STATE_INACTIVE
                    }
                    tile.label = "PhoneKey"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = when {
                            session.killSwitchHold -> "Blocking"
                            selectedId == null -> "No profile"
                            session.status == TunnelStatus.CONNECTED -> session.profileName ?: "Connected"
                            session.status == TunnelStatus.CONNECTING -> "Connecting"
                            session.reconnecting -> "Reconnecting"
                            session.status == TunnelStatus.ERROR -> "Error"
                            else -> "Off"
                        }
                    }
                    tile.updateTile()
                }
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val app = application as PhoneKeyApp
        val session = app.container.vpnRepository.session.value
        if (session.status == TunnelStatus.CONNECTED || session.status == TunnelStatus.CONNECTING || session.killSwitchHold || session.reconnecting) {
            app.container.vpnRepository.disconnect()
            return
        }
        // Listening scope is cancelled as soon as the panel closes. Keep this on the app scope.
        app.container.appScope.launch(Dispatchers.Main.immediate) {
            val selected = try {
                app.container.settingsRepository.snapshot().selectedProfileId
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                openApp()
                return@launch
            }
            if (selected == null) {
                openApp()
                return@launch
            }
            val profile = app.container.profileRepository.find(selected)
            if (profile == null) {
                openApp()
                return@launch
            }
            val needsLan = Build.VERSION.SDK_INT >= 37 &&
                ConfigTexts.endpoints(profile.rawConfig).any { ProtocolPolicy.needsLocalNetwork(it) } &&
                ContextCompat.checkSelfPermission(this@QuickTileService, Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                PackageManager.PERMISSION_GRANTED
            if (VpnService.prepare(this@QuickTileService) != null || needsLan) {
                // The activity owns the result callback, so granting consent
                // immediately starts the selected tunnel (not just permission).
                collapse(Intent(this@QuickTileService, MainActivity::class.java)
                    .setAction(PhoneKeyVpnService.ACTION_CONNECT)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                return@launch
            }
            app.container.vpnRepository.connectSelected()
        }
    }

    private fun collapse(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                7,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pending)
        } else {
            // API 33 and below only have the Intent overload. Lint treats that overload as an error.
            @Suppress("DEPRECATION")
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private fun openApp() {
        collapse(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
