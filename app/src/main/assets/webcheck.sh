#!/usr/bin/env bash
# webcheck <ip|host|url> — fingerprint a host's web service: HTTP headers + whatweb. Your own hosts.
set -u
H="${1:-}"
[ -z "$H" ] && { echo "usage: webcheck <ip|host|url>"; exit 1; }
case "$H" in http://*|https://*) U="$H";; *) U="http://$H";; esac
OUT="${HOME:-/root}/webcheck-$(date +%H%M%S).txt"
echo "[*] ${U}" | tee "$OUT"
echo "== headers ==" | tee -a "$OUT"
if command -v curl >/dev/null 2>&1; then curl -sS -I --max-time 8 "$U" 2>&1 | tee -a "$OUT"; else echo "  curl missing — run kali-setup" | tee -a "$OUT"; fi
echo "== whatweb ==" | tee -a "$OUT"
if command -v whatweb >/dev/null 2>&1; then whatweb --color=never --max-redirects 2 "$U" 2>&1 | tee -a "$OUT"; else echo "  whatweb missing — run kali-setup" | tee -a "$OUT"; fi
echo "[done] -> $OUT"
