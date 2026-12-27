> **Historical plan — partially implemented.** For the current architecture see [README.md](../README.md) and [AGENTS.md](../AGENTS.md). Sync uses self-hosted Ktor/Postgres (`sync-server/`), not Supabase. Code lives in monolithic `composeApp/`, not split subprojects.

# Coffee — Master App Plan

A personal "master app" with native interfaces for **Android** and **Linux** (Windows later). It bundles a set of built-in life-management features and, more importantly, a **highly customizable module system** that can host arbitrary mini-apps (admin panels, a Telegram bot manager, a VM status tracker, etc.).

---

## 1. Vision

A single, native, fast home for the things I use daily, plus a plug-in platform where I can drop in new "modules" without rebuilding the whole app.

### Built-in features (themselves modules)
- **Diary / journaling** — daily entries, Markdown/rich text, tags, mood, search, encryption-at-rest.
- **Todo list** — tasks, due dates, recurring, reminders.
- **Reading list** — books, links, articles; metadata fetch for links; status (to-read / reading / done); notes.
- **Daily quotes** — rotating quotes with **home-screen/desktop widgets**.
- **Modules** — the extensible section: admin panels, Telegram bot manager, VM status tracker, "anything".

### Guiding principle: *everything is a module*
The built-in features use the **exact same contract** as custom modules. Nothing is special-cased. This keeps the platform consistent and dogfooded — if the built-ins work through the module API, the module API is proven.

---

## 2. Core architecture

The app is three things:
1. **Shell** — navigation, layout, theming, auth, sync, settings.
2. **Module host / registry** — discovers, loads, mounts, and sandboxes modules.
3. **Modules** — some shipped by me, some added later.

```
┌─────────────────────────────────────────────┐
│  Shell (nav, theme, settings, module host)   │
├─────────────────────────────────────────────┤
│  Module Registry  │  Permission / sandbox     │
├─────────────────────────────────────────────┤
│  Built-in modules │ Custom modules            │
│  diary, todo,     │ admin-panel, telegram-bot,│
│  reading, quotes  │ vm-tracker, ...           │
├─────────────────────────────────────────────┤
│  Core services: Auth, Sync, Storage, Secrets, │
│                 Scheduler, Notifications, HTTP │
├─────────────────────────────────────────────┤
│  Local DB (SQLDelight) + Sync backend         │
└─────────────────────────────────────────────┘
```

---

## 3. Chosen stack

**Kotlin + Compose Multiplatform.**

- **Android:** Jetpack Compose — Android's native UI toolkit (best possible native feel), plus **Jetpack Glance** for home-screen widgets.
- **Linux / Windows (later):** Compose for Desktop (JVM + Skia), packaged with a bundled JRE.
- **Modules:** real Kotlin/Compose code, **dynamically loaded at runtime** (no app rebuild).

### Why this stack
- One Kotlin codebase for UI + logic across Android and desktop.
- Modules are plain Kotlin/Compose → fully native, fast, **no UI bridging / no translation layer**.
- The JVM/Dex runtime makes **dynamic module loading** natural.
- Rich shared ecosystem: Ktor, SQLDelight, kotlinx.serialization, coroutines.

### Trade-off accepted
- Desktop runs on the JVM → heavier startup/memory than Flutter/Tauri; Compose Desktop is less battle-tested than Compose Android. Mitigated by bundling a trimmed JRE (jpackage/Conveyor) and the fact that this is a long-running personal daily-driver (cold-start paid once).

### Stacks considered and rejected
- **Flutter** — great speed, but AOT blocks runtime loading of new compiled modules.
- **Tauri / web** — best dynamic story but webview feel, not native.
- **Avalonia (.NET)** — good, but weaker Android path.
- **React Native + Qt** — two unrelated ecosystems; does **not** solve module portability (would still need a common runtime embedded in both).
- **WASM modules + native shells** — most portable & sandboxed, but heavier; abandoned once we accepted Kotlin modules with two compiled ports.

---

## 4. The module system

### 4.1 "Two ports", one source
Modules are written once in Kotlin and compiled to **two artifacts**, because dynamic loading differs by platform:

