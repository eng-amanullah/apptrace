# AppTrace Android — Agent Guidelines

Welcome to `apptrace-android`. Before making any change, read the master workflow skill:

- **Start here:** [.agents/skills/apptrace-agent-workflow/SKILL.md](.agents/skills/apptrace-agent-workflow/SKILL.md)

## Quick Skill Index

| Skill | When to Load |
|---|---|
| `apptrace-agent-workflow` | Always start here — routing matrix, execution order, universal cheat sheet |
| `apptrace-module-and-clean-architecture` | Modules, packages, Clean Architecture boundaries, SDK isolation, Rule of 2+ promotion |
| `apptrace-screen-architecture` | Feature screens, MVI (`Contract` / `ViewModel` / `Screen` / `Content`), navigation, backstack persistence |
| `apptrace-ui-composables` | Jetpack Compose UI, 1 composable/file, dual Light/Dark `@Preview`, `CommonScaffold`, `:core:ui` reuse |
| `apptrace-security-and-privacy` | Crypto, PII redaction, `AndroidManifest.xml`, permissions, `PendingIntent`, WebView, R8, safe imports |
| `apptrace-localization-and-accessibility` | Bilingual EN/BN strings & plurals, `apptrace_` prefix, `Locale.US`, TalkBack, touch targets, contrast |
| `apptrace-performance-and-concurrency` | Coroutines, thread safety, memory leaks, Compose stability, auto-pagination (100/50), JSON streaming |
| `apptrace-unit-testing` | Unit & regression tests across all modules, UTC-pinned dates, API parity verification |
| `apptrace-release-and-git` | Pre-commit gate, Conventional Commits, JitPack version tagging, GitHub Releases |
| `apptrace-android-to-flutter-sync` | 1:1 sync from `apptrace-android` into `apptrace-flutter` |

## Non-Negotiable Rules

1. **Edit safely:** Always use IDE file editing tools (`write_file`, `replace_file_content`, `multi_replace_file_content`) — never shell `sed`/`awk`/`perl`/`echo >`.
2. **Reuse before creating (Rule of 2+):** Check `:core:common` and `:core:ui` first (`AppTraceFormat`, `AppTraceConstants`, `PaginationUtils`, `AutoPrefetchOnScrollEffect`, `rememberCompactJsonTreeState`, `rememberCompactJsonSummary`, `AppTracePalette.headerIconTint`, `CommonScaffold`).
3. **Host compatibility:** Always pass `Locale.US` to `uppercase()`/`lowercase()`/`String.format()`, never use `FlowRow`/`FlowColumn`, always use index-guarded `LazyColumn` keys, wrap host callbacks in `runCatching`, avoid `!!` and unsafe `.first()`/`.last()`.
4. **Verify before finishing:** Run unit tests for touched modules + `:sample:assembleDebug` (and `:apptrace:verifyPublicApi` when touching public SDK APIs).
5. **No unrequested Git/sync actions:** Do not commit, tag, push, or sync `apptrace-flutter` unless explicitly asked.
6. **Adaptive & Responsive UI Standard:** Every new or edited UI component/screen MUST enforce adaptive responsiveness across phones, tablets, foldables, and desktop displays using `com.apptrace.core.ui.adaptive` (`AppTraceWindowSizeClass`, `rememberAppTraceWindowInfo()`, `AdaptiveNavigation`, `AdaptiveInspectorLayout`, `AppTraceGridColumns`, `AdaptiveBottomSheetContainer`, and Phone + Tablet dual Light/Dark `@Preview`s).
