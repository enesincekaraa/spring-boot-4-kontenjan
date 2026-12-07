#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
[[ -f .env ]] && source ./.env
: "${KONTENJAN_PAROLA:?Önce baslat.sh ile yerel ortamı başlatın.}"
atolye=${1:-1}
adet=${2:-1}
if ! [[ "$atolye" =~ ^[0-9]+$ && "$adet" =~ ^[0-9]+$ ]]; then
  echo "Kullanım: scripts/kayit-dene.sh <atölye numarası> <koltuk sayısı>" >&2
  exit 2
fi
api=http://127.0.0.1:8080
gecici=$(mktemp -d)
trap 'rm -rf "$gecici"' EXIT
kimlik=(--user "katilimci:$KONTENJAN_PAROLA")
csrf=$(curl -fsS "${kimlik[@]}" -c "$gecici/cerez" "$api/api/oturum/csrf" |
  python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
sonuc=$(curl -sS "${kimlik[@]}" -b "$gecici/cerez" -H "X-CSRF-TOKEN: $csrf" \
  -H "Content-Type: application/json" --data "{\"adet\":$adet}" \
  -D "$gecici/baslik" -o "$gecici/govde" -w '%{http_code}' "$api/api/atolyeler/$atolye/kayitlar")
printf 'POST /api/atolyeler/%s/kayitlar -> %s\n' "$atolye" "$sonuc"
cat "$gecici/govde"
printf '\n'
if [[ "$sonuc" == 201 ]]; then
  yol=$(awk 'tolower($1)=="location:" {gsub(/\r/,"",$2); print $2}' "$gecici/baslik")
  printf 'Location: %s\n' "$yol"
  curl -fsS "${kimlik[@]}" "$api$yol"
  printf '\n'
fi
