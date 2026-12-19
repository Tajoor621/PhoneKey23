# Verification blockers

- A/B/C: each Gradle invocation failed while downloading Gradle 9.3.1 with `java.net.SocketException: Network is unreachable` (see baseline). The same failure occurred three times; do not report compilation/test failures as assertion failures. The environment only has JDK 21 and no Android SDK/adb/emulator, no JDK 17, no WireGuard tooling.
- E: no built debug APK; check-16kb exited 9.
- F: no release job executed, no signing secrets or SDK available. Do not create a real signing key or publish a release.
- G: no Android device or disposable live WireGuard endpoint; no real handshake or traffic verification.
