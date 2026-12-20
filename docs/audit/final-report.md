# PhoneKey23 maintenance audit — 1.2.4

**Review branch:** `fully-functional`. **Conclusion:** code changes and local web/core evidence are ready for review, but the user's complete acceptance definition is **NOT VERIFIED**. No Android APK or live VPN connection has been verified. The branch must not be treated as production-ready solely on this report.

## Gap matrix

Commit identifiers below are GitHub review-branch commit hashes. Every transferred commit tree was checked against the local tree. The GitHub object transfer recreates commit metadata; the local-to-remote mapping is recorded below. "Done" means the listed code and independent regression test completed; it does not imply the unrun full Android acceptance. Android integration and platform-specific behavior remain unverified.

| Gap | Status | Review commit | Evidence |
|---|---|---|---|
| G1 | Done | a567a1b | ConfigTextsTest, shared fixtures; actual pinned AAR directive probe in wg-quick.md; native UI unverified |
| G2 | Done | 76acb3c | ConfigTextsTest and 26 shared cases, Kotlin + TypeScript |
| G3 | Done | 46da36d | WireGuardConfigErrorsTest (2/2 directly against pinned AAR); save/engine integration unverified |
| G4 | Blocked | 9588827 | Implemented multiple picker and report; phonekey-import-intents.test.mjs passes; real picker/UI unverified |
| G5 | Blocked | 9588827, ccd6de0 | Explicit confirmation and safe content URI handling; source test passes; provider MIME/device unverified |
| G6 | Done | 6bd55ad | Core naming test; real QR scan unverified |
| G7 | Done | 6bd55ad | ProfileRepositoryTest atomic duplicate skip/replace; Android import UI unverified |
| G8 | Done | 509bf6c | ListenPort and documented single-peer form, parser/form tests; Android UI unverified |
| G9 | Blocked | a6c7333 | Secure-window source test passes; instrumentation added, screenshot behavior unverified |
| G10 | Done | 22d12e7 | Confirm/recover storage tests; Android confirmation UI unverified |
| G11 | Done | 7005cd0 | ProfileRepositoryTest envelope migration and pk1 edge case; Android Keystore integration unverified |
| G12 | Done | 6b24b8d | EngineOptionsTest fail-closed split filter; actual service/device unverified |
| G13 | Done | f90988a | ProfileRepositoryTest sync-before-rename and failure behavior |
| G14 | Done | 22d12e7 | ProfileRepositoryTest encrypted backup migration/retention/recovery |
| G15 | Done | a160bbf | store.test.ts opt-in, check-only, non-destructive handling of prior storage |
| G16 | Blocked | 0f058db | Release R8 enabled, keep rules; source test passes; release build/connection unverified |
| G17 | Blocked | 0f058db | Skippable battery prompt/settings action; source test passes; actual system settings unverified |
| G18 | Blocked | 0f058db | Documented specialUse review against Android guidance; all entry-point service starts unverified |
| G19 | Blocked | 6b24b8d | Include-only core regression; no live two-app device traffic test |
| G20 | Done | 008db16 | phonekey-secret-ignore.test.mjs |
| G21 | Done | 06510ea | phonekey-version.test.mjs (3/3), CI tag/CHANGELOG consistency; 8→9, 1.2.3→1.2.4 |
| G22 | Done | multiple above | 48 complete core tests and 2 pinned-library helper tests independently; Gradle invocation and Android-specific tests unverified |
| G23 | Done | 76acb3c | 26 shared JSON cases with generated disposable test key material, Kotlin and TS tests both pass; CI configured |

Branding: 6face3f applies the owner-provided image to native launcher/adaptive and status icons, in-app logo, Pages and web companion logos/favicons/PWA/social images. The small-size icon uses the emblem cropped for legibility, rather than shrinking the wide text to unreadable size. No app ID, namespace, signing alias or minimum SDK changed. Historical screenshots are evidence of prior branding, not live assets.

## Cleanup log

Separate cleanup commits and exact grep/checksum evidence are in [cleanup-plan.md](cleanup-plan.md). Removed:
- `.grok/favicon-preview.html`, `.grok/favicon-preview.png`, `.grok/preview.log`, `.grok/status` — 4c8442d, generated files, no build inputs.
- `screenshots/app-builder-built-mobile.png`, `screenshots/app-builder-built.png`, `screenshots/app-builder-built.json` — 303e491, identical PNG counterparts and generated verdict, not published assets.
- `phonekey/BASELINE.md` — 08afcdb, moved audit history to [historical-baseline.md](historical-baseline.md), linked from native README.

Retained both independently referenced favicons, GitHub Pages .nojekyll, preview scaffolding/auth/migrations, Vercel/startup configuration, skills referenced by legacy instructions, real historical screenshots and all build/license/lock files. Cleanup batch web acceptance succeeded; Android remained blocked by the same environment problem.

## Acceptance evidence

Baseline complete output: [baseline.md](baseline.md). Blockers and remediation: [blockers.md](blockers.md).

