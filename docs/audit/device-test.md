# Device acceptance — NOT VERIFIED

No Android SDK, adb, emulator, hardware device, or live disposable WireGuard endpoint is available in this execution environment. No handshake, data flow, traffic isolation, screenshot restriction, or release APK behavior was observed. The following checklist is for owner/CI follow-up, not a claim of execution.

## Setup

Use an isolated Linux test server with WireGuard enabled and a routable address reachable by the test device. Generate fresh client and server keys locally with the WireGuard tools; never commit them or their generated configs. Configure a dedicated test tunnel subnet and server forwarding/NAT as appropriate, restrict traffic to the test environment, and verify the peer's public key and permitted client address. Obtain API 24 and 37 emulators (and CI matrix), plus a device if possible. Build debug and the disposable-key release APK, inspect app/manifest compatibility and run the instrumented tests. Record logs with keys, endpoints and private data redacted.

| Scenario | Expected observation | Result |
|---|---|---|
| API 24 and API 37 connectedDebugAndroidTest | All assertions pass | NOT VERIFIED |
| File imports (multiple and duplicate) | Report imported, skipped or safe errors; replace only when chosen | NOT VERIFIED |
| Open with/share .conf MIME types | Explicit import confirmation; cancellation never saves | NOT VERIFIED |
| QR import | Endpoint host + index, confirmation for duplicate | NOT VERIFIED |
| Paste, single-peer form (including ListenPort), bundle | Valid profiles import; malformed/unsupported fields fail safely | NOT VERIFIED |
| Key screens, QR and export | System screenshot and recent-app thumbnails omit sensitive content | NOT VERIFIED |
| Connect | Server and app observe a real handshake | NOT VERIFIED |
| Traffic | Reach a test destination through the tunnel and observe server traffic | NOT VERIFIED |
| Disconnect | Tunnel removed; app updates state | NOT VERIFIED |
| Forced drop / auto-reconnect | Same profile recovers while enabled | NOT VERIFIED |
| Kill-switch hold | Process-alive hold blocks traffic, allowing for documented replacement gap | NOT VERIFIED |
| Include-only split tunnel | Selected app tunnels, other test app bypasses; empty selection fails closed | NOT VERIFIED |
| Exclude split tunnel | Selected app bypasses, other test app tunnels | NOT VERIFIED |
| Boot auto-connect | App restores selected profile when setting/permissions allow | NOT VERIFIED |
| Quick Settings tile | Connect/disconnect and service state are synchronized | NOT VERIFIED |
| Notification actions | Disconnect and reconnect from the notification work | NOT VERIFIED |
| No-handshake | Unreachable disposable endpoint triggers the 25-second failure path | NOT VERIFIED |
| Battery optimization setting | Skippable; system settings open and optional exemption works | NOT VERIFIED |
| Android 14+ foreground service | Start through boot, tile and notification; check platform restrictions | NOT VERIFIED |
| Signed/minified APK | Install disposable-key APK, connect, confirm real handshake/traffic | NOT VERIFIED |
| 16 KB compatibility | Actual APK passes check-16kb.sh | NOT VERIFIED |

Use a separate test profile for the unreachable endpoint and delete all disposable key material after verification. Do not publish a disposable-key release or install it over a production-signed app.
