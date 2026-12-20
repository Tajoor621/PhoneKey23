# Installed setup guide vs native Android VPN — 1.2.5

Owner report: an installed PhoneKey23 shortcut opens the public landing page. The screenshot matches the Pages PWA, which cannot access Android VpnService. The native client is the APK with package com.phonekey.vpn.

## Changes

- Installed guide is named PK23 Setup, preserving its manifest id, start URL, service-worker scope, actual advanced capabilities, privacy and local offline tools.
- First-screen actions open the native app by explicit user gesture or download the APK. Profile checker, provider guide, notes and installation instructions remain accessible. No simulated power/tunnel state in the web hero.
- The custom scheme opens the real MainActivity rather than an extra activation screen. It accepts only the exact action/scheme/host, does not forward incoming extras and does not request VPN connection.
- Shared gold phone/heart/keyhole artwork reflects “Connect loved ones through phone” across the native launcher, adaptive and monochrome status icons, Pages and web companion, including social card. Original generated artwork rendered to size-appropriate derivatives; circular/maskable crop margins preserved.
- Source version 1.2.5 / versionCode 10. App ID, namespace, signing alias, and minSdk 24 remain unchanged. No secrets or real provider configs are bundled.
- Previous 1.2.4 debug artifact was downloaded and its ZIP digest compared with the Actions API; ZIP integrity passed. See final-report.md for exact CI provenance. This is not a production-signed replacement, and a different signing certificate may prevent installing over any old native APK.
- Main and the published Pages site are intentionally not modified by this review branch.

## Regression and acceptance

Three original new install-flow assertions failed against the prior source, then passed after the fixes. New branding assertion failed against prior Chauffeur branding, then passed. Existing service-worker cache test now checks v6 and deletion of v5. Added native emulator test of the real app handoff and rejection of forwarded extras; it must run through the CI emulator matrix. Local typecheck, npm test and production build succeeded; version-enforcement script verified 1.2.5 (10) exceeds v1.2.0 (5). New instrumentation and actual 1.2.5 debug build require the new CI run. Browser visual refresh could not run because Chromium is unavailable and its Playwright download failed with ECONNRESET; old manifest screenshots are historical, not a refreshed UI proof. No server or device is available for a real WireGuard handshake, traffic, disconnect, or reconnect test. Production signing requires the owner's private signing secrets and is not attempted.
