#!/usr/bin/env bash
# dnsmap [subnet] — who's on the LAN by NAME: reverse-DNS, NetBIOS and mDNS. Rootless.
set -u
IFACE="$(ip route 2>/dev/null | awk '/^default/{print $5; exit}')"
CIDR="$(ip -o -4 addr show "$IFACE" 2>/dev/null | awk '{print $4; exit}')"
SUB="${1:-$CIDR}"
[ -z "${SUB:-}" ] && { echo "usage: dnsmap <subnet e.g. 192.168.1.0/24>"; exit 1; }
command -v nmap >/dev/null 2>&1 || { echo "nmap missing — run: kali-setup"; exit 1; }
OUT="${HOME:-/root}/dnsmap-$(date +%H%M%S).txt"
echo "[*] names on ${SUB}" | tee "$OUT"
HOSTS="$(nmap -sn "$SUB" -oG - 2>/dev/null | awk '/Up$/{print $2}')"
echo "== reverse DNS ==" | tee -a "$OUT"
for h in $HOSTS; do n="$(getent hosts "$h" 2>/dev/null | awk '{print $2}')"; printf "  %-15s %s\n" "$h" "${n:-—}"; done | tee -a "$OUT"
echo "== NetBIOS ==" | tee -a "$OUT"
if command -v nbtscan >/dev/null 2>&1; then nbtscan "$SUB" 2>/dev/null | tee -a "$OUT"; else echo "  nbtscan missing — run kali-setup" | tee -a "$OUT"; fi
echo "== mDNS (avahi, 6s) ==" | tee -a "$OUT"
if command -v avahi-browse >/dev/null 2>&1; then timeout 6 avahi-browse -atp 2>/dev/null | grep '^=' | cut -d';' -f4,7,8 | tee -a "$OUT"; else echo "  avahi-utils missing — run kali-setup" | tee -a "$OUT"; fi
echo "[done] -> $OUT"
