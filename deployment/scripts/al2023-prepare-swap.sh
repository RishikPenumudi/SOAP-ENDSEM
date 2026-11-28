#!/usr/bin/env bash
# Idempotently configure a swapfile on Amazon Linux 2023 (t3.micro 1 GB RAM).
# Does not touch Docker volumes or database files.
set -euo pipefail

SWAP_SIZE_GB="${1:-3}"
SWAP_FILE="/swapfile"

if swapon --show | grep -q "${SWAP_FILE}"; then
  echo "[OK] Swapfile ${SWAP_FILE} is already active:"
  swapon --show
  exit 0
fi

echo "[INFO] Creating ${SWAP_SIZE_GB}G swapfile at ${SWAP_FILE}..."
sudo dd if=/dev/zero of="${SWAP_FILE}" bs=128M count="$((SWAP_SIZE_GB * 8))" status=progress
sudo chmod 600 "${SWAP_FILE}"
sudo mkswap "${SWAP_FILE}"
sudo swapon "${SWAP_FILE}"

if ! grep -q "^${SWAP_FILE} " /etc/fstab; then
  echo "${SWAP_FILE} none swap sw 0 0" | sudo tee -a /etc/fstab >/dev/null
fi

sudo sysctl -w vm.swappiness=20
if ! grep -q "^vm.swappiness=" /etc/sysctl.conf; then
  echo "vm.swappiness=20" | sudo tee -a /etc/sysctl.conf >/dev/null
fi

echo "[OK] Swap configured:"
free -h
