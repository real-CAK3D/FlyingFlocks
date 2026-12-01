#!/usr/bin/env bash
# hostscan <ip|host> — deep scan of ONE host on YOUR network: services, versions, default NSE
# scripts and hostname. Rootless (TCP connect + -sC safe scripts).
set -u
H="${1:-}"
[ -z "$H" ] && { echo "usage: hostscan <ip|host>"; exit 1; }
command -v nmap >/dev/null 2>&1 || { echo "nmap missing — run: kali-setup"; exit 1; }
SAFE="$(printf '%s' "$H" | tr -c '0-9A-Za-z._-' '_')"
OUT="${HOME:-/root}/hostscan-${SAFE}-$(date +%H%M%S).txt"
echo "[*] deep scan $H …" | tee "$OUT"
getent hosts "$H" 2>/dev/null | tee -a "$OUT"
nmap -sT -Pn -sV -sC --top-ports 1000 "$H" 2>/dev/null | sed -n '/Nmap scan report/,$p' | tee -a "$OUT"
echo "[done] -> $OUT"
