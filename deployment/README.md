# Smart Parking Management System — Deployment Guide

This directory contains all containerization, reverse-proxy, environment, and deployment configurations for the **Smart Parking Management System** (`https://github.com/RishikPenumudi/SOAP-ENDSEM`), without modifying backend (`../SMART-PARKING-SYSTEM--main`) or frontend (`../SMART-PARKING-FRONTEND`) application logic.

---

## 1. Honest `t3.micro` (1 GB RAM) Reality Check

Before deploying onto **Amazon Linux 2023 (`t3.micro`, 1 GB physical RAM)** (`Smart-Parking-Server`):

- **OS + Docker Baseline:** Amazon Linux 2023 + `dockerd` + `containerd` + SSM agent consume **~180–230 MB** RAM, leaving **~720–770 MB** of usable physical RAM for containers.
- **Full 7-Container Footprint (`postgres` + 5 Spring Boot 4 / Java 25 services + `nginx`):** Even with ultra-lean JVM flags (`-Xms48m -Xmx128m -XX:MaxMetaspaceSize=96m -XX:+UseSerialGC -XX:TieredStopAtLevel=1`), 5 JVMs + PostgreSQL 18 + Nginx require **~1,150–1,420 MB RSS**.
- **Conclusion:** All 5 Spring Boot services + PostgreSQL **do not fit inside 1 GB physical RAM alone**.
  - **Full-Stack Mode (`--full`):** Can run on `t3.micro` **only with a 3 GB swapfile + sequential builds + staggered startup**, accepting slower cold starts and ~400–650 MB paged to EBS swap.
  - **Recommended Lightweight Demo Mode (`--core-only`):** Runs `postgres` + `eurekaserver` + `slotservice` + `bookingservice` + `gatewayservice` + `frontend` (skipping `paymentservice`, saving ~220 MB RAM). Gateway remains healthy and routes `/api/auth/**`, `/api/slots/**`, and `/api/bookings/**` cleanly (`paymentservice` routes return `503` while omitted).
  - **Recommended Production / Smooth Full-Stack Host:** `t3.medium` (4 GB RAM) with `docker-compose.yml` alone.

---

## 2. Folder Contents

```text
deployment/
├── .env.example                     # Environment template (no real secrets)
├── .gitignore                       # Ignores .env, *.tfstate*, terraform.tfvars, backups/
├── docker-compose.yml               # Base 7-container stack (sized for 4 GB t3.medium)
├── docker-compose.micro.yml         # Lightweight AL2023 t3.micro override (1 GB RAM + swap)
├── docker/
│   ├── Dockerfile.backend           # Multi-stage Java 25 Maven build (MAVEN_OPTS capped) + JRE 25
│   └── Dockerfile.frontend          # Multi-stage Node 22 Vite build (NODE_OPTIONS capped) + Nginx
├── nginx/
│   └── default.conf                 # SPA routing + /api/ reverse proxy to gatewayservice:8080
├── scripts/
│   ├── al2023-prepare-swap.sh       # Idempotent 3 GB swapfile setup for AL2023
│   └── al2023-deploy-micro.sh       # Sequential 1-by-1 build + staggered startup (--full / --core-only)
└── terraform/                       # Reference IaC templates (do not run if Smart-Parking-Server exists)
```

---

## 3. Exact Deployment Instructions on `Smart-Parking-Server` (Amazon Linux 2023, `t3.micro`)

### Prerequisites on EC2 Security Group
- **Inbound:** Allow `80/tcp` (HTTP) from `0.0.0.0/0` (or your IP for private demos), and `22/tcp` only from your IP if using SSH (or connect via AWS SSM Session Manager).
- **Keep Private:** Do **not** open `5432`, `8761`, `8080`, `8081`, `8082`, or `8083` in the EC2 Security Group. Only Nginx (`80`) is exposed.

### Step 1: Clone the Repository on `Smart-Parking-Server`
```bash
sudo mkdir -p /opt/smart-parking
sudo chown -R ec2-user:ec2-user /opt/smart-parking
git clone https://github.com/RishikPenumudi/SOAP-ENDSEM.git /opt/smart-parking
cd /opt/smart-parking/deployment
chmod +x scripts/al2023-prepare-swap.sh scripts/al2023-deploy-micro.sh
```

### Step 2: Enable 3 GB Swap (Required Before Building on 1 GB RAM)
```bash
./scripts/al2023-prepare-swap.sh 3
```

### Step 3: Configure `.env` (Never Commit Secrets)
```bash
cp .env.example .env
nano .env
```
Set strong values for `POSTGRES_PASSWORD`, `JWT_SECRET` (>= 32 characters), and `JWT_DEMO_PASSWORD`. Keep `APP_HTTP_PORT=80`.

### Step 4: Build Sequentially & Start in Staggered Order
- **Option A — Recommended Lightweight Demo (`--core-only`, skips `paymentservice`):**
  ```bash
  ./scripts/al2023-deploy-micro.sh --core-only
  ```
- **Option B — Full 7-Container Stack (`--full`, relies on swap):**
  ```bash
  ./scripts/al2023-deploy-micro.sh --full
  ```

*(The script sets `DOCKER_BUILDKIT=1` and `COMPOSE_PARALLEL_LIMIT=1`, builds one image at a time with `MAVEN_OPTS="-Xms64m -Xmx320m"` / `NODE_OPTIONS="--max-old-space-size=384"`, and waits for each service healthcheck before starting the next.)*

### Step 5: Verify Deployment
```bash
docker compose -f docker-compose.yml -f docker-compose.micro.yml ps
curl -fsS http://localhost/healthz
curl -i -X POST http://localhost/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"<YOUR_JWT_DEMO_PASSWORD>"}'
```
Open `http://<EC2_PUBLIC_IP>/` in your browser.

---

## 4. Persistent PostgreSQL & Day-2 Operations

- PostgreSQL stores data in the named Docker volume `postgres_data:/var/lib/postgresql`.
- **Stop containers without losing data:**
  ```bash
  docker compose -f docker-compose.yml -f docker-compose.micro.yml stop
  ```
- **Restart containers:**
  ```bash
  docker compose -f docker-compose.yml -f docker-compose.micro.yml start
  ```
- **Never run `docker compose down -v` or `docker volume rm`**, as that deletes `postgres_data`.

---

## 5. Running on a 4 GB Host (`t3.medium` or Local Docker Desktop)

On a machine with >= 4 GB RAM, run the base Compose file directly without the micro override:
```bash
DOCKER_BUILDKIT=1 COMPOSE_PARALLEL_LIMIT=2 docker compose up -d --build
```
