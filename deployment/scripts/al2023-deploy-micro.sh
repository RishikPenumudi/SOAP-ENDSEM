#!/usr/bin/env bash
# Sequential build and staggered startup for Amazon Linux 2023 (t3.micro).
# Usage:
#   ./scripts/al2023-deploy-micro.sh --full        # All 7 containers (requires >=2-3 GB swap)
#   ./scripts/al2023-deploy-micro.sh --core-only   # Skips paymentservice to save ~220 MB RAM
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${DEPLOY_DIR}"

MODE="${1:---full}"
if [[ "${MODE}" != "--full" && "${MODE}" != "--core-only" ]]; then
  echo "Usage: $0 [--full | --core-only]"
  exit 1
fi

if [[ ! -f .env ]]; then
  echo "[ERROR] Missing ${DEPLOY_DIR}/.env. Run: cp .env.example .env and set real passwords/JWT_SECRET."
  exit 1
fi

if grep -q "CHANGE_ME_" .env; then
  echo "[ERROR] .env still contains CHANGE_ME_ placeholders. Update POSTGRES_PASSWORD, JWT_SECRET, and JWT_DEMO_PASSWORD."
  exit 1
fi

if ! swapon --show | grep -q '/'; then
  echo "[WARN] No active swap detected. On t3.micro (1 GB RAM), run ./scripts/al2023-prepare-swap.sh first."
fi

COMPOSE_CMD=(docker compose -f docker-compose.yml -f docker-compose.micro.yml)
export DOCKER_BUILDKIT=1
export COMPOSE_PARALLEL_LIMIT=1

if [[ "${MODE}" == "--core-only" ]]; then
  BUILD_SERVICES=(eurekaserver slotservice bookingservice gatewayservice frontend)
else
  BUILD_SERVICES=(eurekaserver slotservice bookingservice paymentservice gatewayservice frontend)
fi

echo "[STEP 1/3] Building images strictly one-by-one to protect 1 GB RAM..."
for svc in "${BUILD_SERVICES[@]}"; do
  echo "  -> Building ${svc}..."
  "${COMPOSE_CMD[@]}" build "${svc}"
done

echo "[STEP 2/3] Starting containers in staggered dependency order (${MODE})..."
if [[ "${MODE}" == "--core-only" ]]; then
  "${COMPOSE_CMD[@]}" up -d --wait postgres eurekaserver
  "${COMPOSE_CMD[@]}" up -d --wait slotservice
  "${COMPOSE_CMD[@]}" up -d --wait bookingservice
  "${COMPOSE_CMD[@]}" up -d --no-deps --wait gatewayservice
  "${COMPOSE_CMD[@]}" up -d --no-deps --wait frontend
else
  "${COMPOSE_CMD[@]}" up -d --wait postgres eurekaserver
  "${COMPOSE_CMD[@]}" up -d --wait slotservice
  "${COMPOSE_CMD[@]}" up -d --wait bookingservice
  "${COMPOSE_CMD[@]}" up -d --wait paymentservice
  "${COMPOSE_CMD[@]}" up -d --wait gatewayservice
  "${COMPOSE_CMD[@]}" up -d --wait frontend
fi

echo "[STEP 3/3] Stack status and memory snapshot:"
"${COMPOSE_CMD[@]}" ps
free -h
