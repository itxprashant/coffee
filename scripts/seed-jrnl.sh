#!/usr/bin/env bash
# Seed Life Log from jrnl into ~/.coffee/coffee.db and push to sync server.
#
#   ./scripts/seed-jrnl.sh --dry-run
#   COFFEE_SYNC_PASS=secret ./scripts/seed-jrnl.sh
#   ./scripts/seed-jrnl.sh -from 2024-01-01
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec python3 "$DIR/../sync-server/scripts/import-jrnl.py" "$@"
