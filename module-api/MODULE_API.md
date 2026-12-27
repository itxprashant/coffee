# Coffee Module API Reference

This document describes the **stable contract** between the Coffee Android host and every module—built-in (compiled into the APK) or **dynamic** (sideloaded at runtime). Use it as a step-by-step reference when authoring a new module.

For install/push commands only, see [MODULES.md](../MODULES.md) in the repo root.

---

## Table of contents

1. [Overview](#1-overview)
2. [Architecture](#2-architecture)
3. [API version](#3-api-version)
4. [Core types](#4-core-types)
5. [Implementing a module](#5-implementing-a-module)
6. [Project setup (Gradle)](#6-project-setup-gradle)
7. [Building and exporting](#7-building-and-exporting)
8. [Installing on device](#8-installing-on-device)
9. [Home screen widget API](#9-home-screen-widget-api)
10. [Classloading rules](#10-classloading-rules)
11. [Host integration](#11-host-integration)
12. [Built-in vs dynamic modules](#12-built-in-vs-dynamic-modules)
13. [Troubleshooting](#13-troubleshooting)
14. [Checklist: new module](#14-checklist-new-module)
15. [Future (not implemented yet)](#15-future-not-implemented-yet)

---

## 1. Overview

Coffee modules are **Compose screens** registered under a stable ID. The host:

- Shows them in the bottom nav / module catalog
- Opens them full-screen when selected
- Optionally shows a **Home glance** card on the dashboard
- Optionally exposes a **home screen widget** (Android Glance) fed by module-owned data

**Dynamic modules** ship as a folder on device storage:

```
/sdcard/coffee_modules/<module-id>/
  module.dex      # DEX bytecode (from exportCoffeeModule)
  manifest.json   # Entry class + API version
```

No APK rebuild is required after exporting and pushing a new bundle.

---

## 2. Architecture

```
┌─────────────────────────────────────────────────────────┐
│  Coffee host (composeApp)                               │
│  ┌─────────────┐  ┌──────────────────┐  ┌────────────┐ │
│  │ ModuleManager│  │ AndroidModuleLoader│  │ Glance widget│
│  │ + Registry  │  │ DexClassLoader   │  │ (generic)  │ │
│  └──────┬──────┘  └────────┬─────────┘  └─────┬──────┘ │
│         │                  │ reads              │       │
│         │                  ▼                    │       │
│         │         /sdcard/coffee_modules/       │       │
│         │                  │                    │       │
│         └──────────► FeatureModule ◄────────────┘       │
│                      (contract from module-api)         │
└─────────────────────────────────────────────────────────┘
                              ▲
                              │ compileOnly at build time
                              │ loaded from host at runtime
┌─────────────────────────────┴───────────────────────────┐
│  Your module (modules/my-module/)                         │
│  class MyModule : FeatureModule { ... }                 │
└─────────────────────────────────────────────────────────┘
```

**Important:** Types from `:module-api` (e.g. `FeatureModule`, `ModuleManifest`) must be loaded from the **host classloader** only. Your exported `module.dex` must **not** contain `module-api` classes. The Gradle setup uses `compileOnly(project(":module-api"))` so they are not packaged into the DEX.

---

## 3. API version

```kotlin
const val MODULE_API_VERSION = 1
```

Defined in `module-api/.../Module.kt`.

| Location | Field | Must match |
|----------|--------|------------|
| `manifest.json` on device | `apiVersion` | `MODULE_API_VERSION` |
| Host loader | hard check | rejects mismatch |

**When to bump:** Only when you break the `FeatureModule` contract incompatibly (rename methods, change required behavior, etc.). Bump `MODULE_API_VERSION` in `module-api`, rebuild the host APK, and re-export all dynamic modules with the new `apiVersion`.

---

## 4. Core types

### 4.1 `FeatureModule`

The interface every module implements:

```kotlin
interface FeatureModule {
    val manifest: ModuleManifest

    @Composable
    fun Screen()

    @Composable
    fun HomeGlance(onOpen: () -> Unit) { }  // optional override
}
```

| Member | Required | Description |
|--------|----------|-------------|
| `manifest` | Yes | Identity, title, icon, accent color |
| `Screen()` | Yes | Full-screen Compose UI when the module is opened |
| `HomeGlance()` | No | Compact preview on the Home tab; call `onOpen()` to navigate into the module |

**Source:** `module-api/src/commonMain/kotlin/com/coffee/app/module/Module.kt`

### 4.2 `ModuleManifest`

```kotlin
data class ModuleManifest(
    val id: String,           // stable unique id, e.g. "safexpress-tracker"
    val title: String,        // display name in catalog / nav
    val tagline: String,      // subtitle in module list
    val icon: ImageVector,    // Material icon
    val accent: ModuleAccent, // catalog / glance accent
    val source: ModuleSource = ModuleSource.BUILTIN,
)
```

| Field | Rules |
|-------|--------|
| `id` | Lowercase, hyphenated. Must match `manifest.json` `id` for dynamic modules. Must not collide with a built-in id. |
| `source` | Use `ModuleSource.DYNAMIC` in your module class; the host overwrites this when loading from DEX. Built-ins use `BUILTIN`. |

### 4.3 `ModuleAccent`

```kotlin
enum class ModuleAccent { HONEY, TERRACOTTA, SAGE, MOCHA }
```

Used for catalog rows and home glance styling. The host maps these to theme colors via `ModuleAccent.toColor()` in `composeApp` (not part of `module-api`).

### 4.4 `ModuleSource`

```kotlin
enum class ModuleSource { BUILTIN, DYNAMIC }
```

Shown in the Modules catalog (`Installed` badge for dynamic modules).

### 4.5 `ModuleInstallManifest`

JSON sidecar for dynamic loading (not used by built-in modules):

```kotlin
@Serializable
data class ModuleInstallManifest(
    val id: String,
    val entryClass: String,   // fully qualified JVM class name
    val apiVersion: Int = MODULE_API_VERSION,
)
```

Example `manifest.json`:

```json
{
  "id": "sample-greeting",
  "entryClass": "com.coffee.modules.greeting.GreetingModule",
  "apiVersion": 1
}
```

### 4.6 `ModuleRegistry`

Host-side registry merging built-in and dynamic modules. Dynamic modules **cannot override** a built-in id with the same `manifest.id`.

---

## 5. Implementing a module

### 5.1 Minimal example

Reference: `modules/sample-greeting/.../GreetingModule.kt`

```kotlin
class GreetingModule : FeatureModule {
    override val manifest = ModuleManifest(
        id = "sample-greeting",
        title = "Greeting",
        tagline = "A warm hello, loaded at runtime",
        icon = Icons.Rounded.WavingHand,
        accent = ModuleAccent.HONEY,
        source = ModuleSource.DYNAMIC,
    )

    @Composable
    override fun Screen() {
        // Your Compose UI
    }
}
```

Requirements:

- **Public no-arg constructor** — the loader calls `getDeclaredConstructor().newInstance()`.
- **`manifest.id`** must equal `manifest.json` `id`.
- **Compose** — use Material3 / host theme (`MaterialTheme.colorScheme`); the host wraps modules in `CoffeeTheme`.

### 5.2 Home glance (optional)

Override `HomeGlance` to show a preview on the Home tab:

```kotlin
@Composable
override fun HomeGlance(onOpen: () -> Unit) {
    HomeGlanceCard(
        title = manifest.title,
        icon = manifest.icon,
        accent = /* use manifest.accent in host via toColor() */,
        onOpen = onOpen,
    ) {
        Text("Last updated …")
    }
}
```

Built-in modules use `HomeGlanceCard` from `composeApp` design components. Dynamic modules typically keep glance UI self-contained with standard Compose Material3 (see built-in `DiaryModule` in the host for patterns).

### 5.3 Networking / storage in modules

There is no full `ModuleHost` capability object yet (`http()`, `secret()`, `schedule()`; see [Future](#15-future-not-implemented-yet)). Today, dynamic modules:

- Use **Android APIs directly** (`Context`, `SharedPreferences`, etc.) with `LocalContext.current`
- Depend on libraries **already in the host APK** with `compileOnly` (e.g. Ktor) — they must not be bundled in `module.dex`

Example: `SafexpressRepository` uses Ktor `HttpClient`; the host `composeApp` includes Ktor on the classpath so the module DEX resolves those classes at runtime.

**Do not** bundle duplicate copies of Compose, Ktor, or `module-api` into your export JAR/DEX.

### 5.4 File & folder picker (`ModuleHost`)

The host exposes a small, **additive** capability for opening the native system picker, so modules never spawn their own dialog and the picker matches the user's environment (kdialog on KDE/Hyprland, zenity elsewhere, SAF on Android). Read it from `LocalModuleHost` inside `Screen()`:

```kotlin
import com.coffee.app.module.LocalModuleHost
import com.coffee.app.module.readText

@Composable
override fun Screen() {
    val host = LocalModuleHost.current          // null in previews / very old hosts
    val scope = rememberCoroutineScope()
    Button(onClick = {
        scope.launch {
            val doc = host?.pickFile(extensions = listOf("json", "csv")) ?: return@launch
            val text = doc.readText()           // doc.name, doc.location also available
            // … parse and use it …
        }
    }) { Text("Import file") }
}
```

- `pickFile(extensions)` — system file picker; `extensions` are lowercase, no dot; empty = any file.
- `pickFolder()` — system folder picker.
- Both `suspend` and return `null` on cancel; call from a coroutine. The returned `PickedDocument` exposes `name`, `location` (desktop path / Android `content://` URI) and `readBytes()` / `readText()`.

This is purely additive: it required **no `MODULE_API_VERSION` bump**, modules that ignore it are unaffected, and modules that use it simply see `null` when run on a host built before it existed.

---

## 6. Project setup (Gradle)

### 6.1 Create subproject

Add to `settings.gradle.kts`:

```kotlin
include(":modules:my-module")
```

Create `modules/my-module/build.gradle.kts` modeled on `modules/sample-greeting/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    // alias(libs.plugins.kotlin.serialization)  // if needed
}

android {
    namespace = "com.coffee.modules.mymodule"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
}

dependencies {
    compileOnly(project(":module-api"))
    compileOnly(libs.kotlinx.coroutines.core)

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    compileOnly(composeBom)
    compileOnly("androidx.compose.ui:ui")
    compileOnly("androidx.compose.foundation:foundation")
    compileOnly("androidx.compose.material3:material3")
    compileOnly("androidx.compose.material:material-icons-extended")

    // Optional: host-provided libs (must exist in composeApp)
    // compileOnly(libs.ktor.client.core)
    // compileOnly(libs.ktor.client.okhttp)
}

apply(from = rootProject.file("gradle/coffee-module-export.gradle"))

(extra["registerCoffeeModuleExport"] as groovy.lang.Closure<*>).call(
    "my-module",                                    // manifest id
    "com.coffee.modules.mymodule.MyModule",         // entry class FQCN
)
```

### 6.2 Dependency rules

| Dependency | Scope | Packaged in module.dex? |
|------------|--------|-------------------------|
| `:module-api` | `compileOnly` | **No** (required) |
| Compose BOM / UI | `compileOnly` | **No** |
| Ktor, serialization (if host has them) | `compileOnly` | **No** |
| Your module code + private helpers | `implementation` | **Yes** |
| Third-party libs **not** in host APK | `implementation` | **Yes** (avoid unless small) |

If you `implementation` a library the host does not ship, you must either add it to `composeApp` or accept a larger DEX and possible duplicate-class issues.

---

## 7. Building and exporting

### 7.1 Export task

Each module registers `exportCoffeeModule` via `gradle/coffee-module-export.gradle`. It:

1. Depends on `bundleLibRuntimeToJarRelease`
2. Runs Android `d8` on the release classes JAR
3. Renames `classes.dex` → `module.dex`
4. Writes `manifest.json` next to it

Output directory:

```
dist/modules/<module-id>/
  module.dex
  manifest.json
```

### 7.2 Commands

```bash
# Sample module
./gradlew :modules:sample-greeting:exportCoffeeModule

# Safexpress (network + widget)
./gradlew :modules:safexpress-tracker:exportCoffeeModule
```

Requires Android SDK (`local.properties` → `sdk.dir`) and build-tools with `d8`.

---

## 8. Installing on device

### 8.1 Push bundle

```bash
adb push dist/modules/sample-greeting /sdcard/coffee_modules/
```

Result on device:

```
/sdcard/coffee_modules/sample-greeting/
  module.dex
  manifest.json
```

Folder name can differ from `id`, but the **`id` inside `manifest.json`** is what matters.

### 8.2 Load in app

1. Open Coffee → **Modules**
2. Tap **Reload** (refresh icon)
3. **Android 11+:** Grant **All files access** if prompted (`ModuleStorageAccess`)
4. Module appears with **Installed** badge; open from catalog or Home

### 8.3 Loader validation (failures)

The host (`AndroidModuleLoader`) rejects bundles when:

| Condition | Error symptom |
|-----------|----------------|
| Missing `manifest.json` | Skipped; error in reload message |
| Missing `module.dex` | Skipped |
| `apiVersion` mismatch | Skipped |
| `entryClass` not found / no `FeatureModule` | Skipped |
| `manifest.id` ≠ `module.manifest.id` | Skipped |
| Writable DEX on SD card | Auto-staged to app private storage (handled by host) |

Diagnostics appear in the Modules screen snackbar and logcat tag `CoffeeModuleLoader`.

---

## 9. Home screen widget API

Android widgets must be declared in the **host APK**. Coffee ships one generic **Coffee Module** widget; modules supply **data and refresh logic**.

### 9.1 Interfaces

```kotlin
/** Implemented by FeatureModule */
interface ModuleWidgetCapable {
    fun createWidgetContributor(context: Context): ModuleWidgetContributor
}

interface ModuleWidgetContributor {
    val moduleId: String
    suspend fun refreshWidget(context: Context): ModuleWidgetSnapshot
}
```

When a loaded module implements `ModuleWidgetCapable`, the host wraps it so widget infrastructure can find the contributor.

### 9.2 Snapshot model

```kotlin
@Serializable
data class ModuleWidgetSnapshot(
    val moduleId: String,
    val title: String,
    val headline: String,
    val subtitle: String = "",
    val detailLines: List<String> = emptyList(),
    val updatedAt: Long = 0L,
    val error: String? = null,
)
```

### 9.3 Persistence

`ModuleWidgetPersistence` (host + module-api, Android):

| Method | Purpose |
|--------|---------|
| `save(context, snapshot)` | Store snapshot; broadcast widget update |
| `saveError(context, moduleId, message)` | Store error state for widget UI |
| `load(context, moduleId)` | Read snapshot or error for Glance renderer |
| `notifyUpdate(context, moduleId)` | Send `com.coffee.app.UPDATE_MODULE_WIDGET` |

Modules should call `save` / `saveError` after fetching data (see Safexpress screen + widget contributor).

### 9.4 User flow

1. Export & push widget-capable module (e.g. `safexpress-tracker`)
2. Modules → Reload
3. Long-press launcher → Widgets → **Coffee Module**
4. Pick module in configure activity
5. Widget refreshes via `ModuleWidgetRefreshWorker` / manual refresh

Reference implementation:

- `SafexpressModule` — implements `ModuleWidgetCapable`
- `SafexpressWidgetContributor.kt` — `refreshWidget()` + snapshot mapping

---

## 10. Classloading rules

1. **Parent classloader:** Host app classloader (`context.classLoader`).
2. **Staging:** DEX copied from `/sdcard/` to `filesDir/installed_modules/<id>/module.dex` and marked read-only (Android security requirement).
3. **Optimization dir:** `codeCacheDir/modules/<id>/`.
4. **Single entry point:** Class named in `manifest.json` → `entryClass`.
5. **No duplicate API classes:** Never include `com.coffee.app.module.*` from module-api in your DEX.

### Compose in dynamic modules

Compose compiler runs on your module at build time. At runtime, Compose runtime classes come from the host. Match Compose/compiler versions with the host (`composeApp` / BOM) to avoid subtle binary incompatibility.

---

## 11. Host integration

How the host uses your module (for debugging):

| Component | Role |
|-----------|------|
| `ModuleManager` | Builds `ModuleRegistry` from built-ins + `AndroidModuleLoader.loadAll()` |
| `CoffeeScaffold` / `CoffeeNav` | Tab nav + module overlay stack |
| `ModulesScreen` | Catalog, reload, storage permission UX |
| `ModuleWidgetRegistry` | Discovers `ModuleWidgetCapable` modules for widget picker |
| `CoffeeModuleWidget` (Glance) | Renders `ModuleWidgetSnapshot` |

Built-in modules implement the same `FeatureModule` interface—they are not special-cased in the contract, only in packaging.

---

## 12. Built-in vs dynamic modules

| | Built-in | Dynamic |
|---|----------|---------|
| Location | `composeApp/.../features/*` | `/sdcard/coffee_modules/` |
| Loading | Compiled into APK | `DexClassLoader` |
| Update | Requires APK rebuild | Push new `module.dex` + Reload |
| IDs | `diary`, `todo`, `reading`, `quotes` | Any unused id |
| Widget | Possible (in APK) | Via `ModuleWidgetCapable` |

Reserved built-in ids (do not use for dynamic modules): `diary`, `todo`, `reading`, `quotes`.

---

## 13. Troubleshooting

| Problem | Likely cause | Fix |
|---------|--------------|-----|
| Module not listed after reload | No storage permission | Settings → All files access for Coffee |
| `apiVersion != 1` | Old bundle / new host | Re-export with current `MODULE_API_VERSION` |
| `does not implement FeatureModule` | Wrong entry class in JSON | Fix `entryClass` FQCN |
| `ClassNotFoundException` at runtime | Bundled host-only class incorrectly | Use `compileOnly` for shared deps |
| Blank / crash on open | Compose version skew | Align Compose BOM with host |
| Widget empty | Module not loaded or no snapshot | Reload module; open module once to populate |
| Network fails in module | Permission / missing Ktor in host | Host must declare `INTERNET`; use `compileOnly` Ktor |

Logcat: filter `CoffeeModuleLoader`.

---

## 14. Checklist: new module

- [ ] Create `modules/<name>/` Android library subproject
- [ ] `compileOnly(project(":module-api"))` + Compose `compileOnly`
- [ ] Class implements `FeatureModule` with public no-arg constructor
- [ ] `manifest.id` unique, matches `registerCoffeeModuleExport` id
- [ ] Implement `Screen()` with Compose Material3
- [ ] (Optional) `HomeGlance(onOpen)`
- [ ] (Optional) `ModuleWidgetCapable` + contributor + `ModuleWidgetPersistence`
- [ ] Register export: `registerCoffeeModuleExport("id", "FQCN")`
- [ ] Run `./gradlew :modules:<name>:exportCoffeeModule`
- [ ] `adb push dist/modules/<id> /sdcard/coffee_modules/`
- [ ] Coffee → Modules → Reload
- [ ] Verify open, glance (if any), widget (if any)

---

## 15. Future (not implemented yet)

[docs/PLAN.md](../docs/PLAN.md) describes a richer model that is **not** in the current `module-api`:

- `ModuleHost` capability object (`http()`, `secret()`, `schedule()`, namespaced storage)
- Declarative permission manifest
- Config schema → auto-generated settings UI
- Desktop `URLClassLoader` loading
- Background jobs as first-class API

Today's API is intentionally minimal: **`FeatureModule` + optional widget interfaces**. Design new modules against what exists in `module-api/src/`, not the future `Module` interface in docs/PLAN.md.

When `ModuleHost` lands, expect a new `MODULE_API_VERSION` and migration notes here.

---

## Quick reference: file map

```
module-api/
  src/commonMain/kotlin/com/coffee/app/module/
    Module.kt                 FeatureModule, ModuleManifest, MODULE_API_VERSION
    ModuleInstallManifest.kt  manifest.json schema
    ModuleRegistry.kt         Host registry
    ModuleWidgetSnapshot.kt   Widget payload
  src/androidMain/kotlin/com/coffee/app/module/
    ModuleWidgetCapable.kt    Widget contributor interfaces
    ModuleWidgetPersistence.kt SharedPreferences + broadcast

gradle/coffee-module-export.gradle   exportCoffeeModule task

modules/sample-greeting/             Minimal dynamic module
modules/safexpress-tracker/          Network + widget example

composeApp/.../AndroidModuleLoader.kt   DEX loader
```

---

## Related commands

```bash
# Export
./gradlew :modules:my-module:exportCoffeeModule

# Install
adb push dist/modules/my-module /sdcard/coffee_modules/

# Logs
adb logcat -s CoffeeModuleLoader
```
