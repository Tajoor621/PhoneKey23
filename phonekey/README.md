# PhoneKey23 for Android

Native Android WireGuard client. Package: `com.phonekey.vpn`. JDK 17, Kotlin, Jetpack Compose, `minSdk 24`, `targetSdk 37`, `compileSdk 37`. Source version 1.2.5. Android 7.0 is the oldest installable version because the WireGuard tunnel library requires API 24. Android 17 is API 37.

Project page, which does not itself connect a VPN: [https://tajoor621.github.io/PhoneKey23/](https://tajoor621.github.io/PhoneKey23/). The line on the repository is **Chaabi jo aapko Jorhy Apno sy** — the key that joins you with your own.

**A real connection requires a working WireGuard server and a valid profile.** PhoneKey23 does not include or host a VPN server. The GitHub Pages website is not a VPN client; only this native Android app can request Android VPN permission and establish the system tunnel.

## Android capabilities

- Foreground `VpnService` implemented by `PhoneKeyVpnService` and driven by WireGuard `GoBackend`.
- WireGuard profile import from one or multiple `.conf` files, QR code, paste, or manual form. External Open with / Share content documents show confirmation before import; multi-file import displays individual results. Provider MIME behavior requires device verification. QR scans use the endpoint host and an available numeric suffix. Matching single-config imports offer Skip or Replace, retaining distinct client profiles on the same server. The manual form supports a single peer and optional ListenPort; use file/paste/QR for multiple peers.
- Profile editing, selection, deletion, QR display and JSON export/import.
- Notification actions, Quick Settings tile and optional auto-connect behavior. Connect attempts can be cancelled; permission prompts return to the connection flow.
- Xray/V2Ray and SSTP are deliberately rejected because their tunnel engines are not implemented.

## Before connecting

1. Obtain a valid WireGuard client configuration from your VPN server administrator or your own server.
2. Confirm that the endpoint is reachable and that the server peer has the correct public key, allowed IPs and routing.
3. Import the profile into PhoneKey23.
4. Approve the Android VPN permission dialog.
5. Connect and verify a recent WireGuard handshake and traffic through the server.

A profile can be imported without a server being reachable, but that does not mean a tunnel can connect. Placeholder/documentation endpoints are rejected for every peer. Desktop wg-quick directives PreUp, PostUp, PreDown, PostDown, Table and SaveConfig are removed on import and named in a notice. Their values are never stored in imported configs or executed. Native WireGuard parsing is checked before saving. Address and AllowedIPs require IPv4 or IPv6 CIDR lists; DNS accepts only IP literals; MTU, if provided, is an integer from 576 to 65535 (the actual path MTU may be lower); ListenPort is 0–65535. The runtime adds a 15-second keepalive to peers with endpoints that omit or disable keepalive; saved configs are unchanged. Established tunnels can roam and do not reconnect merely because a network callback occurs. The last handshake and statistics are monitored for genuine drops.

## Kill switch

Automatic reconnect is enabled by default and retries the same profile at most three times (1, 2 and 4 second delays before attempts), independently of the kill switch. Disable it in Settings; the kill switch still requests recovery when enabled.

The in-app kill-switch setting retries a dropped WireGuard session and can hold a no-forwarding VPN interface while the app process remains alive. This is best-effort and can have gaps during tunnel replacement. It is not a reboot-safe or force-stop-safe kill switch. For a persistent system-level block, set PhoneKey23 as **Always-on VPN** and enable **Block connections without VPN** in Android system VPN settings.

## Key storage

Profile config text is sealed with AES-GCM using a key generated in Android Keystore and stored in a versioned JSON envelope. Readable legacy entries migrate on load; a plaintext value beginning with pk1: is not treated as already encrypted. The key is not stored in `profiles.json`. Android backup/device transfer is disabled. If profile storage is unreadable, Home offers a confirmed backup-and-reset action. PhoneKey keeps up to five encrypted recovery backups in its app-private directory; an unsuccessful backup never permits reset. The native main window, QR display and scanner request FLAG_SECURE, blocking screenshots where Android honors the flag. Exported files remain sensitive. Reinstalling the app can make old encrypted profile data unrecoverable; export profiles securely before reinstalling or changing devices.

## Split tunneling

The app supports Android allowed/excluded application lists. Include-only mode requires at least one installed, visible application; reconnect to apply settings changes. Validate this behavior on a physical device with the actual profile and traffic; UI selection alone is not proof that packets are routed as intended.

## Permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Tunnel operation and endpoint checks |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Foreground VPN service and ongoing notification |
| `POST_NOTIFICATIONS` | VPN status notification |
| `RECEIVE_BOOT_COMPLETED` | Optional boot auto-connect |
| `WAKE_LOCK` | Partial wake lock for the whole connect attempt (60 second cap), released when the attempt ends |
| `CAMERA` | Optional QR scanning |

The VPN service is guarded by `BIND_VPN_SERVICE`; Android's `VpnService.prepare()` consent flow must be completed before connecting. On Android 14+, the manifest and startForeground call use the existing `specialUse` declaration with subtype `vpn`. The [Android foreground-service types guide](https://developer.android.com/develop/background-work/services/fgs/service-types) requires a concrete explanation for specialUse, and explicitly includes VPN apps configured via system settings among systemExempted eligibility cases. The existing declaration is retained pending device verification of VPN consent, boot, Quick Settings and notification starts; switching type without checking eligibility could cause a ForegroundServiceTypeNotAllowedException. Google Play distribution would additionally require a foreground-service declaration review; PhoneKey is distributed through GitHub. This review is not proof of runtime or Play-policy compliance.

## Build and test

Open this `phonekey` directory in Android Studio with JDK 17, or run:

```bash
./gradlew :core:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

CI runs core unit tests, web checks, Compose instrumented UI tests on an emulator matrix (API 24, 26, 31, 34, 36, and 37.0), and Android unit tests before generating the debug APK artifact. A version tag runs `lintRelease`, `apksigner` from `build-tools/37.0.0`, and `scripts/check-16kb.sh` before publishing. A debug APK is never the production asset. Android 17’s platform package is `platforms;android-37.0`. `compileSdk 37` looks up `platforms/android-37`, so the build aliases that name to `android-37.0`.

## Deep link

The app handles `phonekey://activate` only; this opens the regular native app directly using a fresh explicit intent, without forwarding extras or requesting a connection. `https://tajoor621.github.io/PhoneKey23/activate/` is a web page that links to that scheme. It is not an Android App Link.

## Battery

A connected tunnel is a foreground service. Doze can still restrict a process the user force-stops or that the vendor puts in deep sleep. If the tunnel drops while the phone is idle, exempt PhoneKey from battery optimization in system settings. Settings → Battery optimization offers a skippable explanation and opens Android’s battery-optimization settings. It does not request direct exemption permission or change the exemption automatically.

## 16 KB pages

`com.wireguard.android:tunnel:1.0.20260102` ships arm64-v8a and x86_64 libraries with ELF LOAD alignment `0x4000`. The 32-bit libraries in that same artifact are aligned to `0x1000`. 16 KB devices do not load the 32-bit copies. See [historical baseline](../docs/audit/historical-baseline.md).

## Signed GitHub Releases

Passing main-branch CI publishes a debug-signed, commit-specific QA prerelease (tag `debug-v…`). Version tags (`v*`) publish only after all required test/build jobs pass. The release workflow requires these GitHub Actions secrets:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Release builds enable R8 with keep rules for WireGuard, stored Gson models and Compose runtime; debug remains unminified. Device validation of the minified build is still required. It creates a signed `PhoneKey23-release.apk`, a source archive and `SHA256SUMS.txt`. A production release tag fails closed if signing secrets are missing; a debug APK is never substituted as a production release.

Keep the signing keystore and passwords private and backed up securely. Do not commit them to the repository.

## Project layout

```text
core/                          JVM module: parser, models, policy, codecs, unit tests
app/src/main/java/com/phonekey/vpn/
  MainActivity.kt              launcher
  ActivateActivity.kt          deep links
  PhoneKeyApp.kt               process start, notification channel
  data/store                   DataStore settings, encrypted profiles
  data/vpn                     WireGuard engine and VPN repository
  service/                     VPN service, tile, boot receiver, notification actions
  ui/                          Compose screens
```

## Provider profiles

Profiles → Get a VPN profile links to the official OctoHide (VIP export) and Proton VPN (free or paid account) instructions and provides direct file and QR import. Only provider-issued private configurations or your own server are used. The native client cannot provision a provider account.
