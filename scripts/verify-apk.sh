#!/usr/bin/env bash
# Usage: scripts/verify-apk.sh <apk> <expectedPackage> <expectedLabel> [requiredZipEntry...]
# Fails (non-zero) unless the APK has that package id and label and contains every listed entry.
set -euo pipefail
apk="$1"; pkg="$2"; label="$3"; shift 3
[ -f "$apk" ] || { echo "FAIL: no APK at $apk"; exit 1; }
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
AAPT2="$(ls -d "$SDK"/build-tools/*/aapt2 | sort -V | tail -1)"
badging="$("$AAPT2" dump badging "$apk")"
grep -q "^package: name='$pkg'" <<<"$badging" || { echo "FAIL: package is not $pkg"; grep '^package:' <<<"$badging"; exit 1; }
grep -q "^application-label:'$label'" <<<"$badging" || { echo "FAIL: label is not '$label'"; grep '^application-label:' <<<"$badging"; exit 1; }
entries="$(unzip -l "$apk")"
for e in "$@"; do
  grep -q " $e\$" <<<"$entries" || { echo "FAIL: $apk is missing $e"; exit 1; }
done
echo "OK: $apk is $pkg ('$label')${*:+, contains $*}"