| Definition | Exact command | Result |
|---|---|---|
| A | `cd phonekey && ./gradlew :core:test` | NOT VERIFIED — baseline exit 1 wrapper network unreachable; two recovered Gradle attempts exit 1 unresolved AGP 9.1.1 |
| B | `cd phonekey && ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` | NOT VERIFIED — wrapper download exit 1; no SDK/APK; abortOnError not relaxed |
| C | `cd phonekey && ./gradlew :app:connectedDebugAndroidTest` | NOT VERIFIED — wrapper download exit 1; no emulator; CI matrix required |
| D | `npm ci` | PASS — exit 0, added 449 packages in 11s |
| D | `npm run typecheck` | PASS — exit 0, tsc --noEmit |
| D | `npm test` | PASS — 216 + 95 tests, all 311 pass, 0 fail, 0 skipped |
| D | `npm run build` | PASS — exit 0, Vite/Nitro build generated .vercel/output/nitro.json; database migration intentionally skipped because no DATABASE_URL |
| E | `cd phonekey && scripts/check-16kb.sh` | NOT VERIFIED — baseline exit 9, no built APK |
| F | Release signing guard, with missing variables and disposable environment keystore | Guard exits 1 without secrets and 0 with test material; full signed APK/build verification NOT VERIFIED |
| G | Device/server scenarios | NOT VERIFIED — no emulator/device/server; see [device-test.md](device-test.md) |

Supplemental JVM and parser verification is genuine compiler/JUnit execution, not Gradle claims:

```text
48 tests found
0 tests skipped
48 tests started
48 tests successful
0 tests failed
```

```text
2 tests found
0 tests skipped
2 tests started
2 tests successful
0 tests failed
```

The actual pinned WireGuard 1.0.20260102 AAR rejected each of the six wg-quick directives (UNKNOWN_ATTRIBUTE). See [wg-quick.md](wg-quick.md). Browser visual smoke NOT VERIFIED: Vite server failed to enumerate interfaces, and Playwright could not launch Chromium; no newly rendered screenshot.

## Decisions and limits

- D1: Deferred Xray/SSTP engine implementation. Their rejection remains covered; scope is WireGuard.
- D2: Preserved preview scaffolding because current companion build and tests use it. No blanket deletion.
- D3: Implemented check-only by default and explicit browser localStorage consent. Previously stored profiles remain accessible; the unencrypted storage warning remains. No key is automatically transmitted to a server.
- App-wide secure-window policy deliberately protects all native screenshots, not just the key/QR/export views; device confirmation required.
- Keep specialUse foreground-service declaration pending test of Android 14+ eligibility and starts. Documentation specifies the rationale rather than pretending the platform accepts every entry point.
- The best-effort in-app kill switch is process-alive only, may leak during tunnel replacement, and cannot guarantee protection on reboot or force-stop. Android Always-on VPN with Block connections without VPN is the system-level option.
- A real profile requires a configured server and matching key. No production or provider keys, configs, keystores, or credentials were added.
- Do not merge, publish, or distribute until A/B/C/E/F/G and CI are verified. The app cannot be honestly called fully functional yet.

## Verified local-to-GitHub commit mapping

| Local | GitHub review branch |
|---|---|
| 236aa20 | 2993827 |
| a233beb | 00a5165 |
| 8d3c847 | 4c8442d |
| efc51f5 | 303e491 |
| cfcf427 | 08afcdb |
| 7836f4c | af205d6 |
| 329d3df | 008db16 |
| 8db8f1f | 06510ea |
| 488039f | a160bbf |
| 3eaf451 | 6face3f |
| 1278595 | 76acb3c |
| a1080c4 | a567a1b |
| 2a5e7fb | 46da36d |
| f372b47 | 6b24b8d |
| d127743 | 7005cd0 |
| 9518597 | f90988a |
| b2130b0 | 509bf6c |
| d8a0abc | a6c7333 |
| d479db0 | 22d12e7 |
| 88e0999 | 6bd55ad |
| 5f1eb1e | 9588827 |
| 5e6013d | 0f058db |
| f8647d6 | ccd6de0 |

## Follow-up: CI evidence obtained 2026-12-20

The exact 1.2.4 review SHA `641d3d57bbb931adaa9e17657c5c1bcce5431da6` completed [Android run 50521769006](https://github.com/Tajoor621/PhoneKey23/actions/runs/50521769006) successfully. The job logs show core Gradle BUILD SUCCESSFUL in 1m 29s, Android unit/lint/debug/test-APK BUILD SUCCESSFUL in 2m 28s, and APK alignment "Verification successful". All six Compose emulator jobs (API 24, 26, 31, 34, 36, 37.0) concluded success; API 24 and 37.0 logs each show OK (7 tests). The web job also succeeded. The debug APK is artifact 17323795512; archive SHA-256 `0c381b961c5bd3762204e29aa8271000d76475b96b1b9339b037deb2b57d4fa6`, extracted APK SHA-256 `0424920d0dbda00b370a47553dd6a09ca96444943d0fc82cfa4b90e82faf25ca`. The release jobs were skipped on the review ref as designed. This supersedes the local-only A/B/C/D/E verification limitations **for 1.2.4**. It does not prove a real VPN handshake or production signing, and later changes need their own CI.
