# Installing dynamic modules

**Full module authoring reference:** [module-api/MODULE_API.md](module-api/MODULE_API.md) — contract, Gradle setup, widgets, troubleshooting, and checklist.

Coffee loads modules at runtime on **Android** (DEX) and **Linux desktop** (JAR) without rebuilding the host app.

## Module bundle format

Each module is a folder containing:

| File | Platform | Description |
|------|----------|-------------|
| `module.dex` | Android | DEX bytecode from `exportCoffeeModule` |
| `module.jar` | Desktop | JVM jar from `exportCoffeeModuleJvm` |
| `manifest.json` | Both | Entry point metadata |

Example `manifest.json`:

```json
{
  "id": "sample-greeting",
  "entryClass": "com.coffee.modules.greeting.GreetingModule",
  "apiVersion": 1
}
```

Neither bundle may include `module-api` classes — the host app provides those at load time.

---

## Android

### Install location

```
Internal storage / coffee_modules / <module-id>/
  module.dex
  manifest.json
```

Full path: `/sdcard/coffee_modules/<module-id>/`

Open Coffee → **Modules** → tap **Reload** (refresh icon).

**Android 11+:** Coffee needs **All files access** to read `coffee_modules`. On first reload, tap the hint card or Reload; enable access in Settings, then reload again.

### Build and install sample module

```bash
./gradlew :modules:sample-greeting:exportCoffeeModule
adb push dist/modules/sample-greeting /sdcard/coffee_modules/
```

Then reload modules in the app. **Greeting** appears with an **Installed** badge.

### Safexpress tracker

Tracks Safexpress courier shipments.

```bash
./gradlew :modules:safexpress-tracker:exportCoffeeModule
adb push dist/modules/safexpress-tracker /sdcard/coffee_modules/
```

Open Coffee → **Modules** → **Reload**. Enter a waybill number (e.g. `500051163409`) to track.

### SportsStream (pitsport)

Live sports streams and motorsport. Module id: `pitsport`, UI title: **SportsStream**.

```bash
./gradlew :modules:pitsport:exportCoffeeModule
adb push dist/modules/pitsport /sdcard/coffee_modules/
```

Includes a home screen widget (Android). Streaming may need the proxy in `tools/streamed-proxy/` — see that README.

### Module store (Android)

Browse **Modules → Store** to install from the hosted catalog. The marketplace deploys **DEX bundles only** — see [marketplace/README.md](marketplace/README.md).

---

## Linux desktop

### Install location

```
~/.coffee/coffee_modules/<module-id>/
  module.jar
  manifest.json
```

Database: `~/.coffee/coffee.db`

### Import a module

1. Export the desktop bundle:
   ```bash
   ./gradlew :modules:pitsport:exportCoffeeModuleJvm
   ```
   Output: `dist/modules/pitsport-desktop/` (contains `module.jar` + `manifest.json`).

2. Open Coffee → **Modules** → **Import module**.

3. Select the export folder (or `module.jar` directly).

4. The module appears in the sidebar after import.

### SportsStream (pitsport) on desktop

```bash
./gradlew :modules:pitsport:exportCoffeeModuleJvm
```

Import `dist/modules/pitsport-desktop/` via **Modules → Import module**.

Proxy settings are in the module's in-app settings (disabled by default). See `tools/streamed-proxy/README.md` if streams are geo-blocked.

### Desktop store limitation

The hosted marketplace serves `module.dex` only. **Store install does not work on desktop** — use import or manual copy to `~/.coffee/coffee_modules/<id>/`.

---

## Home screen widget (Android)

Android requires widget registration in the host APK, so Coffee ships one generic **Coffee Module** widget. **Modules own the data and refresh logic** via `ModuleWidgetCapable`.

### Add a widget

1. Push and load a widget-capable module (Safexpress or SportsStream):
   ```bash
   adb push dist/modules/safexpress-tracker /sdcard/coffee_modules/
   ```
   Coffee → **Modules** → **Reload**
2. Long-press home screen → **Widgets** → **Coffee Module**
3. Pick the module in the configure screen

Without a loaded module, the picker is empty and refresh shows “Module not installed”.

### Module widget API

Implement in your module:

- `ModuleWidgetCapable` — factory for `ModuleWidgetContributor`
- `ModuleWidgetContributor.refreshWidget()` — fetch data, return `ModuleWidgetSnapshot`
- Save snapshots via `ModuleWidgetPersistence` (shared with the host widget)

References: `modules/safexpress-tracker/`, `modules/pitsport/`.

---

## Authoring a module

See **[module-api/MODULE_API.md](module-api/MODULE_API.md)** for the complete reference.

### Android-only module

1. Create an Android library under `modules/`.
2. `compileOnly(project(":module-api"))` + Compose `compileOnly`.
3. Implement `FeatureModule`.
4. Register `exportCoffeeModule` in `build.gradle.kts`.
5. Export → push → reload.

Template: `modules/sample-greeting/`

### KMP module (Android + desktop)

1. Copy `modules/pitsport/build.gradle.kts` as template.
2. `commonMain` for shared logic; `androidMain` / `desktopMain` for entry classes.
3. Register both `exportCoffeeModule` and `exportCoffeeModuleJvm`.
4. Do **not** add the module as a `composeApp` dependency — load via sideload/import.

---

## Notes

- Built-in modules (Life Log, Tasks, Reading, Quotes) are compiled into the app. IDs: `diary`, `todo`, `reading`, `quotes`.
- Dynamic modules cannot override a built-in id.
- Intended for personal/sideloaded installs. Google Play restricts runtime code loading for store apps.
- Agent/skill reference: [AGENTS.md](AGENTS.md), [.cursor/skills/coffee-module/SKILL.md](.cursor/skills/coffee-module/SKILL.md)
