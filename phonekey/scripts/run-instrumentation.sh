#!/usr/bin/env bash
# Run the exact app/test APKs built by CI (same debug signing certificate).
# No Gradle dependency resolution on the individual emulator runners.
set -euo pipefail
app_dir="${1:?app artifact directory}"
test_dir="${2:?test artifact directory}"
mapfile -t apps < <(find "$app_dir" -type f -name '*.apk')
mapfile -t tests < <(find "$test_dir" -type f -name '*.apk')
[[ ${#apps[@]} -eq 1 && ${#tests[@]} -eq 1 ]]
adb wait-for-device
adb install -r -t "${apps[0]}"
adb install -r -t "${tests[0]}"
output="$(mktemp)"
trap 'rm -f "$output"' EXIT
adb shell am instrument -w com.phonekey.vpn.test/androidx.test.runner.AndroidJUnitRunner | tee "$output"
# adb's return code alone does not prove tests executed or passed.
# Require all five expected instrumented tests and no failure output.
tr -d '\r' < "$output" > "$output.clean"
trap 'rm -f "$output" "$output.clean"' EXIT
grep -Eq '^OK \(([5-9]|[1-9][0-9]+) tests?\)' "$output.clean"
! grep -E 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED' "$output.clean"
