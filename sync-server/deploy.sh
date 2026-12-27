#!/usr/bin/env bash
# Deploy coffee sync-server (Postgres + API) via ssh.
#
# Usage:
#   ./deploy.sh
#   REMOTE=mysite REMOTE_DIR=~/coffee-sync HOST_API_PORT=8080 ./deploy.sh

set -euo pipefail

REMOTE="${REMOTE:-bots-server}"
REMOTE_DIR="${REMOTE_DIR:-/home/azureuser/coffee-sync}"
HOST_API_PORT="${HOST_API_PORT:-8082}"
SYNC_HOST="${SYNC_HOST:-4-246-65-142.sslip.io}"
REPO_ROOT="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$REPO_ROOT/.." && pwd)"

echo "==> Building sync-server fat jar"
cd "$PROJECT_ROOT"
./gradlew :sync-server:shadowJar --quiet

echo "==> Syncing to $REMOTE:$REMOTE_DIR"
ssh "$REMOTE" "mkdir -p '$REMOTE_DIR'"
rsync -az \
	--exclude '.env' \
	-e ssh \
	"$REPO_ROOT/" "$REMOTE:$REMOTE_DIR/"
rsync -az \
	-e ssh \
	"$PROJECT_ROOT/sync-server/build/libs/sync-server-all.jar" \
	"$REMOTE:$REMOTE_DIR/build/libs/"

echo "==> Remote setup (Docker + compose + Caddy)"
ssh "$REMOTE" \
	REMOTE_DIR="$REMOTE_DIR" \
	HOST_API_PORT="$HOST_API_PORT" \
	SYNC_HOST="$SYNC_HOST" \
	bash -se <<'REMOTE_SCRIPT'
set -euo pipefail
cd "$REMOTE_DIR"
export HOST_API_PORT

if ! command -v docker >/dev/null 2>&1 && ! sudo docker info >/dev/null 2>&1; then
	echo "Installing Docker..."
	if command -v apt-get >/dev/null 2>&1; then
		sudo apt-get update -qq
		sudo apt-get install -y docker.io
		sudo systemctl enable --now docker
	elif command -v dnf >/dev/null 2>&1; then
		sudo dnf install -y docker
		sudo systemctl enable --now docker
	else
		echo "Unsupported OS: install Docker manually"
		exit 1
	fi
	sudo usermod -aG docker "$USER" || true
fi

if docker info >/dev/null 2>&1; then
	DC="docker"
elif sudo docker info >/dev/null 2>&1; then
	DC="sudo docker"
else
	echo "Docker is not available. Re-run deploy after logging in again."
	exit 1
fi

if ! $DC compose version >/dev/null 2>&1; then
	echo "Installing Docker Compose plugin..."
	sudo mkdir -p /usr/local/lib/docker/cli-plugins
	sudo curl -fsSL "https://github.com/docker/compose/releases/download/v2.32.4/docker-compose-linux-x86_64" \
		-o /usr/local/lib/docker/cli-plugins/docker-compose
	sudo chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
fi

if [[ ! -f .env ]]; then
	POSTGRES_PASSWORD="$(openssl rand -hex 16)"
	cat > .env <<EOF
POSTGRES_USER=coffee
POSTGRES_PASSWORD=$POSTGRES_PASSWORD
POSTGRES_DB=coffee
SYNC_USER=prashant
SYNC_PASS=skywalker
HOST_API_PORT=$HOST_API_PORT
EOF
	chmod 600 .env
	echo "Created .env with generated passwords"
else
	echo "Using existing .env"
	if ! grep -q '^HOST_API_PORT=' .env; then
		echo "HOST_API_PORT=$HOST_API_PORT" >> .env
	fi
fi

$DC compose up -d --build

echo "---"
$DC compose ps

SYNC_USER=$(grep '^SYNC_USER=' .env | cut -d= -f2-)
SYNC_PASS=$(grep '^SYNC_PASS=' .env | cut -d= -f2-)

echo "==> Health check"
sleep 3
curl -fsS "http://127.0.0.1:${HOST_API_PORT}/healthz"
echo
curl -fsS -u "$SYNC_USER:$SYNC_PASS" "http://127.0.0.1:${HOST_API_PORT}/life-log?since=0"
echo

echo "==> Updating Caddy for /coffee-sync/*"
CADDYFILE="/etc/caddy/Caddyfile"
if [[ -w "$CADDYFILE" ]]; then
	CADDY_SUDO=""
else
	CADDY_SUDO="sudo"
fi

if ! $CADDY_SUDO grep -q 'handle /coffee-sync/\*' "$CADDYFILE" 2>/dev/null; then
	$CADDY_SUDO cp "$CADDYFILE" "${CADDYFILE}.bak.$(date +%s)"
	$CADDY_SUDO awk -v port="$HOST_API_PORT" '
		/handle \/coffee-sync\// { skip=1 }
		/^\treverse_proxy 127\.0\.0\.1:8080$/ && !done && !skip {
			print "\thandle /coffee-sync/* {"
			print "\t\turi strip_prefix /coffee-sync"
			print "\t\treverse_proxy 127.0.0.1:" port
			print "\t}"
			print ""
			done=1
		}
		{ print }
	' "$CADDYFILE" | $CADDY_SUDO tee "${CADDYFILE}.new" >/dev/null
	$CADDY_SUDO mv "${CADDYFILE}.new" "$CADDYFILE"
	$CADDY_SUDO systemctl reload caddy || $CADDY_SUDO caddy reload --config "$CADDYFILE"
	echo "Caddy updated"
else
	echo "Caddy already routes /coffee-sync/*"
fi

echo ""
echo "Sync API ready:"
echo "  URL:  https://${SYNC_HOST}/coffee-sync"
echo "  User: $SYNC_USER"
echo "  Pass: (see $REMOTE_DIR/.env)"
REMOTE_SCRIPT

echo "==> Done"
