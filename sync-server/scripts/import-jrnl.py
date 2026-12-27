#!/usr/bin/env python3
"""Import jrnl journal entries into Coffee Life Log (local SQLite + sync API)."""

from __future__ import annotations

import argparse
import base64
import hashlib
import json
import os
import sqlite3
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime
from pathlib import Path

TAG_TO_TYPE = {
    "work": "WORK",
    "health": "HEALTH",
    "travel": "TRAVEL",
    "moment": "MOMENT",
}

DEFAULT_URL = os.environ.get("COFFEE_SYNC_URL", "https://4-246-65-142.sslip.io/coffee-sync")
DEFAULT_USER = os.environ.get("COFFEE_SYNC_USER", "prashant")
DEFAULT_PASS = os.environ.get("COFFEE_SYNC_PASS", "")
DEFAULT_DB = os.environ.get(
    "COFFEE_DB",
    str(Path.home() / ".coffee" / "coffee.db"),
)


def stable_id(entry: dict) -> str:
    key = "|".join(
        [
            entry.get("date", ""),
            entry.get("time") or "00:00",
            entry.get("title", ""),
            entry.get("body") or "",
        ]
    )
    digest = hashlib.sha256(key.encode("utf-8")).hexdigest()[:20]
    return f"jrnl-{digest}"


def to_epoch_ms(date_str: str, time_str: str | None) -> int:
    dt = datetime.strptime(f"{date_str} {time_str or '00:00'}", "%Y-%m-%d %H:%M")
    return int(dt.timestamp() * 1000)


def normalize_tags(tags: list[str]) -> list[str]:
    return [tag.lstrip("@").lower() for tag in tags if tag.strip()]


def map_entry_type(tags: list[str]) -> str:
    for tag in normalize_tags(tags):
        if tag in TAG_TO_TYPE:
            return TAG_TO_TYPE[tag]
    return "NOTE"


def merge_body(entry: dict) -> str:
    title = (entry.get("title") or "").strip()
    body = (entry.get("body") or "").strip()
    if title and body:
        return f"{title}\n\n{body}"
    return title or body


def jrnl_entry_to_dto(entry: dict, *, bump_updated: bool = True) -> dict:
    ts = to_epoch_ms(entry["date"], entry.get("time"))
    tags = normalize_tags(entry.get("tags") or [])
    updated_at = int(time.time() * 1000) if bump_updated else ts
    return {
        "id": stable_id(entry),
        "createdAt": ts,
        "updatedAt": updated_at,
        "deletedAt": None,
        "entryDate": entry["date"],
        "title": "",
        "body": merge_body(entry),
        "mood": None,
        "tags": ",".join(tags),
        "entryType": map_entry_type(entry.get("tags") or []),
    }


def load_jrnl_json(jrnl_args: list[str]) -> list[dict]:
    cmd = ["jrnl", "--format", "json", *jrnl_args]
    proc = subprocess.run(cmd, check=True, capture_output=True, text=True)
    payload = json.loads(proc.stdout)
    entries = payload.get("entries")
    if not isinstance(entries, list):
        raise SystemExit("jrnl JSON export did not contain an entries list")
    return entries


def seed_local_db(db_path: str, entries: list[dict], dry_run: bool) -> None:
    if not entries:
        print("No entries to seed locally.")
        return

    if dry_run:
        print(f"Dry run: would upsert {len(entries)} rows into {db_path}")
        return

    path = Path(db_path)
    path.parent.mkdir(parents=True, exist_ok=True)

    conn = sqlite3.connect(path)
    try:
        conn.executemany(
            """
            INSERT OR REPLACE INTO diaryEntry(
                id, createdAt, updatedAt, entryDate, title, body, mood, tags, entryType, deletedAt, syncedAt
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            [
                (
                    entry["id"],
                    entry["createdAt"],
                    entry["updatedAt"],
                    entry["entryDate"],
                    entry["title"],
                    entry["body"],
                    entry["mood"],
                    entry["tags"],
                    entry["entryType"],
                    entry["deletedAt"],
                    None,
                )
                for entry in entries
            ],
        )
        conn.commit()
    finally:
        conn.close()

    print(f"Seeded {len(entries)} entries into {db_path}")


def mark_local_synced(db_path: str, entries: list[dict]) -> None:
    if not entries:
        return
    conn = sqlite3.connect(db_path)
    try:
        conn.executemany(
            "UPDATE diaryEntry SET syncedAt = updatedAt WHERE id = ?",
            [(entry["id"],) for entry in entries],
        )
        conn.commit()
    finally:
        conn.close()


def push_entries(base_url: str, user: str, password: str, entries: list[dict], dry_run: bool) -> None:
    if not entries:
        print("No entries to push.")
        return

    if dry_run:
        print(f"Dry run: would push {len(entries)} entries")
        for entry in entries[:3]:
            print(json.dumps(entry, indent=2))
        if len(entries) > 3:
            print(f"... and {len(entries) - 3} more")
        return

    if not password:
        raise SystemExit("COFFEE_SYNC_PASS (or --password) is required to push")

    url = f"{base_url.rstrip('/')}/life-log"
    body = json.dumps({"entries": entries}).encode("utf-8")
    auth = base64.b64encode(f"{user}:{password}".encode("utf-8")).decode("ascii")
    request = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "Authorization": f"Basic {auth}",
            "Content-Type": "application/json",
            "Accept": "application/json",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            result = json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="replace")
        raise SystemExit(f"Sync API error {exc.code}: {detail}") from exc

    print(f"Pushed {len(entries)} entries -> accepted={result.get('accepted')} skipped={result.get('skipped')}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", default=DEFAULT_URL, help="Coffee sync base URL")
    parser.add_argument("--user", default=DEFAULT_USER, help="HTTP Basic Auth username")
    parser.add_argument("--password", default=DEFAULT_PASS, help="HTTP Basic Auth password")
    parser.add_argument("--db", default=DEFAULT_DB, help="Local Coffee SQLite database path")
    parser.add_argument("--dry-run", action="store_true", help="Print mapped entries without writing")
    parser.add_argument("--skip-db", action="store_true", help="Skip seeding local SQLite")
    parser.add_argument("--skip-push", action="store_true", help="Skip pushing to sync API")
    parser.add_argument(
        "--preserve-updated-at",
        action="store_true",
        help="Keep jrnl timestamps as updatedAt (re-push may be skipped server-side)",
    )
    parser.add_argument(
        "jrnl_args",
        nargs="*",
        help="Extra args passed to jrnl before --format json (e.g. -from 2020)",
    )
    args = parser.parse_args()

    try:
        raw_entries = load_jrnl_json(args.jrnl_args)
    except FileNotFoundError as exc:
        raise SystemExit("jrnl CLI not found. Install jrnl first.") from exc
    except subprocess.CalledProcessError as exc:
        stderr = exc.stderr.strip() if exc.stderr else exc.stdout
        raise SystemExit(f"jrnl failed: {stderr}") from exc

    mapped = [jrnl_entry_to_dto(entry, bump_updated=not args.preserve_updated_at) for entry in raw_entries]
    print(f"Loaded {len(raw_entries)} jrnl entries")

    if not args.skip_db:
        seed_local_db(args.db, mapped, args.dry_run)

    if not args.skip_push:
        push_entries(args.url, args.user, args.password, mapped, args.dry_run)
        if not args.dry_run and not args.skip_db:
            mark_local_synced(args.db, mapped)


if __name__ == "__main__":
    main()
