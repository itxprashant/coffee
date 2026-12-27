#!/usr/bin/env python3
"""Build marketplace catalog.json from exported module bundles."""

from __future__ import annotations

import json
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DIST = ROOT / "dist" / "modules"
OUT = ROOT / "marketplace" / "catalog.json"


def main() -> int:
    modules: list[dict] = []
    if not DIST.exists():
        print(f"No exported modules at {DIST}", file=sys.stderr)
        OUT.parent.mkdir(parents=True, exist_ok=True)
        OUT.write_text(json.dumps({"modules": [], "updatedAt": int(time.time() * 1000)}, indent=2) + "\n")
        return 0

    for module_dir in sorted(DIST.iterdir()):
        if not module_dir.is_dir():
            continue
        manifest_path = module_dir / "manifest.json"
        dex_path = module_dir / "module.dex"
        if not manifest_path.exists() or not dex_path.exists():
            print(f"Skipping {module_dir.name}: missing manifest.json or module.dex", file=sys.stderr)
            continue
        manifest = json.loads(manifest_path.read_text())
        modules.append(
            {
                "id": manifest["id"],
                "title": manifest.get("title") or manifest["id"],
                "tagline": manifest.get("tagline") or "",
                "version": manifest.get("version") or "1.0.0",
                "apiVersion": manifest.get("apiVersion", 1),
                "accent": manifest.get("accent") or "HONEY",
                "dexSizeBytes": dex_path.stat().st_size,
            }
        )

    catalog = {"modules": modules, "updatedAt": int(time.time() * 1000)}
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(catalog, indent=2) + "\n")
    print(f"Wrote {len(modules)} module(s) to {OUT}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
