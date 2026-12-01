#!/usr/bin/env bash
# netmap.sh — FlockedUp network recon for YOUR OWN network.
# Order of operations: identify -> discover hosts -> link-layer (MAC/vendor) -> ports/services -> report.
# Usage:  bash netmap.sh [fast|full] [SUBNET]
#   fast (default) = top ~100 ports per host ; full = all 65535 ports (slow)
#   SUBNET optional, e.g. 192.168.1.0/24 (auto-detected otherwise)
# Rootless Kali (Termux proot) works: OS fingerprinting / SYN need root and are skipped if absent.
set -u

AC=$'\033[38;5;46m'; DIM=$'\033[2m'; WARN=$'\033[38;5;214m'; RST=$'\033[0m'
say(){ printf "%s%s%s\n" "$AC" "$*" "$RST"; }
sub(){ printf "%s  %s%s\n" "$DIM" "$*" "$RST"; }

MODE="${1:-fast}"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="${HOME:-/root}/netmap-${STAMP}.txt"

command -v nmap >/dev/null 2>&1 || {
  printf "%snmap not found. In Kali:  apt update && apt install -y nmap iproute2 dnsutils%s\n" "$WARN" "$RST"; exit 1; }
ROOT=0; [ "$(id -u 2>/dev/null)" = "0" ] && ROOT=1

# 1) interface + subnet + gateway
IFACE="$(ip route 2>/dev/null | awk '/^default/{print $5; exit}')"
IP_CIDR="$(ip -o -4 addr show "${IFACE}" 2>/dev/null | awk '{print $4; exit}')"
GW="$(ip route 2>/dev/null | awk '/^default/{print $3; exit}')"
[ -z "${IP_CIDR:-}" ] && IP_CIDR="$(ip -o -4 addr show 2>/dev/null | awk '$2!="lo"{print $4; exit}')"
SUBNET="${2:-$IP_CIDR}"
[ -z "${SUBNET:-}" ] && { printf "%scould not detect a subnet; pass one: bash netmap.sh fast 192.168.1.0/24%s\n" "$WARN" "$RST"; exit 1; }

hdr() { printf "FlockedUp netmap  %s\niface=%s  ip=%s  gateway=%s  subnet=%s  root=%s  mode=%s\n%s\n" \
  "$STAMP" "${IFACE:-?}" "${IP_CIDR:-?}" "${GW:-?}" "$SUBNET" "$ROOT" "$MODE" \
  "========================================================"; }
hdr | tee "$OUT"
say "mapping ${SUBNET} (gw ${GW:-?}) — ${MODE}"
[ "$ROOT" = "0" ] && sub "rootless: OS detection + raw SYN/ARP off; using TCP connect scans"

# 2) host discovery
say "[1/3] discovering live hosts…"
HOSTS="$(nmap -sn "$SUBNET" -oG - 2>/dev/null | awk '/Up$/{print $2}')"
N="$(printf '%s\n' "$HOSTS" | grep -c '[0-9]')"
sub "${N} host(s) up"
{ echo; echo "== live hosts =="; printf '%s\n' "$HOSTS"; } >> "$OUT"

# 3) link layer: IP / MAC / vendor from the neighbour table (populated by the sweep)
say "[2/3] link-layer (MAC + vendor)…"
PREF="/usr/share/nmap/nmap-mac-prefixes"
{
  echo; echo "== devices (ip / mac / vendor) =="
  ip neigh 2>/dev/null | awk '$1 ~ /\./ && $5 ~ /:/ {print $1, $5}' | sort -V | while read -r ip mac; do
    key="$(printf '%s' "$mac" | tr 'a-f' 'A-F' | tr -d ':' | cut -c1-6)"
    vend="?"; [ -f "$PREF" ] && vend="$(grep -i "^${key}" "$PREF" 2>/dev/null | head -1 | cut -f2-)"
    printf "  %-15s  %-17s  %s\n" "$ip" "$mac" "${vend:-?}"
  done
} | tee -a "$OUT"

# 4) ports + services per host
if [ "$MODE" = "full" ]; then FLAGS="-p- -sV --version-light"; else FLAGS="--top-ports 100 -sV --version-light"; fi
say "[3/3] port + service scan (${MODE})…"
for h in $HOSTS; do
  name="$(getent hosts "$h" 2>/dev/null | awk '{print $2}')"
  { echo; echo "== $h ${name:+($name)} =="; } | tee -a "$OUT"
  nmap -sT -Pn $FLAGS "$h" 2>/dev/null | sed -n '/^PORT/,/^$/p;/service info/Ip;/Running\|OS details/p' | tee -a "$OUT"
done

echo | tee -a "$OUT"
say "done  ->  ${OUT}"
sub "in the FlockedUp terminal you can 'save <name>' after this to file it under a network profile"
