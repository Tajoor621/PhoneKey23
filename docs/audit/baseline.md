# Untouched acceptance baseline

Base commit: `e632c4222358efe603748a0d7c8d2fdb5b6d10f4`

Environment: openjdk version "21.0.13.1" 2026-11-17; v24.24.0; SDK=not installed; adb=unavailable; emulator=unavailable; wg=unavailable.


## A

```text
$ bash -c cd phonekey && ./gradlew :core:test
Downloading https://services.gradle.org/distributions/gradle-9.3.1-bin.zip

Exception in thread "main" java.net.SocketException: Network is unreachable
	at java.base/sun.nio.ch.Net.connect0(Native Method)
	at java.base/sun.nio.ch.Net.connect(Net.java:601)
	at java.base/sun.nio.ch.Net.connect(Net.java:590)
	at java.base/sun.nio.ch.NioSocketImpl.connect(NioSocketImpl.java:583)
	at java.base/java.net.Socket.connect(Socket.java:751)
	at java.base/sun.net.NetworkClient.doConnect(NetworkClient.java:178)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:539)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:598)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:596)
	at java.base/java.security.AccessController.doPrivileged(AccessController.java:571)
	at java.base/sun.net.www.http.HttpClient.privilegedOpenServer(HttpClient.java:595)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:639)
	at java.base/sun.net.www.protocol.https.HttpsClient.<init>(HttpsClient.java:265)
	at java.base/sun.net.www.protocol.https.HttpsClient.New(HttpsClient.java:378)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.getNewHttpClient(AbstractDelegateHttpsURLConnection.java:205)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect0(HttpURLConnection.java:1281)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect(HttpURLConnection.java:1146)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.connect(HttpURLConnection.java:1075)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:181)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream0(HttpURLConnection.java:1707)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream(HttpURLConnection.java:1632)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.getInputStream(HttpsURLConnectionImpl.java:223)
	at org.gradle.wrapper.Install.forceFetch(SourceFile:2)
	at org.gradle.wrapper.Install$1.call(SourceFile:8)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:67)

Exit status: 1
```

## B

```text
$ bash -c cd phonekey && ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
Downloading https://services.gradle.org/distributions/gradle-9.3.1-bin.zip

Exception in thread "main" java.net.SocketException: Network is unreachable
	at java.base/sun.nio.ch.Net.connect0(Native Method)
	at java.base/sun.nio.ch.Net.connect(Net.java:601)
	at java.base/sun.nio.ch.Net.connect(Net.java:590)
	at java.base/sun.nio.ch.NioSocketImpl.connect(NioSocketImpl.java:583)
	at java.base/java.net.Socket.connect(Socket.java:751)
	at java.base/sun.net.NetworkClient.doConnect(NetworkClient.java:178)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:539)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:598)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:596)
	at java.base/java.security.AccessController.doPrivileged(AccessController.java:571)
	at java.base/sun.net.www.http.HttpClient.privilegedOpenServer(HttpClient.java:595)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:639)
	at java.base/sun.net.www.protocol.https.HttpsClient.<init>(HttpsClient.java:265)
	at java.base/sun.net.www.protocol.https.HttpsClient.New(HttpsClient.java:378)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.getNewHttpClient(AbstractDelegateHttpsURLConnection.java:205)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect0(HttpURLConnection.java:1281)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect(HttpURLConnection.java:1146)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.connect(HttpURLConnection.java:1075)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:181)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream0(HttpURLConnection.java:1707)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream(HttpURLConnection.java:1632)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.getInputStream(HttpsURLConnectionImpl.java:223)
	at org.gradle.wrapper.Install.forceFetch(SourceFile:2)
	at org.gradle.wrapper.Install$1.call(SourceFile:8)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:67)

Exit status: 1
```

## C

