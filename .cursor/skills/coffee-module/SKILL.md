---
name: coffee-module
description: >-
  Author, export, and debug Coffee dynamic modules (FeatureModule, Android DEX
  sideloading, desktop JVM sideloading, home screen widgets). Use when creating
  or modifying modules under modules/, exportCoffeeModule, exportCoffeeModuleJvm,
  module.dex, module.jar, manifest.json, ModuleWidgetCapable, KMP modules, or
  dynamic module loading in the Coffee Android or desktop app.
---

# Coffee dynamic modules

Canonical copy: `.cursor/skills/coffee-module/SKILL.md` in the Coffee repo. Also read [AGENTS.md](../../AGENTS.md) and [MODULES.md](../../MODULES.md).

## Read first

- Full contract: `module-api/MODULE_API.md`
- Install paths: `MODULES.md`

## Platforms

| Platform | Bundle | Export task | Output path | Install |
|----------|--------|-------------|-------------|---------|
| **Android** | `module.dex` + `manifest.json` | `exportCoffeeModule` | `dist/modules/<id>/` | `adb push … /sdcard/coffee_modules/` |
| **Desktop** | `module.jar` + `manifest.json` | `exportCoffeeModuleJvm` | `dist/modules/<id>-desktop/` | Import in app or copy to `~/.coffee/coffee_modules/<id>/` |

Same `FeatureModule` contract on both. Entry class may differ per platform (e.g. `PitSportModule` vs `StreamedDesktopModule`).

## Hard rules

1. **`compileOnly(project(":module-api"))`** — never bundle `module-api` into exports.
2. Compose, Ktor, coroutines already in `composeApp` → **`compileOnly`** in modules.
3. **`manifest.id`** must match export registration id and folder name.
4. **Public no-arg constructor** on entry class.
5. **Reserved ids:** `diary`, `todo`, `reading`, `quotes`.
6. **`MODULE_API_VERSION`** (currently `1`) — bump only on breaking changes; re-export all modules.
7. **Do not** add dynamic modules as `composeApp` `implementation` dependencies — sideload only.
8. **Marketplace** deploys `module.dex` only; desktop store install fails without `module.jar`.

## Android-only module workflow

```
- [ ] include(":modules:<name>") in settings.gradle.kts
- [ ] Copy modules/sample-greeting/build.gradle.kts
- [ ] Implement FeatureModule (+ ModuleWidgetCapable optional)
- [ ] registerCoffeeModuleExport("id", "FQCN")
- [ ] ./gradlew :modules:<name>:exportCoffeeModule
- [ ] adb push dist/modules/<id> /sdcard/coffee_modules/
- [ ] Coffee → Modules → Reload
```

## KMP module (Android + desktop)

Copy `modules/pitsport/build.gradle.kts`.

```
- [ ] commonMain — shared logic; compileOnly deps
- [ ] androidMain / desktopMain — platform entry classes + actuals
- [ ] registerCoffeeModuleExport + registerCoffeeModuleJvmExport
- [ ] ./gradlew :modules:<name>:exportCoffeeModule :modules:<name>:exportCoffeeModuleJvm
- [ ] Android: adb push dist/modules/<id>/
- [ ] Desktop: Import dist/modules/<id>-desktop/ in Coffee → Modules
```

## Minimal module skeleton

```kotlin
class MyModule : FeatureModule {
    override val manifest = ModuleManifest(
        id = "my-module",
        title = "My Module",
        tagline = "Short description",
        icon = Icons.Rounded.Star,
        accent = ModuleAccent.HONEY,
        source = ModuleSource.DYNAMIC,
    )

    @Composable
    override fun Screen() { /* Material3 UI */ }
}
```

Gradle export (end of `build.gradle.kts`):

```kotlin
apply(from = rootProject.file("gradle/coffee-module-export.gradle"))
(extra["registerCoffeeModuleExport"] as groovy.lang.Closure<*>).call(
    "my-module",
    "com.coffee.modules.mymodule.MyModule",
)

apply(from = rootProject.file("gradle/coffee-module-export-jvm.gradle"))
(extra["registerCoffeeModuleJvmExport"] as groovy.lang.Closure<*>).call(
    "my-module",
    "com.coffee.modules.mymodule.MyDesktopModule",
    mapOf("title" to "My Module", "tagline" to "…", "accent" to "HONEY", "version" to "1.0.0"),
)
```

## Widgets (Android only)

1. Implement `ModuleWidgetCapable` + `ModuleWidgetContributor`.
2. `refreshWidget()` → `ModuleWidgetPersistence.save()`.
3. References: `modules/safexpress-tracker/`, `modules/pitsport/`.

## Network / storage

`ModuleHost` is minimal: only a native file/folder picker via `LocalModuleHost.current` (`pickFile(extensions)`, `pickFolder()`, returning a `PickedDocument` with `readBytes()`/`readText()`). For networking and persistence, modules use platform APIs (`LocalContext`, `java.util.prefs`, etc.) and `compileOnly` host classpath libs.

## Verify

```bash
# Android
./gradlew :modules:<name>:exportCoffeeModule
adb push dist/modules/<id> /sdcard/coffee_modules/

# Desktop
./gradlew :modules:<name>:exportCoffeeModuleJvm
# Coffee → Modules → Import module → dist/modules/<id>-desktop/
```

## Common failures

| Symptom | Fix |
|---------|-----|
| Not listed after reload (Android) | All files access; check `/sdcard/coffee_modules/<id>/` |
| Not listed after import (desktop) | Folder needs `module.jar` + `manifest.json` in `~/.coffee/coffee_modules/<id>/` |
| Store install fails on desktop | Expected — import JAR manually |
| `apiVersion != 1` | Re-export with current host |
| `ClassNotFoundException` | Shared lib not in host or wrongly bundled in DEX/JAR |
| Import dialog missing (Hyprland) | Rebuild desktop app; uses parented Swing folder picker |

## Reference implementations

| Module | Path | Shows |
|--------|------|-------|
| Minimal | `modules/sample-greeting/` | FeatureModule + DEX export |
| Widget + network | `modules/safexpress-tracker/` | Ktor, Glance widget |
| KMP + desktop | `modules/pitsport/` | Dual export, SportsStream UI, streaming tools in `tools/streamed-*` |

**Naming:** module id `pitsport`, display title **SportsStream**.

## Key source files

| File | Purpose |
|------|---------|
| `module-api/.../Module.kt` | `FeatureModule`, `MODULE_API_VERSION` |
| `gradle/coffee-module-export.gradle` | DEX export |
| `gradle/coffee-module-export-jvm.gradle` | JAR export |
| `composeApp/.../AndroidModuleLoader.kt` | DexClassLoader |
| `composeApp/.../DesktopModuleLoader.kt` | URLClassLoader |
| `composeApp/.../DesktopModuleManager.kt` | Built-in + dynamic registry |
| `composeApp/.../DesktopSystemFilePicker.kt` | Desktop import file picker |
