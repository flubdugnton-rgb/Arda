#!/usr/bin/env bash
# Writes player/local.properties from environment variables (CI secrets). Every key is optional:
# an unset variable is written empty, so the build never fails for a missing secret.
set -euo pipefail
out="$(dirname "$0")/../player/local.properties"
# No backend secrets: take the public client settings Nuvio publishes for its own server
# (https://github.com/NuvioMedia/self-host/blob/main/docs/client-configuration.md#discovery).
if [ -z "${NUVIO_SUPABASE_URL:-}" ] || [ -z "${NUVIO_SUPABASE_ANON_KEY:-}" ]; then
  discovery="${NUVIO_DISCOVERY_URL:-https://api.nuvio.tv/.well-known/nuvio}"
  if doc="$(curl -fsS -m 20 "$discovery")"; then
    NUVIO_SUPABASE_URL="$(jq -r '.backend_url // empty' <<<"$doc")"
    NUVIO_SUPABASE_ANON_KEY="$(jq -r '.publishable_key // empty' <<<"$doc")"
    echo "backend from $discovery: ${NUVIO_SUPABASE_URL:-none}"
  else
    echo "::warning::could not read $discovery: Nuvio login stays off in this build"
  fi
fi
if [ -n "${NUVIO_SUPABASE_URL:-}" ] && [ -z "${AVATAR_PUBLIC_BASE_URL:-}" ]; then
  AVATAR_PUBLIC_BASE_URL="${NUVIO_SUPABASE_URL%/}/storage/v1/object/public/avatars"
fi
{
  for k in NUVIO_SUPABASE_URL NUVIO_SUPABASE_ANON_KEY NUVIO_SUPABASE_FALLBACK_URL TMDB_API_KEY \
           TRAKT_CLIENT_ID TRAKT_CLIENT_SECRET SIMKL_CLIENT_ID MDBLIST_CLIENT_ID PREMIUMIZE_CLIENT_ID \
           AVATAR_PUBLIC_BASE_URL TRAILER_API_URL; do
    printf '%s=%s\n' "$k" "${!k:-}"
  done
  echo "TRAKT_REDIRECT_URI=urn:ietf:wg:oauth:2.0:oob"
  echo "SIMKL_APP_NAME=arda"
  echo "USE_LOCAL_FFMPEG_DECODER=false"
  echo "DOVI_NATIVE_ENABLED=true"
  echo "DOVI_EXTRACTOR_HOOK_READY=true"
  echo "DOVI_ENABLE_REAL_LINK=true"
  echo "DOVI_LIBDOVI_PREBUILT_ROOT=DV7/libdovi"
} > "$out"
echo "wrote $(grep -c . "$out") keys to player/local.properties"
