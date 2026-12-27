#!/usr/bin/env bash
# Backwards-compatible wrapper — prefer scripts/install-desktop-shortcut.sh
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/scripts/install-desktop-shortcut.sh" "$@"