- **Desktop (JVM):** load a `.jar` at runtime via `URLClassLoader`.
- **Android:** load a `.dex`/`.apk` at runtime via `DexClassLoader` (JVM can't load raw `.jar` bytecode).

Same Kotlin source → JAR (desktop) + DEX (Android). Platform-specific edges (e.g., Android widget vs. desktop tray) use `expect`/`actual`. So: **shared module logic + thin platform edges**, not two rewrites.

> ⚠️ On Android, dynamically loading executable code is restricted by Google Play policy. Fine for a **personal, sideloaded** app. Shipping third-party modules via Play Store would be a policy/security problem.

### 4.2 The contract

```kotlin
interface Module {
    val manifest: ModuleManifest
    @Composable fun Content(host: ModuleHost, route: String)
    fun widgets(): List<WidgetSpec> = emptyList()
    fun backgroundJobs(): List<BackgroundJob> = emptyList()
    suspend fun onEvent(event: HostEvent) {}
}

data class ModuleManifest(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int,                 // must match module-api version
    val permissions: Set<Permission>,    // Network(host), Secret(name), Notify, Schedule, Storage
    val configSchema: ConfigSchema       // host auto-renders the settings UI
)
```

The host hands each module a **capability object** — modules never touch platform APIs directly:

```kotlin
interface ModuleHost {
    val store: KeyValueStore                          // per-module namespaced storage
    val db: ModuleDatabase                            // per-module DB scope
    suspend fun http(req: HttpRequest): HttpResponse  // gated by Network permission
    suspend fun secret(name: String): String?         // gated by Secret permission
    fun notify(title: String, body: String)
    fun schedule(jobId: String, cron: String)         // VM polling, bot loops
    val log: Logger
}
```

Because modules are Compose, `Content()` is ordinary Compose — lists, forms, dashboards, animations — native and fast on both platforms.

### 4.3 Loading (`expect`/`actual`)

```kotlin
// module-host/commonMain
expect class ModuleLoader {
    fun load(artifactPath: String): Module
}

// androidMain  → DexClassLoader(apkPath, optimizedDir, null, parent)
// desktopMain  → URLClassLoader(arrayOf(jar.toURI().toURL()), parent)
```

Flow: load artifact → find entry class (manifest-declared or via `ServiceLoader`) → validate `apiVersion` + permissions → mount. A module dropped into a known folder appears with **no recompile**.

### 4.4 Permission / sandbox model
- Capability-based: a module only gets the host functions its manifest declares (specific network hosts, named secrets, notifications, scheduling, storage scope).
- **Honest limitation:** JVM/Dex classloading isolates *names, not privileges*. Loaded code runs with the app's full permissions; the permission model is **cooperative**, not a hard sandbox like WASM.
  - Fine for **modules I write**.
  - For **untrusted third-party modules**, would need a stronger boundary later (separate process + IPC, or a WASM module type for untrusted code).

### 4.5 Design principles
1. Capability-based permissions (explicit grants).
2. Per-module isolated storage (namespaced DB/KV + own secrets entry).
3. Host-provided services only (no direct platform access from modules).
4. Config-schema → auto-generated settings UI.
5. Background jobs are first-class (VM polling, bot loops).

---

## 5. Project structure (single Compose Multiplatform project)

```
coffee/
├── core/                  # KMP: domain models, sync, DB, utils (no UI)
├── module-api/            # KMP: Module contract + Host interfaces (the stable ABI)
├── module-host/           # KMP: registry, loader (expect/actual), permission engine
│   ├── androidMain/       #   DexClassLoader-based loader
│   └── desktopMain/       #   URLClassLoader-based loader
├── ui-kit/                # Compose: design system, nav, dashboard, widgets
├── shell-android/         # Android app (Activity, Glance widgets, WorkManager)
├── shell-desktop/         # Desktop app (window, tray, jpackage/Conveyor)
└── modules/
    ├── todo/              # built-in module (KMP) → builds jar + dex
    ├── diary/
    ├── reading/
    ├── quotes/
    └── ...                # custom: vm-tracker, telegram-bot, admin-panel
```

`module-api` is the crown jewel: a tiny, **versioned** artifact that both shells and every module depend on. Keep it stable → modules load everywhere.

> Decision: **single Compose Multiplatform project** (shared `core`/`module-api`, specialized shells) preferred over two fully separate Compose apps, to minimize duplication.

---

## 6. Data & sync

- **Offline-first**: local DB (SQLDelight) is the source of truth on each device.
- **Sync backend**: **Supabase** (Postgres + auth + realtime) for v1; can self-host later. Alternative: self-hosted Ktor/Go + Postgres, or CouchDB-style replication.
- **Sync model**: per-record `updated_at` + soft deletes for v1; revisit CRDTs only if cross-device editing conflicts become real (e.g., diary).
- **Secrets** (bot tokens, admin creds, VM keys): **never** in the synced DB as plaintext. Use platform secure storage (Android Keystore / Linux Secret Service / libsecret); only sync encrypted blobs.

---

## 7. Feature notes

- **Diary** — Markdown/rich text, daily entries, tags, mood, search, optional encryption-at-rest.
- **Todo** — tasks, due dates, recurring, reminders via notification service.
- **Reading list** — typed items (book/link/article), Open Graph metadata fetch, status, notes.
- **Quotes + widgets** — quotes module exposes a `WidgetSpec`; Android home widget via Glance; desktop "widget" via tray/panel/dashboard card; daily rotation via scheduler.
- **Custom modules** — admin panel (native forms/webview → API), Telegram bot manager (Bot API via `host.http()` + stored token), VM tracker (periodic poll via SSH/HTTP/Prometheus + status cards + alerts).

---

## 8. Widgets subsystem

- A `WidgetSpec` declares size, refresh cadence, and a render function.
- **In-app dashboard** (widget grid) works on both platforms — build this first.
- Map to **native OS widgets** where available: Android home screen via **Glance**; Linux via tray/panel or a small always-on window. Add OS-level widgets after the in-app dashboard.

---

## 9. Library choices

| Concern | Library | Notes |
|---|---|---|
| UI | Compose Multiplatform | Android native + desktop (Skia) |
| Local DB | SQLDelight | KMP, typed SQL, per-module schemas |
| Networking | Ktor client | KMP HTTP for `host.http()` |
| Serialization | kotlinx.serialization | manifests, config, sync payloads |
| DI | Koin or kotlin-inject | wire host services |
| Settings/prefs | multiplatform-settings / DataStore | |
| Background jobs | WorkManager (Android) + coroutine/Quartz-style scheduler (desktop) | behind one `schedule()` API |
| Secure storage | Android Keystore + libsecret/Secret Service | behind `secret()` |
| Desktop packaging | jpackage or Conveyor | `.deb`/`.AppImage`/`.msi`, bundled JRE |
| Widgets | Jetpack Glance + in-app dashboard | |
| Sync backend | Supabase (or self-hosted) + SQLDelight cache | offline-first |

---

## 10. Roadmap

1. **`module-api` + `module-host`** — lock the contract; get dynamic loading working on **both** platforms with a trivial "hello" module. *(Riskiest/most important — prove first.)*
2. **Shell skeleton** — nav, theme, dashboard, settings, module list (Compose MP).
3. **Todo as first real module** — UI + storage + notifications end to end, both ports.
4. **Sync layer** — Supabase + local cache; Todo syncs phone ↔ desktop.
5. **Diary + Reading list** modules.
6. **Quotes module + widget subsystem** + first Glance home-screen widget.
7. **Background-job service** → build **VM tracker** and **Telegram bot manager** as first power modules.
8. **Hardening** — secrets vault, per-module permission UI, diary encryption, module versioning/compat checks.

**Critical path = step 1.** If dynamic load + the `Module`/`ModuleHost` contract works cleanly across `DexClassLoader` and `URLClassLoader`, everything else is ordinary app building.

---

## 11. Open decisions / risks

- **Dynamic-loading security** — cooperative permissions only; add a hard boundary (process isolation / WASM) if/when untrusted modules are needed.
- **Android dynamic-code policy** — keep app sideloaded/personal, or rethink distribution for Play Store.
- **Sync conflict strategy** — start simple (`updated_at`), escalate to CRDTs only if needed.
- **Self-hosted vs Supabase** — start managed, keep the option to self-host.
