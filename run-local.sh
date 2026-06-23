#!/usr/bin/env bash
# =============================================================================
# CoreLite — Local Development Runner (without Docker)
# =============================================================================
# Starts all Spring Boot services and the React frontend locally.
# Prerequisites: PostgreSQL, Redis, Kafka, Elasticsearch running.
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$SCRIPT_DIR/.logs"
PIDS=()

# ── Colors ────────────────────────────────────────────────────────────────────
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
NC='\033[0m'

# ── Cleanup ───────────────────────────────────────────────────────────────────
cleanup() {
  echo -e "\n${YELLOW}Shutting down services...${NC}"
  for pid in "${PIDS[@]}"; do
    if kill -0 "$pid" 2>/dev/null; then
      kill "$pid" 2>/dev/null || true
    fi
  done
  wait 2>/dev/null
  echo -e "${GREEN}All services stopped.${NC}"
  exit 0
}
trap cleanup SIGINT SIGTERM

# ── Helpers ───────────────────────────────────────────────────────────────────
log_info()  { echo -e "${CYAN}[INFO]${NC}  $1"; }
log_ok()    { echo -e "${GREEN}[OK]${NC}    $1"; }
log_warn()  { echo -e "${YELLOW}[WARN]${NC}  $1"; }
log_err()   { echo -e "${RED}[ERROR]${NC} $1"; }

check_port() {
  local port=$1
  local name=$2
  if lsof -i :"$port" -sTCP:LISTEN -t >/dev/null 2>&1; then
    log_ok "$name is running on port $port"
    return 0
  else
    log_err "$name is NOT running on port $port"
    return 1
  fi
}

start_service() {
  local name=$1
  local dir=$2
  local port=$3

  log_info "Starting $name on port $port..."
  cd "$dir"
  mvn spring-boot:run -q > "$LOG_DIR/$name.log" 2>&1 &
  PIDS+=($!)

  # Wait for service to be ready
  local retries=30
  while [ $retries -gt 0 ]; do
    if curl -s "http://localhost:$port/actuator/health" | grep -q '"status":"UP"'; then
      log_ok "$name started on port $port"
      return 0
    fi
    sleep 2
    retries=$((retries - 1))
  done

  log_warn "$name may still be starting (check $LOG_DIR/$name.log)"
  return 0
}

# ── Header ────────────────────────────────────────────────────────────────────
echo -e "${CYAN}"
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║            CoreLite — Local Development Runner             ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo -e "${NC}"

# ── Check infrastructure ──────────────────────────────────────────────────────
log_info "Checking infrastructure services..."

INFRA_OK=true
check_port 5432 "PostgreSQL"      || INFRA_OK=false
check_port 6379 "Redis"           || INFRA_OK=false
check_port 9092 "Kafka"           || INFRA_OK=false
check_port 9200 "Elasticsearch"   || INFRA_OK=false

if [ "$INFRA_OK" = false ]; then
  echo ""
  log_err "Infrastructure services are not running."
  echo ""
  echo "  Start them with Docker:"
  echo "    docker-compose up -d postgres-account postgres-transaction postgres-fraud postgres-reporting redis kafka elasticsearch"
  echo ""
  echo "  Or start them manually if installed locally."
  echo ""
  exit 1
fi

echo ""

# ── Create log directory ──────────────────────────────────────────────────────
mkdir -p "$LOG_DIR"

# ── Start Spring Boot services ────────────────────────────────────────────────
start_service "api-gateway"         "$SCRIPT_DIR/services/api-gateway"         8080
start_service "account-service"     "$SCRIPT_DIR/services/account-service"     8081
start_service "transaction-service" "$SCRIPT_DIR/services/transaction-service" 8082
start_service "fraud-service"       "$SCRIPT_DIR/services/fraud-service"       8083
start_service "reporting-service"   "$SCRIPT_DIR/services/reporting-service"   8084
start_service "notification-service" "$SCRIPT_DIR/services/notification-service" 8085

# ── Start React frontend ──────────────────────────────────────────────────────
log_info "Starting web-frontend on port 3000..."
cd "$SCRIPT_DIR/web-frontend"
npm run dev > "$LOG_DIR/web-frontend.log" 2>&1 &
PIDS+=($!)
sleep 3
log_ok "web-frontend started on port 3000"

# ── Summary ───────────────────────────────────────────────────────────────────
echo ""
echo -e "${GREEN}╔══════════════════════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}║              All services are running!                     ║${NC}"
echo -e "${GREEN}╚══════════════════════════════════════════════════════════════╝${NC}"
echo ""
echo "  Frontend:      http://localhost:3000"
echo "  API Gateway:   http://localhost:8080"
echo "  Account:       http://localhost:8081"
echo "  Transaction:   http://localhost:8082"
echo "  Fraud:         http://localhost:8083"
echo "  Reporting:     http://localhost:8084"
echo "  Notification:  http://localhost:8085"
echo ""
echo "  Logs:          $LOG_DIR/"
echo ""
echo -e "${YELLOW}Press Ctrl+C to stop all services${NC}"
echo ""

# ── Wait ──────────────────────────────────────────────────────────────────────
wait
