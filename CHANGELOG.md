# Changelog

## 1.2.5 — separate native and web installation

- Replace the misleading device mock-up on the installed setup guide with real native-app handoff, APK download, private local profile checking and setup actions. Preserve the PWA identity while using the distinct launcher name PK23 Setup.
- Open the native app directly from the exact `phonekey://activate` link; do not forward incoming intent extras or send a connect request.
- Replace earlier artwork with a gold phone/heart/keyhole icon reflecting the bio “Connect loved ones through phone” across the Android launcher, home UI, Pages, web companion and social artwork.
- Increment versionCode to 10 and refresh scoped offline cache v6. A live WireGuard peer is still required; no server or production signing credential is bundled.

## 1.2.4 — functional review branch

- Branding: Use the supplied gold Ali Mubarik Chauffeur artwork across the native launcher/home, Pages and web companion; keep PhoneKey's app name and package identity.
- G1: Strip unsupported wg-quick directives from imports and identify them in import feedback; never execute desktop hooks.
- G3: Surface native parser section, field and reason, without raw exception text or private keys.
- G2/G23: Validate literal IP/CIDR fields, DNS, MTU and ListenPort in both parsers using shared regression fixtures.
- G4/G5: Multi-document selection and per-file results; accept confirmed external content-document opens/shares with no silent profile save.
- G6/G7: Name QR imports from the endpoint host and an available number; atomically detect matching imports and offer skip or replacement.
- G8: Add optional ListenPort to the single-peer manual form and document multi-peer import.
- G9: Request secure windows for native profile screens, QR dialogs, camera scanning and export flow.
- G10/G14: Add confirmed unreadable-storage recovery with encrypted backups and five-copy retention; migrate readable legacy entries before backup.
- G11: Store encrypted profile configs in a versioned JSON envelope; migrate readable legacy entries and encrypt plaintext beginning with pk1:.
- G12: Reject an empty include-only split list at the engine boundary and filter generation; disabled split tunneling never sends include-only options.
- G13: Flush and fsync temporary encrypted profile files before atomic replacement; retain the previous file on sync failure.
- G15: Default browser imports/forms/edits to check-only, with explicit consent before storing new or changed keys. Previously saved profiles remain accessible.
- G16/G17/G18: Enable release R8 with conservative keep rules, add an optional battery-settings prompt and document foreground-service type review. Device and release validation remain pending.
- G20: Ignore private configuration and signing files throughout the repository.
- G21: Check versionCode against the prior production tag and versionName against this changelog.

## 1.2.3 — repository reliability audit

- Preserve distinct VPN configurations that share a provider's WireGuard server key; skip only matching normalized configurations in profile-list import.
- Reject multiple Interface sections and conflicting singleton settings across Android and the browser parser.
- Preserve the last successfully read recovery settings if settings storage temporarily fails during a dropped tunnel or retry; clear stale service-relaunch flags and safely close block interfaces.
- Preserve notification/Quick Settings connect requests across activity recreation, prevent overlapping permission prompts, and apply rapid split-tunnel picker changes against current settings.
- Fix browser import/validation feedback, current release links, QR camera lifecycle, image decoding cleanup, and stale checked-profile status. Explicitly warn about unencrypted browser profile storage.
- Retain the last good public guide on network and HTTP errors; update the service worker cache version. Add parser, recovery, offline, Android Keystore, and VPN service manifest regression tests. The advanced PWA manifest is unchanged.

## 1.2.2 — Pages manifest enhancement

- Expand web app manifest metadata and add genuine in-scope local file checking, notes, public-link share target, protocol actions, install shortcuts, launch/display preferences, Windows widget and Edge sidebar.
- Add locally executed background/periodic sync to refresh public offline guide pages; keep private VPN data out of caches and network requests.
- Record the PWABuilder quality target and limitations. No invented rating IDs, external origin associations, or push infrastructure.

## 1.2.2

- Add an installable GitHub Pages setup guide with scoped web manifest, raster app icons, and static-only offline caching.
- Add direct Android profile setup and import for user-issued OctoHide VIP and Proton VPN WireGuard configurations.
- Add default-on automatic recovery independent of the kill switch, three bounded retries, and cancelable recovery UI in Home, notification, and Quick Settings.
- Warm Android test dependencies before the emulator matrix and limit concurrent downloads to reduce Maven rate-limit failures.

## 1.2.1

