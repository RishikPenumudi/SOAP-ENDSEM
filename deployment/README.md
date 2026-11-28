# Smart Parking Management System — Deployment Guide

This directory contains all containerization, reverse-proxy, environment, backup, and budget AWS EC2 Terraform artifacts without modifying the protected backend (`../SMART-PARKING-SYSTEM--main`) or frontend (`../SMART-PARKING-FRONTEND`) source trees.

---

## 1. Architecture Summary (Docker Compose + EC2)

- **Public Entry Point (`frontend`, port `80`):** Nginx serves the React + Vite production bundle on `/` and reverse-proxies `/api/` to `http://gatewayservice:8080`.
- **Private Docker Network (`parking-net`):**
  - `postgres` (`postgres:18-alpine`, persistent named volume `postgres_data:/var/lib/postgresql`, `mem_limit: 384m`)
  - `eurekaserver` (`8761`, internal only, `mem_limit: 512m`)
  - `slotservice` (`8081`, internal only, `mem_limit: 550m`)
  - `bookingservice` (`8082`, internal only, `mem_limit: 550m`)
  - `paymentservice` (`8083`, internal only, `mem_limit: 550m`)
  - `gatewayservice` (`8080`, internal only — JWT authentication boundary, `mem_limit: 512m`)
- **Eureka Container Override:** `docker-compose.yml` uses `SPRING_APPLICATION_JSON` so Spring Boot preserves exact camelCase keys (`eureka.client.service-url.defaultZone=http://eurekaserver:8761/eureka/`) and Docker service hostnames (`slotservice`, `bookingservice`, `paymentservice`, `gatewayservice`).
- **Security Isolation:** Backend ports (`8080`–`8083`, `8761`, `5432`) are NOT published to the host or public internet. Only Nginx port `80` is exposed.

---

## 2. Folder Contents

```text
deployment/
├── .env.example                 # Environment variable template (no real secrets)
├── .gitignore                   # Ignores .env, *.tfstate*, terraform.tfvars, backups/
├── docker-compose.yml           # Full 7-container stack (Postgres + 5 services + Nginx)
├── docker/
│   ├── Dockerfile.backend       # Multi-stage Java 25 Maven build (BuildKit .m2 cache) + JRE 25
│   └── Dockerfile.frontend      # Multi-stage Node 22 Vite build + Nginx 1.27 runtime
├── nginx/
│   └── default.conf             # SPA routing + /api/ reverse proxy to gatewayservice:8080
├── terraform/
│   ├── versions.tf              # Terraform & AWS provider versions
│   ├── variables.tf             # Region, t3.medium default, 30 GB EBS, optional SSH CIDR
│   ├── main.tf                  # EC2 Ubuntu 24.04 + encrypted gp3 EBS + SG (port 80) + SSM IAM role
│   ├── outputs.tf               # Public IP, URL, and SSM session command
│   ├── user_data.sh.tftpl       # Installs Docker Engine, Compose v2, and 2 GB swap
│   └── terraform.tfvars.example # Example Terraform variables (t3.medium)
└── backups/                     # Non-destructive snapshot of local working-tree changes
```

*(A `.dockerignore` file is also placed in `../SMART-PARKING-FRONTEND/.dockerignore` to exclude `node_modules`, `dist`, and `.git` from the frontend Docker build context.)*

---

## 3. Running Locally with Docker Compose

1. Create `.env` from `.env.example` and replace placeholder passwords/JWT secret:
   ```bash
   cp .env.example .env
   ```
2. Build and start all 7 containers (uses BuildKit `.m2` cache; limiting parallel builds saves RAM):
   ```bash
   DOCKER_BUILDKIT=1 COMPOSE_PARALLEL_LIMIT=2 docker compose up -d --build
   ```
3. Check service health:
   ```bash
   docker compose ps
   ```
4. Open `http://localhost` in your browser (or test `POST http://localhost/api/auth/login`).
5. Stop containers while **preserving PostgreSQL data**:
   ```bash
   docker compose stop
   ```
   *(Do **not** run `docker compose down -v` or `docker volume rm` unless you intentionally want to wipe the persistent `postgres_data` database volume.)*

---

## 4. AWS Free Tier & Cost Check (Before Provisioning)

Do **not** assume resources are free. Before running `terraform apply`, authenticate with AWS CLI (`aws configure` or `aws sso login` — never paste keys into files) and verify account eligibility and billing:

```bash
# Verify active AWS identity
aws sts get-caller-identity

# Check Free Tier usage (AWS Free Tier API, us-east-1 endpoint)
aws freetier get-free-tier-usage --region us-east-1

# Check month-to-date spend
aws ce get-cost-and-usage \
  --time-period Start=$(date +%Y-%m-01),End=$(date +%Y-%m-%d) \
  --granularity MONTHLY \
  --metrics UnblendedCost \
  --region us-east-1
```

### Budget Estimate (`ap-south-1` / `us-east-1`, EC2 + Docker Compose, Approximate Estimates at ~₹85/USD)
- **`t3.medium` (2 vCPU, 4 GB RAM + 2 GB swap) + 30 GB `gp3` EBS (Recommended):**
  - 24/7 continuous: **~\$33–\$37/month** (**~₹2,800–₹3,150/month**)
  - Stopped between college demos (~30 active hrs/month + 30 GB EBS): **~\$4–\$5/month** (**~₹340–₹425/month**)
- **Why `t3.medium` instead of `t3.small` / `t2.micro`:** With `JAVA_OPTS=-Xms128m -Xmx256m -XX:MaxMetaspaceSize=160m`, total steady-state footprint across all 7 containers + OS is ~2.7–2.9 GB (bounded by ~3.1 GB total `mem_limit` caps), which fits cleanly in 4 GB physical RAM without swap thrashing.

---

## 5. AWS Provisioning Steps (Run Only After Explicit Approval)

1. Install AWS CLI v2 and Terraform (`>= 1.6`).
2. Authenticate using `aws configure` or `aws sso login`.
3. Preview the plan first:
   ```bash
   cd deployment/terraform
   cp terraform.tfvars.example terraform.tfvars
   terraform init
   terraform plan
   ```
4. Apply only when ready:
   ```bash
   terraform apply
   ```
5. Connect via SSM (`terraform output -raw ssm_session_command`), clone or copy the repo into `/opt/smart-parking`, create `/opt/smart-parking/deployment/.env`, and run:
   ```bash
   cd /opt/smart-parking/deployment
   DOCKER_BUILDKIT=1 COMPOSE_PARALLEL_LIMIT=2 docker compose up -d --build
   ```
6. Stop or tear down AWS resources after your college demo to avoid idle charges:
   ```bash
   terraform destroy
   ```
