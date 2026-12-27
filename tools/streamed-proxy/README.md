# Streamed.pk proxy (Cloudflare Worker)

Use this when **streamed.pk** is blocked on mobile data or Wi‑Fi but you can reach Cloudflare Worker URLs.

## Deploy on bots-server (self-hosted)

```bash
cd tools/streamed-proxy
./deploy.sh
```

This syncs to `bots-server`, runs Docker on port **8083**, and adds Caddy route `/streamed-proxy/*`.

Public URL (after deploy):

`https://4-246-65-142.sslip.io/streamed-proxy`

Paste that into **Coffee → PitSport → Settings → Streamed.pk proxy URL**.

## Deploy to Cloudflare Workers (alternative)

1. Install [Wrangler](https://developers.cloudflare.com/workers/wrangler/) and log in: `npx wrangler login`
2. From this folder:

```bash
cd tools/streamed-proxy
npx wrangler deploy
```

3. Note the deployed URL, e.g. `https://streamed-proxy.<subdomain>.workers.dev`

## Configure Coffee module

1. Open **PitSport** module → **Settings** (gear icon)
2. Paste the worker URL into **Streamed.pk proxy**
3. Save and reload the Streamed tab

The module will call:

- `https://your-worker.workers.dev/api/matches/live` instead of `streamed.pk`
- `https://your-worker.workers.dev/embed?url=…` for in-app playback

## Endpoints

| Worker path | Forwards to |
|-------------|-------------|
| `/api/*` | `https://streamed.pk/api/*` |
| `/embed?url=https://embed.st/...` | That embed URL (for WebView player) |

## Self-hosted alternative

Any reverse proxy that mirrors the same paths works. Example Caddy snippet:

```caddy
handle /api/* {
    reverse_proxy https://streamed.pk {
        header_up Host streamed.pk
    }
}
handle /embed* {
    # implement ?url= passthrough or path rewrite
}
```

Paste your public base URL into the module settings the same way.