```text
$ bash -c cd phonekey && ./gradlew :app:connectedDebugAndroidTest
Downloading https://services.gradle.org/distributions/gradle-9.3.1-bin.zip

Exception in thread "main" java.net.SocketException: Network is unreachable
	at java.base/sun.nio.ch.Net.connect0(Native Method)
	at java.base/sun.nio.ch.Net.connect(Net.java:601)
	at java.base/sun.nio.ch.Net.connect(Net.java:590)
	at java.base/sun.nio.ch.NioSocketImpl.connect(NioSocketImpl.java:583)
	at java.base/java.net.Socket.connect(Socket.java:751)
	at java.base/sun.net.NetworkClient.doConnect(NetworkClient.java:178)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:539)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:598)
	at java.base/sun.net.www.http.HttpClient$1.run(HttpClient.java:596)
	at java.base/java.security.AccessController.doPrivileged(AccessController.java:571)
	at java.base/sun.net.www.http.HttpClient.privilegedOpenServer(HttpClient.java:595)
	at java.base/sun.net.www.http.HttpClient.openServer(HttpClient.java:639)
	at java.base/sun.net.www.protocol.https.HttpsClient.<init>(HttpsClient.java:265)
	at java.base/sun.net.www.protocol.https.HttpsClient.New(HttpsClient.java:378)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.getNewHttpClient(AbstractDelegateHttpsURLConnection.java:205)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect0(HttpURLConnection.java:1281)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.plainConnect(HttpURLConnection.java:1146)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.connect(HttpURLConnection.java:1075)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:181)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream0(HttpURLConnection.java:1707)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream(HttpURLConnection.java:1632)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.getInputStream(HttpsURLConnectionImpl.java:223)
	at org.gradle.wrapper.Install.forceFetch(SourceFile:2)
	at org.gradle.wrapper.Install$1.call(SourceFile:8)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:67)

Exit status: 1
```

## D1

```text
$ npm ci --fetch-retries=0 --fetch-timeout=15000
npm warn Unknown env config "http-proxy". This will stop working in the next major version of npm. See `npm help npmrc` for supported config options.
npm warn deprecated recharts@2.15.4: 1.x and 2.x branches are no longer active. Bump to Recharts v3 to receive latest features and bugfixes. See https://github.com/recharts/recharts/wiki/3.0-migration-guide
npm warn deprecated eslint@9.39.5: This version is no longer supported. Please see https://eslint.org/version-support for other options.

added 449 packages in 13s
npm notice
npm notice New major version of npm available! 11.21.3 -> 12.2.3
npm notice Changelog: https://github.com/npm/cli/releases/tag/v12.2.3
npm notice To update run: npm install -g npm@12.2.3
npm notice

Exit status: 0
```

## D2

```text
$ npm run typecheck
npm warn Unknown env config "http-proxy". This will stop working in the next major version of npm. See `npm help npmrc` for supported config options.

> typecheck
> tsc --noEmit


Exit status: 0
```

## D3

