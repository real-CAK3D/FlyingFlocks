#!/usr/bin/env bash
# kali-setup — update Kali and install the toolset the FlockedUp recon scripts use.
# Rootless Kali under Termux proot is fine (proot fakes root, so apt works).
set -u
echo "[*] updating Kali package lists…"
apt-get update -y 2>&1 | tail -4
echo "[*] upgrading installed packages…"
apt-get -y full-upgrade 2>&1 | tail -6
echo "[*] installing recon tools…"
apt-get install -y nmap iproute2 dnsutils net-tools nbtscan whatweb ncat curl avahi-utils 2>&1 | tail -12
echo "[*] tool check:"
for t in nmap dig nbtscan whatweb ncat curl ip; do
  printf "  %-9s " "$t"
  if command -v "$t" >/dev/null 2>&1; then "$t" --version 2>&1 | head -1 | cut -c1-48; else echo "MISSING"; fi
done
echo "[done] try:  netmap  ·  dnsmap  ·  hostscan <ip>  ·  webcheck <host>"
