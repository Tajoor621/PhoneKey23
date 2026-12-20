# PhoneKey23

**Connect loved ones through phone.** Chaabi jo aapko Jorhy Apno sy.

PhoneKey23 is a native Android WireGuard VPN client. It is free software: no ads, no subscription, no account, and no tracking. You bring your own WireGuard server. The app does not include one.

**This website does not connect a VPN.** The page at [tajoor621.github.io/PhoneKey23](https://tajoor621.github.io/PhoneKey23/) is an installable, offline-capable setup and download guide named **PK23 Setup**. Use the Open PhoneKey VPN or Download native Android APK action. The installed guide and native PhoneKey launcher are distinct. It cannot create an Android `VpnService`, change your public IP, or protect device traffic. A tunnel starts only in the installed Android app, after you approve Android’s VPN permission and import a valid WireGuard profile.

- Android package: `com.phonekey.vpn`
- In-app name: PhoneKey
- Android minimum: API 24 (Android 7.0), target API 37 (Android 17)
- Current source version: 1.2.5
- Build: Kotlin, Jetpack Compose, JDK 17
- Project page: [PhoneKey23](https://tajoor621.github.io/PhoneKey23/)
- APK and source archive: [GitHub Releases](https://github.com/Tajoor621/PhoneKey23/releases)

## Protocol status

| Protocol | Android status |
| --- | --- |
| WireGuard | Implemented through the WireGuard GoBackend. The app reports connected only after a peer handshake. Requires your own working server and a valid profile. |
| Xray / V2Ray | Not implemented. Import and connect are rejected rather than reported as a connection. |
| SSTP | Not implemented. Import and connect are rejected rather than reported as a connection. |

Documentation hosts (`example.com`, `.invalid`, `.test`) and IPv4/IPv6 documentation addresses are rejected in every peer. PhoneKey23 does not provide a VPN server, subscription, account, or hosted endpoint.

## What the Android app does

- Foreground `VpnService` (`PhoneKeyVpnService`) driven by WireGuard `GoBackend`.
- Profile import from one or multiple `.conf` files, a QR code, pasted text, or a single-peer manual form with optional ListenPort. Confirm external content-document opens and choose to skip or replace matching imports; multi-file results are reported. Import or paste multi-peer configs. Edit, select, delete, show a QR, and export or import a JSON profile list.
- QR codes and JSON exports include private keys. Treat them as secrets.
- Session time, upload and download rates, and byte totals after a confirmed handshake. Cancel a pending connection from the home screen or notification. A missing or disabled peer keepalive with a configured endpoint is set to 15 seconds in the runtime connection copy so idle clients can initiate a handshake; saved configs and exports are unchanged.
- Notification actions, a Quick Settings tile, and optional auto-connect on launch or after boot (boot connect only if VPN permission was already granted).
- Split tunneling by Android package: selected apps bypass the tunnel, or only selected apps use it. Include-only mode requires at least one installed and visible app. Settings apply on the next connect.
- Profile text sealed with AES-GCM in versioned JSON envelopes. Confirmed recovery preserves encrypted backups (up to five); unreadable storage is not reset without backup. The key is held in Android Keystore and is not stored in the profile file. Backup and device transfer are disabled.
- Automatic reconnect is enabled by default: retry the same profile up to three times after an established connection drops. Disable it in Settings if desired.
- An in-app kill switch that retries a dropped session and can hold a non-forwarding interface only while the app process is alive.

The in-app kill switch is best-effort: traffic may escape during tunnel replacement. It is not reboot-safe or force-stop-safe. For a persistent block, set PhoneKey as Android **Always-on VPN** and enable **Block connections without VPN** in system VPN settings.

Camera permission is requested only when the QR scanner is opened. Native windows request FLAG_SECURE; exported files remain sensitive. Settings offers optional battery-optimization instructions. Android automated CI for 1.2.4 passed the debug build, lint, 16 KB alignment and six-API instrumentation matrix. A real server handshake, traffic flow, and production-signed release remain unverified.

Technical layout, permissions, and the kill-switch limit are also written in [phonekey/README.md](phonekey/README.md).

## Get a real VPN profile

Use Profiles → Get a VPN profile in the Android app, or follow the [provider setup guide](https://tajoor621.github.io/PhoneKey23/#providers).

- **OctoHide VPN:** [official WireGuard export instructions](https://octohide.com/support/android-tutorials/how-to-export-and-use-wireguard-configuration-file). An active VIP subscription is required. Export a private profile for a region available to your account.
- **Proton VPN:** [official configuration generator instructions](https://protonvpn.com/support/wireguard-configurations). Free and paid accounts can generate private WireGuard configurations for available servers.
- A self-hosted WireGuard server remains supported. No shared private keys, invented server addresses or unauthorised provider accounts are bundled.

Import the exported file or QR code on your phone, select the profile, approve Android's VPN permission, and wait for the actual peer handshake. A nearby available region is a reasonable first choice, not a guaranteed fastest server. PhoneKey has no provider account or provisioning server; connection availability depends on the provider and network. Always-on VPN plus lockdown protects traffic during outages but may temporarily block internet access.

The Pages web app manifest, PNG icons and service worker make the setup guide installable/offline after its first successful load. They do not turn an installed web app or PWABuilder wrapper into a device VPN. The native APK is required.

## Progressive web app features

The GitHub Pages companion is installable and works offline with a scoped, versioned content cache. It supports four home-screen shortcuts; local configuration structure checking via file picker and desktop file association; custom `web+phonekey:` setup commands; a share target for known public VPN provider guide links; non-sensitive setup notes kept locally; responsive Edge sidebar, window-controls overlay and tabbed display where supported; a Windows setup widget with public guide/checker actions; a single-window launch preference; and optional/background public-guide refresh. See [the setup tools](https://tajoor621.github.io/PhoneKey23/#tools).

The web checker never uploads or persists config files, prints no private keys, and cannot verify a remote peer or connect a VPN. The share target accepts only recognized public guide URLs and discards submitted content; never share private configs or credentials. Notes are unencrypted browser data. The native APK remains the only device VPN.

PWABuilder quality target: over 40/46 with zero required errors and real browser functionality. Keep actual desktop/mobile screenshots, correct image dimensions and valid in-scope routes. Browser/OS support for advanced capabilities varies. No IARC rating ID is declared without an official certificate; no scope extensions without a controlled, verified additional origin; no Web Push without an opt-in backend and VAPID infrastructure. The native Android package is distributed on GitHub, not represented as a published Play Store listing. The related-app metadata includes the self-PWA and the actual Android package/release URL; arbitrary Android platform discovery is not guaranteed.

## Download and install

1. Open [GitHub Releases](https://github.com/Tajoor621/PhoneKey23/releases). Choose the newest successful 1.2.3 (or newer) QA prerelease named `debug-v…`, or use the existing [release 1.2.0](https://github.com/Tajoor621/PhoneKey23/releases/tag/v1.2.0).
2. Download `app-debug.apk`. It is a debug-signed test build, `minSdk` 24, for Android 7.0 through Android 17. The [Android CI runs](https://github.com/Tajoor621/PhoneKey23/actions/workflows/android.yml) also provide the debug artifact; pick a passing run. It is not the signed production file. A signed `PhoneKey23-release.apk` is published only when the release signing secrets are present.
3. An APK with a different signing certificate will not install over the [v1.0.2](https://github.com/Tajoor621/PhoneKey23/releases/tag/v1.0.2) debug build when the certificates differ. Export profiles before uninstalling. Keystore-encrypted data can become unrecoverable.
4. Open PhoneKey, import a valid WireGuard `.conf` or scan its QR code, approve the VPN permission, and connect. “Connected” means a peer handshake was confirmed. If none arrives within 25 seconds, the app stays disconnected.

## Build Android locally

Open the `phonekey` directory in Android Studio with JDK 17, or run:

```bash
cd phonekey
./gradlew :core:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

GitHub Actions runs core unit tests, web typecheck/tests/build, and Android unit tests before uploading the debug APK artifact. Instrumented Compose UI tests run on an emulator matrix (API 24, 26, 31, 34, 36, and 37). A version tag (`v*`) publishes a **signed release APK only after** the core, web, emulator, and debug jobs pass and every signing secret is present. Successful main-branch CI publishes a commit-specific, explicitly debug-signed QA prerelease without changing the latest stable release. The production release job calls `apksigner` from build-tools 37.0.0 and fails if verification or the 16 KB library check fails. If a signing secret is missing, the release job fails closed. A debug APK is not substituted as that production asset. Debug prereleases can have different certificates across builds; export profiles securely before a reinstall.

Required GitHub Actions secrets for signed releases:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Keep the keystore and passwords private and backed up. Losing the keystore blocks in-place updates for anyone who installed a build signed with it. Never commit the keystore or the passwords.

## Repository map

```text
phonekey/     Android app and JVM core (parser, policy, tests)
docs/         GitHub Pages project site. Information and download only.
src/          Browser profile companion. It does not route traffic.
```

The browser companion can import, edit, and export profiles. It checks a WireGuard config and does not report a connection, because it cannot complete a handshake or route traffic. Importing a profile list assigns new ids and skips only matching normalized configurations, retaining distinct client profiles that share a provider’s server public key. New imports and edits are check-only unless you explicitly opt in to saving profiles. Previously saved and newly opted-in browser-companion profile keys are in unencrypted local storage; use the native Android app for private provider profiles.

The companion does not use accounts. `src/lib/auth`, `migrations/auth`, and `server/` stay in this workspace because the preview shell requires them. PhoneKey itself stores profiles only on the device.

The `/activate/` path on the project site is a handoff into `phonekey://activate` when the app is installed. The app does not register that https URL as a verified Android App Link, so Android will not claim it. The page does not connect a tunnel. Version 1.2.5 opens the normal native app directly from the custom scheme rather than showing a separate activation screen; it does not issue a connect request.

## License

[Apache License 2.0](LICENSE). The WireGuard tunnel library is also Apache-2.0.
