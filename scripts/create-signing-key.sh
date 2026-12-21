#!/usr/bin/env bash
# Run ONCE, on your own computer, before the first release. It creates Arda's release signing key and stores it
# as GitHub secrets of flubdugnton-rgb/Arda (needs `gh auth login`). Every Arda release must be signed with this
# same key, or TVs can't update the installed apps: keep the backup it writes somewhere safe.
set -euo pipefail
repo="${ARDA_REPO:-flubdugnton-rgb/Arda}"
dir="${ARDA_KEY_DIR:-$HOME/Arda-signing}"
alias=arda
if gh secret list -R "$repo" 2>/dev/null | grep -q '^ARDA_KEYSTORE_B64'; then
  echo "$repo already has a signing key (ARDA_KEYSTORE_B64). Not replacing it."; exit 1
fi
mkdir -p "$dir"; chmod 700 "$dir"
p12="$dir/arda-release.p12"
[ -e "$p12" ] && { echo "$p12 already exists. Not overwriting."; exit 1; }
pass="$(openssl rand -hex 24)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
openssl req -x509 -newkey rsa:4096 -sha256 -days 10000 -nodes -subj "/CN=Arda/O=Arda" \
  -keyout "$tmp/key.pem" -out "$tmp/cert.pem" 2>/dev/null
openssl pkcs12 -export -name "$alias" -inkey "$tmp/key.pem" -in "$tmp/cert.pem" \
  -keypbe AES-256-CBC -certpbe AES-256-CBC -macalg sha256 -out "$p12" -passout "pass:$pass"
printf 'alias=%s\npassword=%s\n' "$alias" "$pass" > "$dir/arda-release-password.txt"
chmod 600 "$p12" "$dir/arda-release-password.txt"
base64 < "$p12" | tr -d '\n' | gh secret set ARDA_KEYSTORE_B64 -R "$repo"
printf '%s' "$pass" | gh secret set ARDA_KEYSTORE_PASSWORD -R "$repo"
printf '%s' "$pass" | gh secret set ARDA_KEY_PASSWORD -R "$repo"
printf '%s' "$alias" | gh secret set ARDA_KEY_ALIAS -R "$repo"
echo
echo "Done. The signing key is saved as GitHub secrets of $repo."
echo "Backup: $dir (arda-release.p12 + arda-release-password.txt). Copy that folder to a safe place:"
echo "losing it means TVs can't update Arda without uninstalling it first."
