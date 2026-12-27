#!/usr/bin/env bash
# Import all jrnl entries into Coffee Life Log sync API.
#
# Usage:
#   ./import-jrnl.sh
#   ./import-jrnl.sh --dry-run
#   COFFEE_SYNC_PASS=secret ./import-jrnl.sh -from 2024-01-01

set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
exec python3 "$DIR/import-jrnl.py" "$@"
