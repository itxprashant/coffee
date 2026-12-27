#!/usr/bin/env bash
# Deploy streamed.pk gateway + HLS resolver to bots-server (Docker + Caddy).
#
# Usage:
#   ./deploy.sh
#   REMOTE=bots-server ./deploy.sh
#
# Requires tools/streamed-hls-resolver (clone once):
#   git clone --depth 1 https://github.com/sharoon7171/streamed-pk-hls-stream-resolver.git \
#     ../streamed-hls-resolver

set -euo pipefail

REMOTE="${REMOTE:-bots-server}"
REMOTE_DIR="${REMOTE_DIR:-/home/azureuser/streamed-proxy}"
HOST_PORT="${HOST_PORT:-8083}"
PROXY_HOST="${PROXY_HOST:-4-246-65-142.sslip.io}"
PUBLIC_BASE="https://${PROXY_HOST}/streamed-proxy"
REPO_ROOT="$(cd "$(dirname "$0")" && pwd)"
RESOLVER_ROOT="$(cd "$REPO_ROOT/../streamed-hls-resolver" && pwd)"

if [[ ! -f "$RESOLVER_ROOT/package.json" ]]; then
	echo "Missing $RESOLVER_ROOT — clone streamed-pk-hls-stream-resolver first." >&2
	exit 1
fi

echo "==> Syncing gateway to $REMOTE:$REMOTE_DIR"
ssh "$REMOTE" "mkdir -p '$REMOTE_DIR' '$REMOTE_DIR/hls-resolver'"
rsync -az -e ssh \
	"$REPO_ROOT/server.js" \
	"$REPO_ROOT/Dockerfile" \
	"$REPO_ROOT/docker-compose.yml" \
	"$REMOTE:$REMOTE_DIR/"
rsync -az -e ssh --delete \
	--exclude node_modules \
	"$RESOLVER_ROOT/" \
	"$REMOTE:$REMOTE_DIR/hls-resolver/"

echo "==> Remote setup (Docker + Caddy)"
ssh "$REMOTE" \
	REMOTE_DIR="$REMOTE_DIR" \
	HOST_PORT="$HOST_PORT" \
	PROXY_HOST="$PROXY_HOST" \
	PUBLIC_BASE="$PUBLIC_BASE" \
	bash -se <<'REMOTE_SCRIPT'
set -euo pipefail
cd "$REMOTE_DIR"
export HOST_PORT PUBLIC_BASE

if docker info >/dev/null 2>&1; then
	DC="docker"
elif sudo docker info >/dev/null 2>&1; then
	DC="sudo docker"
else
	echo "Docker not available on $HOSTNAME"
	exit 1
fi

# docker-compose build context for hls-resolver is ../streamed-hls-resolver from compose file;
# on server we use ./hls-resolver — patch compose for remote layout.
sed 's|context: ../streamed-hls-resolver|context: ./hls-resolver|' docker-compose.yml > docker-compose.remote.yml
$DC compose -f docker-compose.remote.yml up -d --build

echo "==> Health check"
sleep 4
curl -fsS "http://127.0.0.1:${HOST_PORT}/"
echo
curl -fsS "http://127.0.0.1:${HOST_PORT}/api/sports" | head -c 200
echo
curl -fsS -X POST "http://127.0.0.1:${HOST_PORT}/api/stream" \
	-H 'content-type: application/json' \
	-d '{"url":"https://embed.st/embed/admin/ppv-chicago-cubs-vs-milwaukee-brewers/1"}' | head -c 300
echo

echo "==> Updating Caddy for /streamed-proxy/*"
CADDYFILE="/etc/caddy/Caddyfile"
if [[ -w "$CADDYFILE" ]]; then
	CADDY_SUDO=""
else
	CADDY_SUDO="sudo"
fi

if ! $CADDY_SUDO grep -q 'handle /streamed-proxy/\*' "$CADDYFILE" 2>/dev/null; then
	$CADDY_SUDO cp "$CADDYFILE" "${CADDYFILE}.bak.streamed-proxy.$(date +%s)"
	$CADDY_SUDO awk -v port="$HOST_PORT" '
		/handle \/streamed-proxy\// { skip=1 }
		/^\treverse_proxy 127\.0\.0\.1:8080$/ && !done && !skip {
			print "\thandle /streamed-proxy/* {"
			print "\t\turi strip_prefix /streamed-proxy"
			print "\t\treverse_proxy 127.0.0.1:" port
			print "\t}"
			print ""
			done=1
		}
		{ print }
	' "$CADDYFILE" | $CADDY_SUDO tee "${CADDYFILE}.new" >/dev/null
	$CADDY_SUDO mv "${CADDYFILE}.new" "$CADDYFILE"
	$CADDY_SUDO caddy validate --config "$CADDYFILE"
	$CADDY_SUDO systemctl reload caddy || $CADDY_SUDO caddy reload --config "$CADDYFILE"
	echo "Caddy updated"
else
	echo "Caddy already routes /streamed-proxy/*"
	$CADDY_SUDO systemctl reload caddy 2>/dev/null || true
fi
REMOTE_SCRIPT

PUBLIC_URL="https://${PROXY_HOST}/streamed-proxy"
echo ""
echo "Streamed gateway ready:"
echo "  URL: $PUBLIC_URL"
echo "  HLS resolve: POST $PUBLIC_URL/api/stream"
echo "  HLS relay:   GET  $PUBLIC_URL/api/hls?..."
echo ""
echo "Coffee module settings → Streamed.pk proxy URL:"
echo "  $PUBLIC_URL"
echo "==> Done"
