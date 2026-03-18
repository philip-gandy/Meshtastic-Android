# Task Execution Runbook

Use this runbook at the start of every task to stay aligned with the repository's architecture, style, and validation rules.

## 1) Start every task with these questions

1. Is the change **shared KMP logic** or **platform-specific wiring**?
2. Which module should own the change: `core:*`, `feature:*`, `app`, `desktop`, or another platform module?
3. Does the change introduce any new UI string, navigation route, dependency, or DI binding?
4. Does the change affect docs, CI, architecture guidance, or workflow rules that must be updated in the same change?
5. What is the smallest verification set that still matches the touched area?

## 2) Non-negotiable repository rules

- Keep business logic in `commonMain` for the owning `core:*` or `feature:*` module.
- Keep Android framework wiring in `app` or `androidMain`.
- Never import `java.*` or `android.*` into `commonMain`; use KMP-safe alternatives such as coroutines, Flow, Mutex, and Okio.
- Use `org.meshtastic.*` for new code; preserve compatibility where legacy IDs/signatures are required.
- Check `gradle/libs.versions.toml` before assuming a dependency exists or adding a new one.

## 3) UI and Compose rules

- Use Material 3.
- Never hardcode user-facing strings; add them to `core/resources/src/commonMain/composeResources/values/strings.xml` and reference them with `stringResource(Res.string.<key>)`.
- Prefer shared dialogs and reusable UI components from `core:ui`.
- Inject flavor/platform-specific UI behavior through `CompositionLocal` from `app` instead of coupling shared UI to Android-only APIs.

## 4) DI and navigation rules

### Dependency injection

- Use Koin annotations such as `@Module`, `@ComponentScan`, `@KoinViewModel`, and `@KoinWorker`.
- Keep shared logic DI-agnostic where practical, but keep Koin module declarations discoverable and consistent with existing module patterns.
- Ensure newly added feature/core modules are included in the app root module and reachable from app startup.
- Do not manually instantiate ViewModels or service dependencies in Compose or activities when Koin should provide them.

### Navigation

- Use Navigation 3 types (`NavKey`, `NavBackStack`, `EntryProviderScope`).
- Keep route definitions typed and centralized in `core:navigation`.
- Do not reintroduce ad-hoc string routes or controller-coupled navigation patterns.
- Mutate backstacks with `add(...)` and `removeLastOrNull()`.

## 5) Shared code implementation rules

- Prefer Kotlin Coroutines and Flow for concurrency.
- Use Room KMP conventions in shared database code.
- Use `stateInWhileSubscribed(...)` for shared ViewModel state exposure where that pattern already exists.
- Use `collectAsStateWithLifecycle()` in UI consumers.
- Prefer immutable `val` over `var`.
- Keep functions small and flat enough to satisfy Detekt complexity thresholds.
- Avoid magic numbers; extract named constants unless the value is obviously acceptable under current lint rules.

## 6) Formatting and static analysis rules

### Spotless / editor config

- Final newline is required.
- Maximum line length is 120.
- Kotlin formatting follows IntelliJ IDEA style.
- `@Composable` function naming may intentionally differ from ordinary function naming.

### Detekt expectations

- The project is configured for zero issues.
- Keep cyclomatic complexity, nesting depth, parameter counts, and function counts modest.
- Avoid wildcard imports, unused imports, trailing spaces, and semicolons.
- Prefer specific exception handling; do not swallow exceptions casually.
- Limit return-count-heavy control flow.
- Expect `VarCouldBeVal`, `MagicNumber`, `UnusedPrivate*`, and related rules to apply.

## 7) Dependency alias guardrails

- Use `jetbrains-lifecycle-*` and `jetbrains-navigation3-*` aliases in multiplatform/shared source sets.
- Use AndroidX-only lifecycle/navigation artifacts only in Android-specific source sets.
- Use Compose Multiplatform aliases in `commonMain`; do not substitute plain AndroidX Compose artifacts there.
- Match external examples/docs to repository-pinned versions from `gradle/libs.versions.toml`.

## 8) Documentation sync checklist

Update docs in the same change when you modify any of the following:

- architecture boundaries,
- module ownership or targets,
- CI tasks or validation commands,
- agent workflow guidance,
- new recurring implementation patterns worth preserving.

When in doubt, update the relevant file in `docs/agent-playbooks/`, and mirror broader policy changes in `AGENTS.md`, `.github/copilot-instructions.md`, `GEMINI.md`, `docs/kmp-status.md`, and the current architecture decision docs when applicable.

## 9) Task-type quick checklists

### Docs-only task

- Keep changes scoped to docs.
- Update any linked index/readme files if discoverability changes.
- Usually no Gradle verification is required, but note what was intentionally skipped.

### Shared logic task

- Implement in `commonMain`.
- Confirm no Android/JVM-only imports leaked in.
- Check DI registration if the change adds a new binding.
- Run `spotlessCheck`, `detekt`, `test`, and relevant compile/build tasks.

### UI task

- Add/update resource strings.
- Prefer shared UI components and existing screen patterns.
- Verify any platform-specific UI abstraction is injected instead of hardwired.
- Run `spotlessCheck`, `detekt`, and `assembleDebug` at minimum.

### Navigation or DI task

- Confirm app startup can still reach the graph/module.
- Keep typed routes and Koin registration intact.
- Run `spotlessCheck`, `detekt`, `assembleDebug`, `test`, and targeted unit tests when available.

### Build-logic / CI / workflow task

- Preserve lazy Gradle configuration in convention plugins.
- Prefer explicit Gradle task paths in CI docs and workflow updates.
- Update mirrored documentation in the same change.
- Run the broadest practical verification set.

## 10) Pre-handoff checklist

Before finishing a task, confirm:

- the change lives in the right module and source set,
- no forbidden platform imports leaked into shared code,
- strings/resources/navigation/DI updates were handled consistently,
- docs were updated if the change affects future contributors,
- the reported validation matches the touched surface area,
- any limitations or skipped checks are explicitly called out.

## 11) Primary references

- `AGENTS.md`
- `.github/copilot-instructions.md`
- `docs/agent-playbooks/README.md`
- `docs/agent-playbooks/common-practices.md`
- `docs/agent-playbooks/di-navigation3-anti-patterns-playbook.md`
- `docs/agent-playbooks/task-playbooks.md`
- `docs/agent-playbooks/testing-and-ci-playbook.md`
- `config/spotless/.editorconfig`
- `config/detekt/detekt.yml`
