#!/usr/bin/env bash
# Tests for scripts/version-from-tag.sh. Run: bash scripts/test-version-from-tag.sh
set -u
here="$(cd "$(dirname "$0")" && pwd)"; fails=0
check() { # tag expected_output
  local got; got="$(bash "$here/version-from-tag.sh" "$1" 2>&1)"
  if [ "$got" == "$2" ]; then echo "ok   $1"; else echo "FAIL $1: expected [$2] got [$got]"; fails=$((fails+1)); fi
}
check_rejects() { # tag
  if bash "$here/version-from-tag.sh" "$1" >/dev/null 2>&1; then echo "FAIL $1: should be rejected"; fails=$((fails+1)); else echo "ok   rejects $1"; fi
}
check v0.1.0        $'ARDA_VERSION_NAME=0.1.0\nARDA_VERSION_CODE=10099'
check v0.2.0        $'ARDA_VERSION_NAME=0.2.0\nARDA_VERSION_CODE=20099'
check v1.12.3       $'ARDA_VERSION_NAME=1.12.3\nARDA_VERSION_CODE=1120399'
check v0.2.0-beta.3 $'ARDA_VERSION_NAME=0.2.0-beta.3\nARDA_VERSION_CODE=20003'
check v0.2.0-rc     $'ARDA_VERSION_NAME=0.2.0-rc\nARDA_VERSION_CODE=20000'
check_rejects main
check_rejects v1.2
check_rejects v0.1.0-beta.99
check_rejects v0.100.0
# a beta always sorts below its release, and releases sort in order
a=$(bash "$here/version-from-tag.sh" v0.2.0-beta.3 | sed -n 's/ARDA_VERSION_CODE=//p')
b=$(bash "$here/version-from-tag.sh" v0.2.0 | sed -n 's/ARDA_VERSION_CODE=//p')
c=$(bash "$here/version-from-tag.sh" v0.1.9 | sed -n 's/ARDA_VERSION_CODE=//p')
if [ "$c" -lt "$a" ] && [ "$a" -lt "$b" ]; then echo "ok   ordering"; else echo "FAIL ordering $c $a $b"; fails=$((fails+1)); fi
[ "$fails" -eq 0 ] && echo "all passed" || { echo "$fails failed"; exit 1; }
