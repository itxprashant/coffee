# Coffee sync server

Postgres + Ktor sync API for Life Log entries and Habits. Deployed on `bots-server` behind Caddy.

## API (HTTP Basic Auth)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/healthz` | Health check (no auth) |
| GET | `/life-log?since=<ms>` | Pull Life Log entries updated after timestamp |
| POST | `/life-log` | Push `{ "entries": [...] }` |
| GET | `/habits?since=<ms>` | Pull habit definitions updated after timestamp |
| POST | `/habits` | Push `{ "habits": [...] }` |
| GET | `/habit-completions?since=<ms>` | Pull habit check-ins updated after timestamp |
| POST | `/habit-completions` | Push `{ "completions": [...] }` |

Conflict rule: last-write-wins on `updatedAt`.

## Local dev

```bash
cp .env.example .env   # edit passwords
./gradlew :sync-server:shadowJar
docker compose up --build
curl http://127.0.0.1:8080/healthz
curl -u coffee:change-me 'http://127.0.0.1:8080/life-log?since=0'
```

## Deploy to bots-server

```bash
./deploy.sh
```

Requires `ssh bots-server` to work from your machine. Creates `~/coffee-sync` on the VM, installs Docker if needed, builds the API image, starts Postgres, and updates Caddy to proxy `/coffee-sync/*` to the API (port 8082 on bots-server; 8080 is used by another service).

After deploy, credentials are in `~/coffee-sync/.env` on the VM.

Public base URL (via Caddy on sslip.io host):

```
https://4-246-65-142.sslip.io/coffee-sync
```

Life Log endpoint: `{baseUrl}/life-log`

Use the `SYNC_USER` / `SYNC_PASS` from the remote `.env` in the Coffee app settings.

## Import from jrnl

Seed your local [jrnl](https://jrnl.sh) journal into Coffee Life Log (`~/.coffee/coffee.db`) and push to the sync server. Jrnl titles are merged into the entry body (Coffee stores a single text field).

From the repo root:

```bash
chmod +x scripts/seed-jrnl.sh
./scripts/seed-jrnl.sh --dry-run   # preview
./scripts/seed-jrnl.sh             # seed local DB + push
```

Or from `sync-server/scripts/` (sync API only, no local DB):

```bash
chmod +x sync-server/scripts/import-jrnl.sh
./sync-server/scripts/import-jrnl.sh --skip-db
```

Optional jrnl filters are passed through:

```bash
./scripts/seed-jrnl.sh -from 2024-01-01
```

Environment overrides:

```bash
COFFEE_SYNC_URL=https://4-246-65-142.sslip.io/coffee-sync \
COFFEE_SYNC_USER=prashant \
COFFEE_SYNC_PASS=your-password \
COFFEE_DB=~/.coffee/coffee.db \
./scripts/seed-jrnl.sh
```

Flags: `--skip-db` (push only), `--skip-push` (local seed only), `--dry-run`.

Each jrnl entry gets a stable `jrnl-<hash>` id, so re-running the import updates existing rows instead of duplicating them. Open Life Log and sync to pull on other devices.

Tag → entry type mapping: `@work` → Work, `@health` → Health, `@travel` → Travel, `@moment` → Moment; otherwise Note.
