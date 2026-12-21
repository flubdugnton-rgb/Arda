#!/usr/bin/env bash
# Usage: scripts/version-from-tag.sh <tag>   e.g. v0.2.0 or v0.2.0-beta.3
# Prints ARDA_VERSION_NAME / ARDA_VERSION_CODE lines (for $GITHUB_ENV). The code is
# major*1000000 + minor*10000 + patch*100 + (99 for a release, N for -beta.N, 0 for other pre-releases),
# so a beta always installs below its release and every release above the one before.
set -euo pipefail
tag="${1:?tag required}"
re='^v([0-9]+)\.([0-9]+)\.([0-9]+)(-([0-9A-Za-z.]+))?$'
[[ "$tag" =~ $re ]] || { echo "not a version tag: $tag" >&2; exit 1; }
major="${BASH_REMATCH[1]}"; minor="${BASH_REMATCH[2]}"; patch="${BASH_REMATCH[3]}"; pre="${BASH_REMATCH[5]}"
if [ "$minor" -gt 99 ] || [ "$patch" -gt 99 ] || [ "$major" -gt 2000 ]; then echo "version part too large: $tag" >&2; exit 1; fi
if [ -z "$pre" ]; then suffix=99
elif [[ "$pre" =~ ^beta\.([0-9]+)$ ]]; then
  suffix="${BASH_REMATCH[1]}"; [ "$suffix" -ge 1 ] && [ "$suffix" -le 98 ] || { echo "beta number must be 1-98: $tag" >&2; exit 1; }
else suffix=0
fi
echo "ARDA_VERSION_NAME=${tag#v}"
echo "ARDA_VERSION_CODE=$(( major * 1000000 + minor * 10000 + patch * 100 + 10#$suffix ))"
