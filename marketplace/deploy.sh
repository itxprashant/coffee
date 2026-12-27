#!/usr/bin/env bash
# Export modules, build catalog, and deploy marketplace static files to bots-server.
#
# Usage:
#   ./deploy.sh
#   REMOTE=bots-server ./deploy.sh

set -euo pipefail

REMOTE="${REMOTE:-bots-server}"
REMOTE_DIR="${REMOTE_DIR:-/var/www/coffee-marketplace}"
SYNC_HOST="${SYNC_HOST:-4-246-65-142.sslip.io}"
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "==> Exporting dynamic modules"
cd "$REPO_ROOT"
./gradlew \
	:modules:sample-greeting:exportCoffeeModule \
	:modules:safexpress-tracker:exportCoffeeModule \
	:modules:pitsport:exportCoffeeModule \
	--quiet

echo "==> Building catalog.json"
python3 "$REPO_ROOT/marketplace/scripts/build-catalog.py"

echo "==> Preparing marketplace bundle"
STAGE="$(mktemp -d)"
trap 'rm -rf "$STAGE"' EXIT
mkdir -p "$STAGE/modules"
cp "$REPO_ROOT/marketplace/catalog.json" "$STAGE/"
for id in dist/modules/*/; do
	module_id="$(basename "$id")"
	mkdir -p "$STAGE/modules/$module_id"
	cp "dist/modules/$module_id/manifest.json" "$STAGE/modules/$module_id/"
	cp "dist/modules/$module_id/module.dex" "$STAGE/modules/$module_id/"
done

echo "==> Syncing to $REMOTE:$REMOTE_DIR"
ssh "$REMOTE" "sudo mkdir -p '$REMOTE_DIR' && sudo chown \$(whoami):\$(whoami) '$REMOTE_DIR'"
rsync -az --delete -e ssh "$STAGE/" "$REMOTE:$REMOTE_DIR/"
ssh "$REMOTE" "sudo chown -R caddy:caddy '$REMOTE_DIR' && sudo chmod -R a+rX '$REMOTE_DIR'"

echo "==> Updating Caddy for /coffee-marketplace/*"
ssh "$REMOTE" REMOTE_DIR="$REMOTE_DIR" bash -se <<'REMOTE_SCRIPT'
set -euo pipefail
CADDYFILE="/etc/caddy/Caddyfile"
if [[ -w "$CADDYFILE" ]]; then
	CADDY_SUDO=""
else
	CADDY_SUDO="sudo"
fi

if ! $CADDY_SUDO grep -q 'handle /coffee-marketplace/\*' "$CADDYFILE" 2>/dev/null; then
	$CADDY_SUDO cp "$CADDYFILE" "${CADDYFILE}.bak.marketplace.$(date +%s)"
	$CADDY_SUDO awk -v root="$REMOTE_DIR" '
		/handle \/coffee-marketplace\// { skip=1 }
		/^\treverse_proxy 127\.0\.0\.1:8080$/ && !done && !skip {
			print "\thandle /coffee-marketplace/* {"
			print "\t\turi strip_prefix /coffee-marketplace"
			print "\t\troot * " root
			print "\t\tfile_server"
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
	echo "Caddy already routes /coffee-marketplace/*"
fi
REMOTE_SCRIPT

echo ""
echo "Marketplace ready:"
echo "  Catalog: https://${SYNC_HOST}/coffee-marketplace/catalog.json"
echo "  Example: https://${SYNC_HOST}/coffee-marketplace/modules/sample-greeting/module.dex"
echo "==> Done"
