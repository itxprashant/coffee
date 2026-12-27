# Coffee

A personal **master app** for daily life — journaling, tasks, reading, quotes — plus a **dynamic module system** for custom tools. Built with **Kotlin Multiplatform** and **Compose** for **Android** and **Linux desktop**.

Warm, native UI. Built-in features and sideloaded extensions share the same module contract.

## Features

| Built-in module | ID | Notes |
|-----------------|-----|-------|
| Life Log | `diary` | Local SQLite; optional sync via [sync-server](sync-server/README.md) |
| Tasks | `todo` | Local only |
| Reading | `reading` | Local only |
| Daily Quotes | `quotes` | Bundled quotes + favorites |

**Dynamic modules** (Android DEX / desktop JAR): sample-greeting, safexpress-tracker, pitsport (SportsStream). See [MODULES.md](MODULES.md).

## Prerequisites

- **JDK 17+**
- **Android SDK** (for Android builds)
- **Node 22+** (optional — only for PitSport streaming tools under `tools/`)

## Quick start

### Android

```bash
./gradlew :composeApp:assembleDebug
adb install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

### Linux desktop

```bash
# Run from source
./gradlew :composeApp:run

# Build + install launcher (~/.local/share/coffee-app/)
./scripts/install-desktop-shortcut.sh
```

Desktop data lives in `~/.coffee/` (SQLite DB + sideloaded modules).

## Repository layout

```
composeApp/          Main KMP app (commonMain + androidMain + desktopMain)
module-api/          FeatureModule contract shared with dynamic modules
modules/             Sideloadable extensions (sample-greeting, safexpress-tracker, pitsport)
sync-server/         Life Log sync API (Ktor + Postgres, Docker)
marketplace/         Static module store (Android DEX bundles)
tools/               PitSport streaming helpers (HLS resolver, geo proxy)
scripts/             Dev/install scripts
docs/                Product, design, and historical planning docs
dist/                Gradle export output (gitignored; regenerated)
```

## Dynamic modules

| Task | Command |
|------|---------|
| Export Android bundle | `./gradlew :modules:<name>:exportCoffeeModule` → `dist/modules/<id>/` |
| Export desktop bundle | `./gradlew :modules:<name>:exportCoffeeModuleJvm` → `dist/modules/<id>-desktop/` |
| Android install | `adb push dist/modules/<id> /sdcard/coffee_modules/` |
| Desktop install | Coffee → **Modules** → **Import module** → pick folder with `module.jar` + `manifest.json` |

Authoring guide: [MODULES.md](MODULES.md) · Contract: [module-api/MODULE_API.md](module-api/MODULE_API.md)

## Module store

The hosted marketplace serves **Android `module.dex` bundles only**. Desktop users should import `module.jar` manually or build from source. See [marketplace/README.md](marketplace/README.md).

## Deploy

| Service | Script |
|---------|--------|
| Life Log sync | [sync-server/deploy.sh](sync-server/deploy.sh) |
| Module store | [marketplace/deploy.sh](marketplace/deploy.sh) |
| Streamed proxy (PitSport) | [tools/streamed-proxy/deploy.sh](tools/streamed-proxy/deploy.sh) |

## Documentation

| Doc | Purpose |
|-----|---------|
| [AGENTS.md](AGENTS.md) | Guide for AI agents working in this repo |
| [MODULES.md](MODULES.md) | Installing and authoring dynamic modules |
| [docs/PRODUCT.md](docs/PRODUCT.md) | Product tone and principles |
| [docs/DESIGN.md](docs/DESIGN.md) | Design system reference |
| [docs/PLAN.md](docs/PLAN.md) | Original architecture plan (partially implemented) |

## Gradle projects

Defined in [settings.gradle.kts](settings.gradle.kts):

`:composeApp` · `:sync-server` · `:module-api` · `:modules:sample-greeting` · `:modules:safexpress-tracker` · `:modules:pitsport`
