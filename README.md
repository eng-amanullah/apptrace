# AppTrace Android

[![JitPack](https://jitpack.io/v/AmanTheFlame/apptrace.svg)](https://jitpack.io/#AmanTheFlame/apptrace)
[![Platform](https://img.shields.io/badge/platform-Android-3DDC84.svg)](https://developer.android.com)
[![API](https://img.shields.io/badge/minSdk-24%2B-blue.svg)](https://android-arsenal.com/api?level=24)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/jetpack/compose)

**AppTrace** is a modern, **debug-only on-device Android inspector** built with Kotlin + Jetpack Compose. Think of it as an all-in-one replacement for Chucker + LeakCanary + on-device analytics/lifecycle/tools debugging — with **zero host-app code required** and **0 bytes in release builds**.

> **Looking for Flutter?** See [apptrace_flutter on pub.dev](https://pub.dev/packages/apptrace_flutter) ([GitHub](https://github.com/AmanTheFlame/apptrace-flutter)).

---

## Table of Contents

- [Why AppTrace?](#why-apptrace)
- [Features](#features)
- [Getting Started](#getting-started)
  - [Plugin & Dependency Setup](#plugin--dependency-setup)
  - [Method 1 (Recommended): Version Catalog (`libs.versions.toml`)](#method-1-recommended-version-catalog-libsversionstoml)
  - [Method 2: Direct / Legacy Plugin DSL (`id(...) version "..."`)](#method-2-direct--legacy-plugin-dsl-id-version-)
  - [Option 1: Zero Bytes in Release (Debug-Only)](#option-1-zero-bytes-in-release-debug-only)
  - [Option 2: Direct `AppTrace.*` Calls in `src/main/`](#option-2-direct-apptrace-calls-in-srcmain)
- [Zero-Host-Code Auto-Instrumentation](#zero-host-code-auto-instrumentation)
  - [Auto-Captured Analytics SDKs](#auto-captured-analytics-sdks)
- [Device Studio](#device-studio)
- [Configuration & Behavior Matrix](#configuration--behavior-matrix)
- [Privacy, Encryption & Release Safety](#privacy-encryption--release-safety)
- [Public API Cheatsheet](#public-api-cheatsheet)
- [Optional Tools Hooks](#optional-tools-hooks)
- [Module Architecture](#module-architecture)
- [Requirements](#requirements)
- [Libraries & Acknowledgements](#libraries--acknowledgements)
- [Build & Verify](#build--verify)

---

## Why AppTrace?

| Capability | AppTrace | Typical HTTP Inspector |
|---|---|---|
| OkHttp / Retrofit / Coil HTTP inspection | Zero-code plugin **or** interceptor | Manual interceptor |
| Analytics events (Firebase, Mixpanel, Amplitude, Segment, AppsFlyer, CleverTap, Braze, MoEngage) | **Auto-captured** (10 SDKs) | Not included |
| Crashes & ANRs with stack trace + live threads | **Built-in** | Not included |
| API Mocking (method/path, status, delay, JSON) | **Built-in** | Not included |
| Replay & Edit any captured request | **Built-in** | Usually limited |
| Network throttling (`4G`, `Slow 3G`, `3s Lag`, `500`, `Offline`) | **Built-in** | Not included |
| Room / SQLite & SharedPreferences browser | **Built-in** | Separate tool |
| Logcat, Memory Leaks, FPS/Heap Profiler | **Built-in** | Separate tools |
| Activity + Fragment + Compose Screens & Recompositions | **Built-in** | Not included |
| Background Jobs (JobScheduler + WorkManager auto-discovery + logs) | **Built-in** | Not included |
| OS Floating Bubble with API / Event / Crash badges | **Built-in** | Notification only |
| Release APK size (Option 1) | **0 bytes** | Small no-op |

---

## Features

### Activity Feed
- Unified timeline for **HTTP**, **Crashes**, **ANRs**, and **Events** with slideable tabs.
- **Conditional source filter chips** in **Events** (appears automatically when 2+ sources exist, e.g., `Firebase Analytics`, `Mixpanel`, `Amplitude`).
- **HTTP method filter chips** (`ALL`, `GET`, `POST`, `PUT`, `DELETE`, `PATCH`, etc.) with live counts.
- **Per-category expandable grouping** controlled individually from **Settings → Grouping** (only groups when 2+ items match; single items always stay flat):
  - API Endpoints (`METHOD + normalized path`), Events, Crashes, ANRs, Mock Rules (ON by default), Lifecycle Screens, Compose Recompositions, Memory Leaks, Logcat.
- Live search, compact density mode, multi-select delete, and dual Jump-to-Top / Jump-to-Bottom controls.
- Consistent iconography: lightning bolt (`⚡`) for Events and bug (`bug_report`) for Crashes / ANRs.

### Network Detail, Replay & Export
- Lazy disk-backed body storage (split metadata vs. payload) for smooth scrolling on multi-MB JSON.
- Collapsible **JSON Tree viewer** with automatic background pagination, live search highlighting, and opt-in long-press copy.
- **Replay & Edit Request** tab with editable method, URL, headers, and body (safe handling for large >32 KB payloads).
- **Direct topbar Share & Copy** as formatted text, **cURL**, `.txt`, or **`.har`** (Chrome DevTools / Charles).
- Optional **Redact Sensitive Headers** toggle in Settings (`Authorization`, `Cookie`, API keys, etc.).
- Inline `CACHED` badge for `Cache-Control: max-age` responses.

### Smart Event, Crash & ANR Detail
- **Dynamic tabs:** `CRASH` & `ANR` show `Summary`, `Stack Trace` (`All Frames` / `App Only`), and `Threads`; normal `EVENT` items hide irrelevant tabs and show **only `Summary`**.
- **Automatic payload formatting:** valid JSON opens in the collapsible **JSON Tree viewer**; Android `Bundle[{...}]` and `key=value` payloads render as clean **Properties** rows; plain text renders in monospace.

### API Mock Engine
- Match by HTTP method & path pattern, override status code, delay (`ms`), headers, and JSON response body.
- Grouped by endpoint by default (toggleable in Settings).
- Prefill rules directly from any captured network response, import payload from file, or generate Success / Failed / Error templates.
- Conflict detection bottom sheet when multiple active rules match the same endpoint.

### Database & SharedPreferences Inspector
- Auto-discovers local SQLite / Room databases and `SharedPreferences` files with zero setup.
- Expandable row accordion, search across columns/keys/values, type badges, and clear-table actions with confirmation sheets.

### Persistent Notification & OS Floating Bubble
- Live **notification shade summary** (stays in tray when tapped on individual items).
- **OS Floating Bubble** with crisp vector badges:
  - **Left-center (Amber `⚡`):** live Event count
  - **Top-right (Blue `↕`):** live API call count
  - **Bottom-right (Red `bug_report`):** live Crash / ANR / Leak count
- Two-line endpoint peek flyout (dark-mode aware colors).
- Optional **Auto-close bubble on app close** toggle in Settings (OFF by default so you can inspect crashes right after the app dies).

### Appearance & Security
- Light / Dark / System theme, English + বাংলা localization, and high-contrast disabled button colors in dark mode.
- **Biometric Lock** with configurable grace period (`30s` / `2m` / `5m`).
- Automatic **log retention pruning** and one-tap **Clear Feed** confirmation (with *"Don't ask again"* option).

---

## Getting Started

AppTrace **auto-initializes** in debug builds — no `Application.onCreate()` setup required.

> **Latest Version:** Check the badge above or see [GitHub Releases](https://github.com/AmanTheFlame/apptrace-android/releases) / [JitPack](https://jitpack.io/#AmanTheFlame/apptrace) for the latest version tag.

### Plugin & Dependency Setup

Add JitPack to your project's **`settings.gradle.kts`** under `pluginManagement` and `dependencyResolutionManagement`:

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://jitpack.io") } // Required for com.apptrace.compose-tracker plugin
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.apptrace.compose-tracker") {
                useModule("com.github.AmanTheFlame.apptrace:compose-gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") } // Required for AppTrace libraries
    }
}
```

---

### Method 1 (Recommended): Version Catalog (`libs.versions.toml`)

> ⚠️ **Important:** Place plugin declarations under the **`[plugins]`** section and library declarations under **`[libraries]`**. Putting `{ id = ... }` under `[libraries]` causes Gradle to fail with *"Invalid catalog definition... expected group/name but found key id"*.

**1. `gradle/libs.versions.toml`:**

```toml
[versions]
apptrace = "0.0.4"

# MUST be under [plugins] section (uses 'id')
[plugins]
apptrace-compose = { id = "com.apptrace.compose-tracker", version.ref = "apptrace" }

# MUST be under [libraries] section (uses 'group' and 'name')
[libraries]
apptrace-debug = { group = "com.github.AmanTheFlame.apptrace", name = "apptrace", version.ref = "apptrace" }
apptrace-noop = { group = "com.github.AmanTheFlame.apptrace", name = "apptrace-no-op", version.ref = "apptrace" }
```

**2. `app/build.gradle.kts`:**

```kotlin
plugins {
    // Apply using Version Catalog alias
    alias(libs.plugins.apptrace.compose)
    // Or alias(libs.plugins.apptrace.compose.tracker) depending on your TOML key name
}

dependencies {
    debugImplementation(libs.apptrace.debug)
    releaseImplementation(libs.apptrace.noop)
}
```

---

### Method 2: Direct / Legacy Plugin DSL (`id(...) version "..."`)

If you don't use a version catalog, apply the plugin directly in **`app/build.gradle.kts`**:

```kotlin
plugins {
    id("com.apptrace.compose-tracker") version "0.0.4"
}

dependencies {
    debugImplementation("com.github.AmanTheFlame.apptrace:apptrace:0.0.4")
    releaseImplementation("com.github.AmanTheFlame.apptrace:apptrace-no-op:0.0.4")
}
```

---

### Option 1: Zero Bytes in Release (Debug-Only)

Add **only** `debugImplementation` + the debug-only Gradle plugin. **Nothing** is added to your release APK — **0 bytes, 0 dependencies, 0 lines of Kotlin in `src/main/`**.

> **Rule for Option 1:** Do not call `AppTrace.*` directly inside `src/main/`. Everything (HTTP, 10 analytics SDKs, crashes, ANRs, Logcat, Leaks, Profiler, Screens, Compose, DB/Prefs, JobScheduler/WorkManager, Notification & Bubble) works automatically in debug builds. Put any custom calls inside `src/debug/` — or use Option 2 below.

---

### Option 2: Direct `AppTrace.*` Calls in `src/main/`

If you want to call `AppTrace.logEvent(...)`, `AppTrace.addMockRule(...)`, `AppTrace.Overlay { ... }`, etc. inside `src/main/` without `src/debug/` source sets, pair `debugImplementation` with `releaseImplementation(apptrace-no-op)` so all calls become empty 1-line no-op stubs in release builds.

And attach the interceptor manually if you aren't using the Gradle plugin:

```kotlin
val client = OkHttpClient.Builder()
    .addInterceptor(AppTrace.okhttpInterceptor())
    .build()
```

---

## Zero-Host-Code Auto-Instrumentation

Applying `alias(libs.plugins.apptrace.compose)` or `id("com.apptrace.compose-tracker")` **once** in `:app/build.gradle.kts` instruments **debug builds only** (`InstrumentationScope.ALL`, covering `:app` and all `:feature:*` modules) with **zero changes to release APKs**:

- **Automatic OkHttp capture:** instruments `okhttp3.OkHttpClient$Builder.build()` so every client in the process (host app, Retrofit, Coil, Apollo, third-party SDKs) attaches `AppTrace.okhttpInterceptor()` automatically — with a stack-only duplicate guard so adding it manually never double-logs.
- **Automatic Analytics event capture:** captures events from **10 popular Android analytics SDKs** below.
- **Automatic Compose & Screen tracking:** instruments `@Composable` functions (skipping `@Preview` and synthetic helpers) and automatically records `SCR` transitions in the unified **Screens** tab.

### Auto-Captured Analytics SDKs

| Analytics SDK | Hooked Method | Source Label |
|---|---|---|
| **Firebase Analytics** | `FirebaseAnalytics.logEvent(String, Bundle)` | `Firebase Analytics` |
| **Mixpanel** | `MixpanelAPI.track(String, JSONObject, boolean)` | `Mixpanel` |
| **Amplitude (Legacy Java)** | `AmplitudeClient.logEventAsync(...)` | `Amplitude` |
| **Amplitude (Kotlin)** | `Amplitude.track(String, Map, EventOptions)` | `Amplitude` |
| **Segment (Java)** | `Analytics.track(String, Properties, Options)` | `Segment` |
| **Segment (Kotlin)** | `Analytics.track(String, JsonObject)` | `Segment` |
| **AppsFlyer** | `AppsFlyerLib` subclass `logEvent(Context, String, Map, AppsFlyerRequestListener)` (v6 & v7) | `AppsFlyer` |
| **CleverTap** | `CleverTapAPI.pushEvent(String, Map)` | `CleverTap` |
| **Braze** | `Braze.logCustomEvent(String, BrazeProperties)` | `Braze` |
| **MoEngage** | `MoEAnalyticsHelper.trackEvent(Context, String, Properties)` (v12–14 & v15+ `MoETask`) | `MoEngage` |

---

## Device Studio

All Device Studio tabs are bundled in `:apptrace` — zero extra dependencies or permissions:

- **Logcat** — live host-app PID logs with OS/OEM/ART noise filtered out and optional tag grouping.
- **Leaks** — destroyed Activity retention warnings with automatic GC sweeps and actionable **💡 How to Fix** guidance cards.
- **Profiler** — live FPS, jank, JVM/native heap, and thread count.
- **Screens** — slideable **Lifecycle** (automatic Activity, Fragment & Compose `ACT`/`FRG`/`SCR` transitions) + **Compose** (recomposition count, rate & stability) with HTTP-style pill filter chips.
- **Tools** — Device & Build Info + Copy Report, Deeplink Launcher with history, App Info / Clear Cache / Restart App, File & Cache Browser (`cacheDir` / `filesDir`), Layout Hierarchy Snapshot, Feature Flag Overrides, **Background Jobs** (JobScheduler & WorkManager auto-discovered with tap-to-open detail sheet, metadata properties & timestamped worker logs), and Shareable Full Bug Snapshot (`.md`).

---

## Configuration & Behavior Matrix

| Area | Default | Option / Location |
|---|---|---|
| Notification runtime prompt (Android 13+) | Disabled by default for host control | `autoRequestNotificationPermission = false` |
| Analytics auto-capture (Firebase, Mixpanel, etc.) | Enabled in debug builds (opt-out supported; payloads redacted) | `analyticsAutoCaptureEnabled = true`, `enabledAnalyticsIntegrations` |
| Captured logs/events/db persistence | Enabled (auto-pruned by retention window; explicit `detachPersistence()` on disable/shutdown) | `persistCapturedData = false` |
| Mock rules persistence | Enabled | `persistMockRules = false` |
| Redact sensitive headers | ON | Settings → Capture & Privacy |
| Auto-close bubble on app close | OFF (stays open to inspect crashes) | Settings → Permissions & Overlay |
| Grouping controls (9 individual toggles) | Mock Rules ON; other 8 OFF | Settings → Grouping (collapsible card) |
| Domain filtering | Auto-detected from captured traffic | `appDomains = setOf(...)` |
| Biometric lock | OFF (`30s` / `2m` / `5m` grace period) | Settings → Security & Biometrics |
| Network simulation | OFF (`4G`, `Slow 3G`, `3s Lag`, `500`, `Offline`) | Settings → Network Simulation |

---

## Privacy, Encryption & Release Safety

- Stores data **only in app-private internal storage** (never external/shared storage).
- Index files (`network_logs.json`, `trace_events.json`, `db_tables.json`, `mock_rules.json`) and lazy HTTP body files (`network_bodies/*.req` / `*.res`) are **encrypted at rest with Android Keystore AES-256-GCM** (random 12-byte IV + 128-bit auth tag per write; zero NDK binary bloat). Fails closed if Keystore encryption fails on an Android runtime to prevent silent unencrypted plaintext disk leakage.
- Disabling persistence explicitly detaches all repositories before deleting files, preventing stale repository references from recreating files on disk.
- Legacy plaintext files upgrade transparently to encrypted storage on the next write.
- Export files live in cache, are capped in size, and auto-clean after 24 hours.
- **Release safety:**
  - **Option 1 (`debugImplementation` + plugin):** literally **0 bytes and 0 dependencies** in release APKs.
  - **Option 2 (`releaseImplementation(apptrace-no-op)`):** no ProGuard/R8 `-keep` rules needed (`okhttp` and `compose.ui` are `compileOnly`). When `isMinifyEnabled = true`, R8 inlines and removes every empty `= Unit` call (~0 KB impact).

---

## Public API Cheatsheet

```kotlin
AppTrace.openInspector(context)
AppTrace.openAsBubble(context)

AppTrace.logEvent(title = "Checkout", subtitle = "Order #1042", meta = "Analytics")
AppTrace.logCrash(throwable)
AppTrace.logAnr(title = "Main Thread Blocked", blockedMs = 5200L)
AppTrace.trackRecomposition(name = "ProductCard", tag = "Home")
AppTrace.watchLeak(target, reason = "View detached")
AppTrace.recordScreen(name = "HomeScreen", event = "RESUMED")

// Register custom crash listener to export crashes to external monitoring services
AppTrace.setOnCrashListener { throwable, event ->
    Log.e("MyApp", "Crash recorded: ${event.title}", throwable)
}

AppTrace.addMockRule(rule)
AppTrace.toggleMockRule(rule.id)
AppTrace.removeMockRule(rule.id)

AppTrace.registerDbTable(table)
AppTrace.refreshDbTables()
AppTrace.clearDbTable(name = "users")

AppTrace.requestNotificationPermission(activity)
AppTrace.refreshNotification()
AppTrace.pruneExpiredLogs()
AppTrace.clearAll()
```

### Custom Crash Listener API

Host applications can register an `AppTraceCrashListener` callback to receive live crash events captured automatically by AppTrace's uncaught exception handler or logged manually via `AppTrace.logCrash()`. This enables forwarding crash details and formatted stack traces to custom backend APIs or external error tracking services:

**Kotlin:**
```kotlin
import com.apptrace.domain.listener.AppTraceCrashListener

// Dynamic runtime registration
AppTrace.setOnCrashListener { throwable, event ->
    // Access structured TraceEvent (event.title, event.subtitle, event.stackTrace, event.timestampMillis)
    CustomCrashReporter.send(throwable = throwable, stackTrace = event.stackTrace)
}

// Or pass via AppTrace.init()
AppTrace.init(
    context = applicationContext,
    onCrashListener = AppTraceCrashListener { throwable, event ->
        // Handle crash event
    }
)
```

**Java:**
```java
AppTrace.INSTANCE.setOnCrashListener((throwable, event) -> {
    System.err.println("Crash captured: " + event.getTitle());
});
```

### Optional Tools Hooks

```kotlin
import com.apptrace.feature.tools.devtools.BackgroundJobRecord
import com.apptrace.feature.tools.devtools.BackgroundJobStatus
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry

// One-line Feature Flags / Remote Config map mirror
FeatureFlagRegistry.registerAll(
    mapOf(
        "new_checkout" to false,
        "banner_text" to "Welcome",
    ),
)
val enabled = FeatureFlagRegistry.getBoolean("new_checkout", fallback = false)
val banner = FeatureFlagRegistry.getString("banner_text", fallback = "")

// Optional custom non-OS jobs (JobScheduler & WorkManager are auto-discovered)
BackgroundJobsRegistry.record(
    BackgroundJobRecord(
        id = "sync_job_1",
        name = "CustomSyncCoroutine",
        status = BackgroundJobStatus.RUNNING,
        source = "Coroutine",
    ),
)
```

---

## Module Architecture

- `:apptrace` — debug SDK facade & auto-init `ContentProvider`
- `:apptrace-no-op` — release API-compatible stub (`compileOnly` OkHttp/Compose)
- `:compose-gradle-plugin` — debug-only ASM instrumentation (OkHttp, 10 analytics SDKs, Compose & Screens)
- `:core:common`, `:core:network`, `:core:service`, `:core:ui` — shared utilities, OkHttp interceptor, notifications/bubble/crash/ANR services, design system & JSON tree viewer
- `:domain`, `:data` — pure domain models/use cases, encrypted storage & repositories
- `:feature` — umbrella module exporting the inspector feature modules
- `:feature:inspector`, `:feature:feed`, `:feature:mock`, `:feature:db`, `:feature:curl`, `:feature:detail`, `:feature:settings`, `:feature:logcat`, `:feature:leaks`, `:feature:profiler`, `:feature:lifecycle`, `:feature:recomposition`, `:feature:tools`
- `:sample` — interactive demo app covering every feature

---

## Requirements

- `minSdk` 24+
- `compileSdk` 36
- Java 17
- Kotlin 2.x
- Jetpack Compose & Material 3 (for UI)

---

## Libraries & Acknowledgements

AppTrace is built with the following open-source libraries:

| Library | Version | Purpose |
|---|---|---|
| [Kotlin](https://kotlinlang.org/) | `2.1.0` | Primary language & Compose/Serialization compiler plugins |
| [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) | `1.9.0` | Asynchronous capture, DB scanning, and reactive streams |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | `1.7.3` | JSON persistence for captured logs, events, mocks, and DB snapshots |
| [Jetpack Compose](https://developer.android.com/jetpack/compose) & [Material 3](https://m3.material.io/) | BOM `2024.12.01` | Inspector UI, Material Icons Extended, and adaptive theming |
| [AndroidX Core KTX](https://developer.android.com/jetpack/androidx/releases/core) | `1.15.0` | Notification, bubble, shortcut, and system utilities |
| [AndroidX Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) | `2.8.7` | Lifecycle-aware state & ViewModel integration |
| [AndroidX Activity Compose](https://developer.android.com/jetpack/androidx/releases/activity) | `1.9.3` | Inspector host activity & edge-to-edge Compose integration |
| [AndroidX Biometric](https://developer.android.com/jetpack/androidx/releases/biometric) | `1.1.0` | Optional biometric lock with configurable grace period |
| [OkHttp](https://square.github.io/okhttp/) | `4.12.0` | HTTP interception, API mocking, and request replay |
| [OW2 ASM](https://asm.ow2.io/) | `9.7.1` | Debug-only bytecode instrumentation (`:compose-gradle-plugin`) |
| [Android Gradle Plugin API](https://developer.android.com/build) | `8.7.3` | Gradle `InstrumentationScope` hook (`compileOnly`) |

**Testing libraries:** [JUnit 4](https://junit.org/junit4/), [OkHttp MockWebServer](https://github.com/square/okhttp/tree/master/mockwebserver) (`4.12.0`), [kotlinx-coroutines-test](https://github.com/Kotlin/kotlinx.coroutines) (`1.9.0`), [AndroidX Test Ext JUnit](https://developer.android.com/jetpack/androidx/releases/test) (`1.2.1`), and [Espresso](https://developer.android.com/training/testing/espresso) (`3.6.1`).

---

## Author & Maintainer

Maintained and developed by **Amanullah Sarker** ([@AmanTheFlame](https://github.com/AmanTheFlame)).

- GitHub: [github.com/AmanTheFlame](https://github.com/AmanTheFlame)
- Flutter Package: [pub.dev/packages/apptrace_flutter](https://pub.dev/packages/apptrace_flutter)

---

## Build & Verify

```bash
./gradlew testDebugUnitTest :domain:test :compose-gradle-plugin:test :apptrace:verifyPublicApi
./gradlew :sample:assembleDebug
./gradlew :sample:assembleRelease
```