```text
$ npm test
npm warn Unknown env config "http-proxy". This will stop working in the next major version of npm. See `npm help npmrc` for supported config options.

> test
> node --test 'scripts/**/*.test.mjs' && node --experimental-strip-types --test src/lib/app-data/app-data.test.ts src/lib/app-data/readiness-schedule.test.ts src/lib/auth/gate-identity.test.ts src/lib/auth/sign-in-gate.test.ts src/lib/preview-path-prefix.test.ts src/lib/phonekey/parse.test.ts

✔ non-canvas app with no custom card gets a soft BRAND NOTE (utility exception) (2.355633ms)
✔ non-canvas app with a compliant card is silent (1.256198ms)
✔ card file without site.json card=custom warns (0.624769ms)
✔ card file with missing site.json warns for card=custom (0.468997ms)
✔ card file with invalid site.json warns for card=custom (0.627123ms)
✔ oversized card warns for non-canvas apps too (0.829594ms)
✔ canvas app with no card warns 'missing' and missing og:type (0.560233ms)
✔ canvas card without type still warns for og:type (0.480755ms)
✔ oversized card warns on the scraper budget (jpg and legacy png) (2.853464ms)
✔ compliant game (custom card + site.json type + x-banner) is silent (0.969451ms)
✔ __root.tsx og:type no longer satisfies the canvas gate (0.609527ms)
✔ oversized x-banner warns on the same scraper budget as og.jpg (2.009979ms)
✔ legacy png + site.json type still needs the X feed card (0.450971ms)
✔ siteDeclaresOgTypeGame reads the site contract (0.104255ms)
✔ a fresh og-pending marker silences the whole gate view (0.319825ms)
✔ a stale og-pending marker is ignored and the warnings return (0.250072ms)
✔ the marker goes stale on the clock, not on the file (0.334297ms)
✔ no marker means nothing is in flight (0.236632ms)
✔ parseBrandCheckArgs takes --game, --placeholder-ok and --root, and rejects the rest (0.301619ms)
✔ cli: a game missing its card reports JSON and exits 1 (90.638774ms)
✔ cli: a compliant game passes (69.48125ms)
✔ cli: the task's own marker is reported, not honoured (122.293835ms)
✔ cli: a bad argument fails with JSON on stderr (91.796184ms)
✔ cli: a non-game with no card fails too — the pass exists to produce one (104.250551ms)
✔ cli: --placeholder-ok is how a plain-utility pass reports no card as expected (163.953466ms)
✔ cli: a non-game with a compliant card passes (85.225923ms)
✔ SKILL.md and AGENTS.md name the marker path and bound this script uses (0.56427ms)
✔ the sections that own the brand-task prohibition never affirm a wait (0.90773ms)
✔ SKILL.md tells the pass to self-check with the flag this CLI accepts (0.254639ms)
✔ normalizes whitespace before hashing (2.223467ms)
✔ nullish and blank body text normalize to the empty string (0.218104ms)
✔ body text prefix is normalized and capped (0.205135ms)
✔ identical runs do not diverge (1.186014ms)
✔ status change diverges (0.512412ms)
✔ title change diverges (0.170824ms)
✔ title comparison is skipped when either side lacks one (0.125076ms)
✔ canvas disappearing diverges; canvas appearing does not (0.527695ms)
✔ horizontal overflow appearing diverges; clearing does not (0.150193ms)
✔ new console errors diverge (0.173428ms)
✔ errors already present in the baseline do not re-diverge (0.092277ms)
✔ body text collapse diverges (0.145196ms)
✔ body text dropping to zero reports collapse (0.085166ms)
✔ zero-length baseline reports growth via the hash branch, not collapse (0.104084ms)
✔ hash mismatch with a trivial length delta and same page start is tolerated (0.058487ms)
✔ hash mismatch with a trivial length delta but changed page start diverges (0.06741ms)
✔ prefix check is skipped when either side lacks a prefix (0.344002ms)
✔ length-delta tolerance boundary: 50 tolerated, 51 diverges (500-char baseline) (0.115622ms)
✔ length-delta floor dominates small baselines: 20 tolerated, 21 diverges (100-char baseline) (0.14084ms)
✔ collapse boundary: exactly half is 'changed', one below is 'collapsed' (0.089784ms)
✔ missing baseline viewport diverges (0.065136ms)
✔ empty or null baseline diverges for every viewport (0.083474ms)
✔ degenerate current verdict fails closed (0.159227ms)
✔ multiple signals across viewports all accumulate (0.077635ms)
✔ baselineComparison round-trips a valid baseline (0.126899ms)
✔ baselineComparison fails closed on malformed or wrong-shape baselines (1.566971ms)
✔ parseSmokeArgs defaults (0.167099ms)
✔ parseSmokeArgs consumes --baseline without shifting positionals (0.066379ms)
✔ parseSmokeArgs rejects a trailing --baseline flag (0.050705ms)
✔ parseSmokeArgs supports the --baseline= form (0.05436ms)
✔ parseSmokeArgs rejects unknown flags instead of treating them as positionals (0.052478ms)
✔ parseSmokeArgs env fallback and flag precedence (0.096714ms)
✔ derivedPaths handles .png, .PNG, and extensionless inputs (0.148391ms)
✔ exitCodeFor: clean run exits 0 (0.092798ms)
✔ exitCodeFor: errors in any single viewport exit 2 (0.058748ms)
✔ exitCodeFor: navigation failure in any viewport exits 1, beating errors (0.150294ms)
✔ exitCodeFor: 4xx boundary and missing status (0.088381ms)
✔ exitCodeFor: no viewport data is a failure (0.054471ms)
✔ browser-smoke wires the guard and verdict helpers (0.269421ms)
✔ browser-smoke file I/O only touches guarded paths (0.371583ms)
✔ the flag predicate matches src/lib/auth (1.104672ms)
✔ reads the value a live dev server resolved (0.300887ms)
✔ a server started without the flag reads as sign-in on (0.111746ms)
✔ agreement passes (0.210173ms)
✔ divergence fails in either direction (0.197985ms)
✔ an unobservable dev server is indeterminate, not agreement (0.125627ms)
✔ a dev server that cannot be reached probes as null (0.154239ms)
✔ a server without the endpoint probes as null, not as agreement (0.219697ms)
✔ only a divergence warns the smoke verdict (0.618099ms)
✔ the build side resolves the template's shipped app-env (0.426595ms)
✔ the CLI reports rather than silently passing when run via a symlink (93.161206ms)
✔ injects before </head> (3.171186ms)
✔ injects the extensions script without a project id (0.501346ms)
✔ injects project id on the script and meta when provided (0.370822ms)
✔ does not duplicate grok:app_id (0.640973ms)
✔ omits x:creator tags without both creator values (0.836023ms)
✔ injects x:creator tags when both creator values are set (1.493661ms)
✔ escapes x:creator values (0.141521ms)
✔ does not duplicate x:creator tags (0.377041ms)
✔ platform chrome overwrites share-card metas and always sets og:title (0.67896ms)
✔ does not duplicate twitter:card or og:title (0.433916ms)
✔ a baked site.image is treated as a custom card (0.509448ms)
✔ baked identity does not need a workspace filesystem (0.346355ms)
✔ a public card file wins over a baked site without card=custom (0.508286ms)
✔ public/og.png wins when jpg is absent (0.287207ms)
✔ resolveOgCardAsset: disk file, then bake, then empty (placeholder) (0.32264ms)
✔ snapshotOgIdentity stamps card=custom from a public card file (0.20829ms)
✔ snapshotOgIdentity stamps banner from public/x-banner.jpg (0.375108ms)
✔ emits x:game:image for a public host when site.banner is set (0.303341ms)
✔ does not emit x:game:image without a public host or banner (0.268459ms)
✔ site title Grok App is a real name, not a sentinel (0.163674ms)
✔ published grok.me slug is still a title fallback (0.565982ms)
✔ rejects Vercel system hosts as og:image origins (0.099819ms)
✔ published VITE_PUBLIC_HOSTNAME wins over request Host for og:image (0.28227ms)
✔ vercel Host without a public hostname emits no og:image (0.168711ms)
✔ emits og:image for a public host and prefers a custom card (0.497139ms)
✔ placeholder og:image appends site.color when it is 6-digit hex (0.41067ms)
✔ document title entities are not double-escaped on og:title (0.283521ms)
✔ site.json title wins over the host slug (0.146388ms)
✔ injects into documents with no head element (0.338543ms)
✔ streaming injector matches </HEAD> case-insensitively (0.665259ms)
✔ omits the extensions script when the deployer disables it (0.502116ms)
✔ keeps the extensions script on commercial when the deployer enables it (0.261218ms)
✔ does not duplicate the extensions script (0.306827ms)
✔ is idempotent (0.234218ms)
✔ uses the app name in the injected title tag (0.34945ms)
✔ streaming injector handles </head> split across chunks (0.455828ms)
✔ streaming injector passes post-head chunks through untouched (0.306656ms)
✔ streaming injector falls back when no </head> is seen (0.233016ms)
✔ detects install query (0.23581ms)
✔ filters non-document paths (0.341708ms)
✔ strips install params from the app link (1.792986ms)
✔ names the install page from host slug (0.168951ms)
✔ rejects hosts that are not plain slugs (0.095281ms)
✔ renders install page markup (0.288348ms)
✔ escapes host-derived values in the install page (0.152177ms)
✔ renders the manifest with the per-app name (0.16147ms)
✔ vite config keeps the nitro serverDir wiring (0.301128ms)
✔ nitro middleware and its bundled assets exist (0.250793ms)
✔ vite plugin bakes og identity as a virtual module (0.124986ms)
✔ _migrations keys on basename, not path (1.437287ms)
✔ a file already applied from another directory does not re-apply (0.743997ms)
✔ pending migrations are returned in name order (9.105812ms)
✔ non-.sql entries are dropped (readdir also yields the auth/ directory) (0.186878ms)
✔ the auth schema ships outside the globbed directory (0.323041ms)
✔ this workspace's auth schema copy is byte-identical to its source (0.171064ms)
✔ the copy check reads both files and catches an edit (0.77994ms)
✔ manifest is scoped to the Pages project and is explicit about native VPN (1.825014ms)
✔ both project pages link the manifest and service worker registration (1.232633ms)
✔ worker precaches the guide, recovers offline, and leaves private/external traffic alone (18.98922ms)
✔ advanced manifest capabilities point to implemented in-scope routes (0.724397ms)
✔ local profile checker shows only structure and never the underlying private key (3.023867ms)
✔ setup notes reject configuration credentials and can save and clear ordinary notes (1.424188ms)
✔ protocol command and shared link are allowlisted and queries are cleared (4.393373ms)
✔ manifest screenshots are actual correctly sized JPEG files in both form factors (0.698479ms)
✔ parsePreviewArgs accepts the two actions (1.928057ms)
✔ parsePreviewArgs rejects missing, unknown and extra arguments (0.288399ms)
✔ parsePid reads a pidfile and rejects junk (0.207138ms)
✔ parsePgid reads the pgrp field past a comm containing spaces (0.279715ms)
✔ parseListenerInodes picks LISTEN sockets on the wanted port only (0.380666ms)
✔ parseListenerInodes reads the tcp6 dump the same way (0.251134ms)
✔ looksLikePreviewProcess matches the npm wrapper and its vite child (0.38947ms)
✔ looksLikePreviewProcess spares the sibling scripts and re-used pids (0.188741ms)
✔ previewOwners trusts port owners and dedupes the pidfile pid (0.204194ms)
✔ previewOwners adds a pidfile pid whose command line is still the preview (0.303601ms)
✔ previewOwners drops a stale pidfile pid re-used by another process (0.152257ms)
✔ previewOwners drops a pidfile pid that no longer exists (0.234179ms)
✔ previewOwners on a free port with no pidfile signals nothing (0.10116ms)
✔ stopOutcome fails when a pid survives or the port is still held (0.206608ms)
✔ stopOutcome reports a verified free port (0.122663ms)
✔ stopOutcome fails on a listener whose owner cannot be attributed (0.105116ms)
✔ terminatePids SIGTERMs live pids and skips dead ones (0.375038ms)
✔ terminatePids escalates to SIGKILL when SIGTERM is ignored (0.270773ms)
✔ terminatePids reports a pid that survives SIGKILL as stubborn (0.200938ms)
✔ terminatePids on a free port signals nothing (0.243783ms)
✔ preview: a successful sign-out clears the token, then redirects (2.244798ms)
✔ preview: a rejected sign-out still clears the token and redirects (0.335419ms)
✔ preview: a sign-out that throws synchronously still clears and redirects (0.212907ms)
✔ preview: a sign-out that never settles clears and redirects once the wait expires (8.182188ms)
✔ preview: no bearer means nothing to invalidate, so no request is made (0.414296ms)
✔ preview: a stored bearer is still invalidated server-side (0.223853ms)
✔ deployed: a confirmed sign-out clears the token, then redirects (0.188551ms)
✔ deployed: a sign-out that never settles throws and does NOT redirect (23.729485ms)
✔ deployed: a rejected sign-out throws and does NOT redirect (0.582717ms)
✔ deployed: the timeout is distinguishable from a rejection (20.242673ms)
✔ settleWithin reports the outcome and never rejects (21.126228ms)
✔ settleWithin waits its full window, then gives up rather than hanging (0.534906ms)
✔ pre-sign-in: the preview clear gives up at the preview bound (0.465012ms)
✔ pre-sign-in: a deployed session gets the deployed window, not the preview one (0.331854ms)
✔ pre-sign-in: a failed clear never blocks sign-in (0.207849ms)
✔ pre-sign-in: the preview skips the request when there is no bearer (0.090544ms)
✔ every sign-out bound comes from one rule (0.048111ms)
✔ the defaults are bounded, and deployed waits longer than preview (0.261639ms)
✔ keeps VITE_-prefixed string entries (1.455745ms)
✔ drops non-VITE keys, non-string values and malformed documents (0.188971ms)
✔ a missing app-env.json is a clean no-op (0.299495ms)
✔ reads the app env from a workspace (0.231334ms)
✔ an explicit process-env override wins over the file (0.212386ms)
✔ the template ships auth off (0.313386ms)
✔ vite loadEnv resolves the wrapped value (0.223282ms)
✔ the wrapped command runs with the app env applied (186.692172ms)
✔ the wrapped command sees an explicit override, not the file value (192.732662ms)
✔ the wrapper propagates the command's exit code (151.57109ms)
✔ a signal-killed command is never reported as success (171.275411ms)
✔ the CLI still runs when invoked through a symlinked path (164.17811ms)
✔ parseWriteAtomicArgs needs exactly a staged file and a target (1.538168ms)
✔ stagingError refuses a temp inside public/ and a no-op move (0.232686ms)
✔ handOver replaces the target and clears the staged file (0.493824ms)
✔ handOver creates a missing target directory (0.298014ms)
✔ an interrupted pass leaves the target on its old bytes, temp-free (0.844736ms)
✔ a failed hand-over creates no directory for the target it never wrote (0.25538ms)
✔ a staged file on another filesystem is refused, not copied (0.5044ms)
✔ cli: hands the file over, and refuses a temp staged in public/ (171.614674ms)
✔ cli: relative paths follow the script's root, not the caller's cwd (82.525361ms)
✔ every hand-over the og skill prints is one this script accepts (2.653185ms)
✔ cli: a missing staged file fails without touching the target (88.607762ms)
ℹ tests 205
ℹ suites 0
ℹ pass 205
ℹ fail 0
ℹ cancelled 0
ℹ skipped 0
ℹ todo 0
ℹ duration_ms 1106.949161
▶ callTool failure memo
  ✔ replays an identical failure within the memo window without refetching (3.668606ms)
  ✔ keys by token identity so a reminted token shares the memo entry (0.784377ms)
  ✔ sweeps expired entries on write so unique keys do not accumulate (1.405961ms)
  ✔ never memoizes login-required 401s (0.783636ms)
✔ callTool failure memo (7.683137ms)
▶ callTool in the workspace preview vs deployed
  ✔ returns pending (no loginRequired) when the preview has no token yet (0.639111ms)
  ✔ returns a plain error (no sign-in CTA) when a deployed app has no token (0.292535ms)
  ✔ treats a gate 401 in the preview as pending and parks the rejected token (0.730246ms)
  ✔ keeps loginRequired for a gate 401 on a deployed app (0.520084ms)
✔ callTool in the workspace preview vs deployed (2.513308ms)
▶ callTool
  ✔ resolves ok:false for non-serializable args instead of rejecting (0.352514ms)
✔ callTool (0.469859ms)
▶ isLoginRequired
  ✔ is true only for login-required failures (0.13452ms)
✔ isLoginRequired (0.191685ms)
▶ redirectToLoginIfRequired
  ✔ no-ops when login is not required (0.20861ms)
  ✔ navigates to the server-built loginUrl in the browser (0.103864ms)
  ✔ opens a new tab instead of navigating when framed (0.097585ms)
  ✔ falls back to navigation when framed and the popup is blocked (0.082703ms)
  ✔ returns false when the result has no loginUrl (0.067711ms)
  ✔ returns false on the server (no window) (0.049043ms)
✔ redirectToLoginIfRequired (0.774011ms)
▶ GoogleCalendarTools
  ✔ does not expose a list_events name (0.054551ms)
✔ GoogleCalendarTools (0.096453ms)
▶ classifyCallToolError
  ✔ returns null for successful results (0.120319ms)
  ✔ classifies a pending preview token as pending before any other kind (0.188621ms)
  ✔ classifies a deployed missing token as error, not a login CTA (0.075472ms)
  ✔ classifies gate loginRequired without a missing-token message as login (0.054631ms)
  ✔ classifies not_connected and failed_precondition (0.091266ms)
  ✔ classifies scope_denied without claiming a missing grant (0.096073ms)
  ✔ classifies access_denied (0.060911ms)
  ✔ falls back to a generic error with the raw message (0.064165ms)
✔ classifyCallToolError (0.945386ms)
▶ readinessProbeDelayMs
  ✔ backs off through the schedule and then holds the last delay (1.459671ms)
  ✔ clamps a negative attempt to the first delay (0.194379ms)
✔ readinessProbeDelayMs (2.942526ms)
▶ readinessProbeExhausted
  ✔ gives up only once the total wait budget has elapsed (0.278645ms)
✔ readinessProbeExhausted (0.511992ms)
▶ verifyGateIdentityToken
  ✔ returns the identity for a valid token (16.887516ms)
  ✔ omits optional claims as nulls (1.955949ms)
  ✔ rejects a wrong audience (1.764655ms)
  ✔ rejects a wrong issuer (1.388254ms)
  ✔ rejects an expired token (2.347617ms)
  ✔ rejects a token without exp (1.315006ms)
  ✔ rejects a token signed by a different key with the same kid (1.38497ms)
  ✔ refetches the JWKS when the kid rotates (2.517143ms)
✔ verifyGateIdentityToken (31.179575ms)
▶ gateIdentityFromHeaders
  ✔ verifies the header token end to end and fails closed without it (5.37277ms)
  ✔ activates on a deployed-shaped request without GROK_GATE_ORIGIN (1.444378ms)
  ✔ verifies a preview-audience token with no gate env vars via the loopback default (1.172624ms)
  ✔ rejects a wrong-issuer token in the loopback default mode (1.861002ms)
  ✔ verifies a preview-audience token when only GROK_GATE_ORIGIN is set (1.33801ms)
  ✔ rejects a preview-audience token when GROK_PROJECT_ID is set (3.3352ms)
  ✔ rejects an app-audience token in preview mode (6.624593ms)
✔ gateIdentityFromHeaders (21.905453ms)
▶ gateIdentityEnabled
  ✔ is enabled by default with no gate env vars (0.196762ms)
  ✔ is disabled when VITE_AUTH_ENABLED is false (0.143964ms)
✔ gateIdentityEnabled (0.497801ms)
▶ gateTokenAudience
  ✔ pins app:<id> when GROK_PROJECT_ID is set, even alongside GROK_GATE_ORIGIN (0.129863ms)
  ✔ pins preview when GROK_PROJECT_ID is unset (0.094771ms)
✔ gateTokenAudience (0.354697ms)
▶ gateIdentityUserInfo
  ✔ falls back to a synthetic email and name for sub-only claims (0.267588ms)
  ✔ keeps real claims, lowercasing the email and marking it verified (0.125727ms)
✔ gateIdentityUserInfo (0.507725ms)
▶ sessionBoundToGateIdentity
  ✔ keeps the session when it is bound to the same gate sub (0.168631ms)
  ✔ rotates when the session belongs to a different gate sub (0.082773ms)
  ✔ rotates when the session user has no gate-bound account (0.081942ms)
✔ sessionBoundToGateIdentity (0.462798ms)
▶ resolveSignInGateState
  ✔ is pending while the session check is in flight, user or not (0.582926ms)
  ✔ is signed_in once a user is present (0.151726ms)
  ✔ is signed_out only after the check resolved with no user (0.118035ms)
✔ resolveSignInGateState (3.032199ms)
✔ imports a real endpoint and inline comments (2.654638ms)
✔ rejects reserved endpoints in all peers and malformed ports (1.101928ms)
✔ validates manual keepalive (0.615285ms)
✔ bundle import skips duplicates and rejects malformed input (0.869573ms)
✔ rejects conflicting singleton settings and keeps distinct configurations sharing a server key (2.20536ms)
▶ previewPathPrefix
  ✔ reads the port id segment on path-based preview hosts (1.080306ms)
  ✔ ignores other hosts and paths without a port id (0.16094ms)
✔ previewPathPrefix (3.009355ms)
▶ prefixRewrite
  ✔ strips the prefix on input (0.339285ms)
  ✔ adds the prefix on output (0.197133ms)
✔ prefixRewrite (0.773851ms)
ℹ tests 64
ℹ suites 18
ℹ pass 64
ℹ fail 0
ℹ cancelled 0
ℹ skipped 0
ℹ todo 0
ℹ duration_ms 359.363824

Exit status: 0
```

