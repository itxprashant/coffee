# AGENTS.md — Coffee repository guide

Instructions for AI coding agents working in this monorepo.

## What this is

**Coffee** is a Kotlin Multiplatform personal app (Android + Linux desktop) with:

- Built-in modules compiled into `composeApp` (Life Log, Tasks, Reading, Quotes)
- Dynamically loaded extensions under `modules/` (DEX on Android, JAR on desktop)
- Optional Life Log sync via self-hosted `sync-server/` (Ktor + Postgres)

There is **no** separate `core/`, `module-host/`, or `shell-*` project — everything lives in `composeApp/`.

## Repository map

| Path | Edit when… |
|------|------------|
| `composeApp/src/commonMain/` | Shared UI, navigation, DB, module loaders |
| `composeApp/src/androidMain/` | Android shell, Glance widgets, module store |
| `composeApp/src/desktopMain/` | Desktop shell, JDBC SQLite, file import, module store |
| `module-api/` | `FeatureModule` contract, `MODULE_API_VERSION` |
| `modules/<name>/` | Sideloadable extensions |
| `gradle/coffee-module-export*.gradle` | DEX/JAR export tasks |
| `sync-server/` | Life Log sync API only |
| `marketplace/` | Static Android module store |
| `tools/streamed-*` | PitSport/SportsStream streaming infrastructure |

## Module system rules

1. Dynamic modules depend on `:module-api` with **`compileOnly`** — never bundle `module-api` into `module.dex` or `module.jar`.
2. Compose, Ktor, coroutines already in `composeApp` → use **`compileOnly`** in modules.
3. Reserved built-in IDs: `diary`, `todo`, `reading`, `quotes` — do not reuse.
4. Entry class needs a **public no-arg constructor** (reflection load).
5. Bump `MODULE_API_VERSION` in `module-api` only on breaking contract changes; re-export all modules.
6. **Android export:** `./gradlew :modules:<id>:exportCoffeeModule` → `dist/modules/<id>/`
7. **Desktop export:** `./gradlew :modules:<id>:exportCoffeeModuleJvm` → `dist/modules/<id>-desktop/`
8. **`ModuleHost` is minimal** — only a file/folder picker (`LocalModuleHost`: `pickFile`/`pickFolder`); for everything else modules use platform APIs directly.
9. **Marketplace is Android-only** — deploys `module.dex`; desktop store install fails without `module.jar`.

KMP template: `modules/pitsport/`. Skill: [.cursor/skills/coffee-module/SKILL.md](.cursor/skills/coffee-module/SKILL.md).

## Platform differences

| | Android | Desktop |
|---|---------|---------|
| Bundle | `module.dex` + `manifest.json` | `module.jar` + `manifest.json` |
| Loader | `AndroidModuleLoader` (DexClassLoader) | `DesktopModuleLoader` (URLClassLoader) |
| Install path | `/sdcard/coffee_modules/<id>/` | `~/.coffee/coffee_modules/<id>/` |
| Store install | Works (DEX from marketplace) | Import manually or extend marketplace |
| Widgets | `ModuleWidgetCapable` + Glance | Not supported |

Dynamic modules appear in the sidebar automatically after reload/import. Nothing is hardcoded into `DesktopModuleManager` anymore.

## Common commands

```bash
# App
./gradlew :composeApp:assembleDebug
./gradlew :composeApp:run
./gradlew :composeApp:createDistributable
./scripts/install-desktop-shortcut.sh

# Module export
./gradlew :modules:pitsport:exportCoffeeModule :modules:pitsport:exportCoffeeModuleJvm

# Sync server
./gradlew :sync-server:shadowJar
cd sync-server && docker compose up -d
```

Use `--no-daemon` for one-off builds when RAM matters (install script already does).

## Do not

- Commit secrets: `keystore/`, `keystore.properties`, `local.properties`, `.env`
- Commit build artifacts: `build/`, `dist/`, `*.apk`, `node_modules/`
- **Delete database tables or drop databases** without explicit user permission
- Bundle `module-api` into module exports
- Force-push `main`/`master`
- Add unrelated refactors when fixing a targeted bug

## Doc index (source of truth)

| Topic | File |
|-------|------|
| Onboarding | [README.md](README.md) |
| Module install/author | [MODULES.md](MODULES.md) |
| Module API contract | [module-api/MODULE_API.md](module-api/MODULE_API.md) |
| Design tokens | [docs/DESIGN.md](docs/DESIGN.md) |
| Product tone | [docs/PRODUCT.md](docs/PRODUCT.md) |
| Historical plan | [docs/PLAN.md](docs/PLAN.md) (partially outdated) |
| Sync API | [sync-server/README.md](sync-server/README.md) |
| Module store | [marketplace/README.md](marketplace/README.md) |

## Known gaps (docs vs reality)

- `docs/PLAN.md` mentions Supabase, encryption, recurring todos — not implemented; sync is Life Log only via `sync-server/`.
- Koin is in Gradle deps but unused in source.
- PitSport module id is `pitsport`; UI title is **SportsStream**.
- Desktop file import uses parented Swing folder picker on wlroots compositors (Hyprland, sway); zenity/kdialog on GNOME/KDE.

## Verification checklist

**Android module:** export → `adb push dist/modules/<id> /sdcard/coffee_modules/` → Modules → Reload.

**Desktop module:** export JVM → Modules → Import module → select `dist/modules/<id>-desktop/` → confirm sidebar entry.

**Desktop app:** `./scripts/install-desktop-shortcut.sh` after `desktopMain` changes that affect jlink modules.
