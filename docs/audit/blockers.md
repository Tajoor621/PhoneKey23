# Verification blockers

- A/B/C: each Gradle invocation failed while downloading Gradle 9.3.1 with `java.net.SocketException: Network is unreachable` (see baseline). The same failure occurred three times; do not report compilation/test failures as assertion failures. The environment only has JDK 21 and no Android SDK/adb/emulator, no JDK 17, no WireGuard tooling.
- E: no built debug APK; check-16kb exited 9.
- F: no release job executed, no signing secrets or SDK available. Do not create a real signing key or publish a release.
- G: no Android device or disposable live WireGuard endpoint; no real handshake or traffic verification.

## Follow-up after baseline

- Recovered the pinned Gradle 9.3.1 distribution and JDK 17 without modifying the repository toolchain or disabling HTTPS verification. Both subsequent Gradle attempts failed in root configuration resolving `com.android.application:com.android.application.gradle.plugin:9.1.1`; no Gradle assertion, Android compilation or lint result exists. Stopped further retries of that blocker.
- Independently compiled the complete core Kotlin source/test set with Kotlin 2.2.21, the pinned dependency versions, JDK 17, and JUnit console. All 48 tests passed. Two native parser-error helper tests also passed directly against the pinned WireGuard AAR. These are supplemental tests, not a substitute for Gradle/SDK acceptance.
- The native file-sync ordering/failure test uses the actual JVM file descriptor sync with an injected synchronizer; syscall tracing is unavailable (ptrace denied).
- The local signing preflight script exits 1 without secrets and exits 0 with a disposable environment-supplied keystore. No release APK was built or signed.
- Browser smoke: local Vite development server failed with `uv_interface_addresses: Unknown system error 1`; Playwright launch failed with `/usr/lib/chromium/chromium: not found`. No fresh screenshot or runtime visual verdict.