## D4

```text
$ npm run build
npm warn Unknown env config "http-proxy". This will stop working in the next major version of npm. See `npm help npmrc` for supported config options.

> build
> node scripts/with-app-env.mjs vite build && npm run db:migrate

[nitro:vercel] ℹ Using nodejs24.x runtime.
[nitro:vercel] ℹ Using web entry format.
vite v8.3.4 building client environment for production...
transforming...
✓ 1874 modules transformed.
rendering chunks...
computing gzip size...
.vercel/output/static/assets/styles-ci_QbVcL.css    25.53 kB │ gzip:   5.88 kB
.vercel/output/static/assets/activate-CQzGkX4M.js    0.64 kB │ gzip:   0.39 kB
.vercel/output/static/assets/routes-Cv9mQAKc.js    191.96 kB │ gzip:  67.92 kB
.vercel/output/static/assets/index-cySZdyZW.js     432.12 kB │ gzip: 135.65 kB

✓ built in 634ms
vite v8.3.4 building ssr environment for production...
transforming...
✓ 65 modules transformed.
rendering chunks...
computing gzip size...
node_modules/.nitro/vite/services/ssr/assets/styles-ci_QbVcL.css                     25.53 kB │ gzip:  5.88 kB
node_modules/.nitro/vite/services/ssr/assets/start-5Z2QO8AU.js                        0.14 kB │ gzip:  0.13 kB
node_modules/.nitro/vite/services/ssr/assets/empty-plugin-adapters-D9UWiqvJ.js        0.22 kB │ gzip:  0.16 kB
node_modules/.nitro/vite/services/ssr/assets/_tanstack-start-manifest_v-CvS9193w.js   0.71 kB │ gzip:  0.35 kB
node_modules/.nitro/vite/services/ssr/assets/activate-99V7apPS.js                     0.89 kB │ gzip:  0.49 kB
node_modules/.nitro/vite/services/ssr/assets/router-Cz8t0eJJ.js                      15.02 kB │ gzip:  4.98 kB
node_modules/.nitro/vite/services/ssr/assets/routes-Bo3OOTyH.js                      51.33 kB │ gzip: 12.44 kB
node_modules/.nitro/vite/services/ssr/index.js                                       69.43 kB │ gzip: 17.70 kB

✓ built in 231ms

[nitro] ◐ Building [Nitro] (preset: vercel, compatibility: 2026-12-19)
[nitro] ✔ Generated public .vercel/output/static
vite v8.3.4 building nitro environment for production...
`output.codeSplitting.groups[0].name` is a function. Set `output.codeSplitting.groups[0].debugName` so the bundler timing report can identify this group.
transforming...
✓ 1950 modules transformed.
rendering chunks...
computing gzip size...
.vercel/output/functions/__server.func/_ssr/start-5Z2QO8AU.mjs                    0.14 kB │ gzip:   0.13 kB
.vercel/output/functions/__server.func/_ssr/empty-plugin-adapters-D9UWiqvJ.mjs    0.23 kB │ gzip:   0.16 kB
.vercel/output/functions/__server.func/_tanstack-start-manifest_v-CvS9193w.mjs    0.77 kB │ gzip:   0.38 kB
.vercel/output/functions/__server.func/_chunks/ssr-renderer.mjs                   0.96 kB │ gzip:   0.49 kB
.vercel/output/functions/__server.func/_ssr/activate-99V7apPS.mjs                 1.06 kB │ gzip:   0.55 kB
.vercel/output/functions/__server.func/_runtime.mjs                               1.58 kB │ gzip:   0.74 kB
.vercel/output/functions/__server.func/_libs/dijkstrajs.mjs                       3.70 kB │ gzip:   1.54 kB
.vercel/output/functions/__server.func/_libs/zustand.mjs                          6.74 kB │ gzip:   2.08 kB
.vercel/output/functions/__server.func/_libs/h3-v2+rou3.mjs                       9.83 kB │ gzip:   3.05 kB
.vercel/output/functions/__server.func/_libs/lucide-react.mjs                    10.09 kB │ gzip:   2.68 kB
.vercel/output/functions/__server.func/_libs/tanstack__history.mjs               12.50 kB │ gzip:   3.70 kB
.vercel/output/functions/__server.func/_ssr/router-Cz8t0eJJ.mjs                  15.23 kB │ gzip:   5.06 kB
.vercel/output/functions/__server.func/_libs/h3+rou3+srvx.mjs                    22.57 kB │ gzip:   6.12 kB
.vercel/output/functions/__server.func/_libs/@tanstack/router-core+[...].mjs     29.60 kB │ gzip:   7.98 kB
.vercel/output/functions/__server.func/index.mjs                                 32.26 kB │ gzip:  10.03 kB
.vercel/output/functions/__server.func/_ssr/routes-Bo3OOTyH.mjs                  56.04 kB │ gzip:  12.63 kB
.vercel/output/functions/__server.func/_libs/pngjs.mjs                           56.28 kB │ gzip:  11.68 kB
.vercel/output/functions/__server.func/_ssr/ssr.mjs                              67.72 kB │ gzip:  17.60 kB
.vercel/output/functions/__server.func/_libs/qrcode.mjs                          76.89 kB │ gzip:  18.67 kB
.vercel/output/functions/__server.func/_libs/zod.mjs                            167.56 kB │ gzip:  37.36 kB
.vercel/output/functions/__server.func/_libs/jsqr.mjs                           233.10 kB │ gzip:  56.32 kB
.vercel/output/functions/__server.func/_libs/@tanstack/react-router+[...].mjs   814.55 kB │ gzip: 171.69 kB

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/index.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/index.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/utils.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/utils.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/ClientOnly.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/ClientOnly.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useRouter.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useRouter.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/link.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/link.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useMatch.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useMatch.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/Match.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/Match.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/routerContext.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/routerContext.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/matchContext.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/matchContext.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/nonRouteComponentContext.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/nonRouteComponentContext.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/Matches.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/Matches.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useNavigate.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useNavigate.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/RouterProvider.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/RouterProvider.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/CatchBoundary.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/CatchBoundary.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useBlocker.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useBlocker.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useRouterState.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useRouterState.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/useLocation.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/useLocation.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/Asset.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/Asset.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/HeadContent.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/HeadContent.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

[MODULE_LEVEL_DIRECTIVE] The semantics of the module level directive "use client" in "node_modules/@tanstack/react-router/dist/esm/Transitioner.js" may not be preserved when bundling.
   ╭─[ node_modules/@tanstack/react-router/dist/esm/Transitioner.js:1:1 ]
   │
 1 │ "use client";
   │ ──────┬──────  
   │       ╰──────── module level directive may not be preserved
   │ 
   │ Help: For more information, see https://rolldown.rs/in-depth/directives#other-directives
───╯

✓ built in 396ms
ℹ Generated .vercel/output/nitro.json

[nitro] ✔ You can preview this build using npx vite preview
[nitro] ✔ You can deploy this build using npx nitro deploy --prebuilt
npm warn Unknown env config "http-proxy". This will stop working in the next major version of npm. See `npm help npmrc` for supported config options.

> db:migrate
> node scripts/migrate.mjs

[migrate] DATABASE_URL not set — skipping (the PGLite fallback migrates itself).

Exit status: 0
```

## E

```text
$ bash -c cd phonekey && scripts/check-16kb.sh app/build/outputs/apk/debug/app-debug.apk
unzip:  cannot find or open app/build/outputs/apk/debug/app-debug.apk, app/build/outputs/apk/debug/app-debug.apk.zip or app/build/outputs/apk/debug/app-debug.apk.ZIP.

Exit status: 9
```

## F
NOT VERIFIED: no signing secrets were used, no SDK/build tools; GitHub release job not run.

## G
NOT VERIFIED: no Android devices/emulators or disposable WireGuard server available.