- Cancel pending handshakes and serialize service / backend operations, including reconnect and revocation.
- Use a runtime keepalive for idle client profiles, monitor stale handshakes, and let WireGuard roam across networks.
- Fail safely on empty or invalid include-only split lists. Validate all peer endpoints and native WireGuard configs before saving.
- Fix profile file/bundle imports, bounded reads, atomic encrypted writes, and export error reporting; preserve the actual active profile.
- Restore the Quick Settings and notification consent flow, and permit cancelling or releasing an in-app block from the home screen.
- Publish explicit debug QA prereleases after CI; keep production releases dependent on the existing signing secrets.

## 1.2.0

Runs on Android 7.0 (API 24) through Android 17 (API 37). WireGuard tunnel 1.0.20260102 itself requires API 24, so Android 7.0 is the oldest version this client can install on.

- `minSdk` is 24. Android 7 has no `startForegroundService`, so the VPN service is started with `startService` there and with `startForegroundService` on Android 8 and newer.
- Android 7 does not load the variable font files. Those need Android 8, so Android 7 uses the system serif and sans fonts. Launcher icons also have a non-adaptive fallback, because Android 7 cannot resolve the adaptive icon.
- `compileSdk` and `targetSdk` are 37. Toolchain: Android Gradle Plugin 9.1.1, Gradle 9.3.1, Kotlin 2.2.21, Compose BOM 2026.09.00. Built-in Kotlin and the new AGP DSL stay off so the existing Kotlin plugin still applies. The SDK package is `platforms;android-37.0` (there is no `platforms;android-37`); the build aliases `platforms/android-37` to that directory so `compileSdk 37` can find it. Build tools are 37.0.0. Emulator checks cover API 24 and API 37.0.
- On Android 17 the app asks for local-network access only when the selected endpoint is on the LAN, link-local, or a local name. A public endpoint does not show that prompt. Denying it still allows a public endpoint, and tells you a LAN server will not handshake.
- Profile sealing and WireGuard key checks use `java.util.Base64`, which Android 7 does not have. Core library desugaring supplies it. Instrumented UI tests use Espresso 3.7.0 because Android 17 removed `InputManager.getInstance`.
- Release 1.2.0 attaches `app-debug.apk`, the debug-signed test build for Android 7.0 through Android 17. It is not the signed production APK.
- Disconnect and VPN revoke now cancel a delayed reconnect before it can open a second WireGuard tunnel. The stop is recorded before the teardown coroutine starts, so a sleeper that wakes afterwards does not call connect.

## 1.1.0

Correctness and Android 16 target for the WireGuard client. No new protocols.

- Profiles decrypt one at a time. A bad entry is shown by name and id, the original `profiles.json` is kept, and the first later save copies it to `profiles.json.bak-<timestamp>` before writing. Loading no longer runs on app startup's main thread.
- Split tunneling writes `IncludedApplications` and `ExcludedApplications`, the keys WireGuard tunnel 1.0.20260102 actually parses. `AllowedApplications` was rejected by that parser.
- Importing a profile bundle assigns a new id. A profile with the same WireGuard public key is skipped instead of replacing the one you already have. The result counts imported, skipped, and failed.
- Boot auto-connect only starts the foreground service. The handshake runs in the service. If Android blocks that start, a notification asks you to tap Connect. Revoked VPN consent does not start anything.
- The connect wake lock is held for the whole attempt, with a 60 second cap, and released when the attempt finishes.
- The DNS lookup that warns about an unresolved endpoint runs beside the connect path, with a 3 second timeout. It cannot delay the tunnel.
- Notification Connect opens the app, which still asks for VPN consent. Notification Disconnect still disconnects.
- `phonekey://activate` is the only app deep link. The https Pages URL is a handoff, not a verified App Link.
- `localhost` is allowed as a WireGuard endpoint. Documentation names and the RFC 5737 ranges are still rejected.
- `targetSdk` and `compileSdk` are 36. Toolchain: Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Gradle 8.13, Compose BOM 2026.06.01 (Compose 1.11.4). BOM 2026.09.00 pulls Compose 1.12, which refuses to compile unless the project moves to compileSdk 37 and AGP 9. WireGuard tunnel stays at 1.0.20260102, the newest published artifact.
- After a drop or a network change, WireGuard is shut down and PhoneKey’s own VPN service is started again before the next handshake. The library’s shutdown stops the service; starting the removed library service left the tunnel down. A kill-switch block is applied only after that shutdown, and it falls back to IPv4 when the device rejects an IPv6 route.
- A sealed profile file is not rewritten on every launch. Only a file that still has a plaintext config is sealed again.
- 64-bit native libraries in tunnel 1.0.20260102 are 16 KB aligned. 32-bit libraries in that artifact are 4 KB aligned; 16 KB devices do not load them.

## 1.0.2

Debug-signed test build. WireGuard only. See the 1.0.2 GitHub release.
