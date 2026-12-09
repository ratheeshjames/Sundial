# Contributing to Sundial

Thank you for helping craft **Sundial**! This guide covers environment prerequisites, architectural guardrails, commit conventions, and testing expectations so every pull request lands smoothly.

---

## 1. Development Prerequisites

- **Java Development Kit:** JDK 21 (Temurin 21 recommended)
- **Android SDK:** Compile & Target SDK **36** (Min SDK **26**)
- **Gradle:** `./gradlew` (Gradle 9.4.0+, AGP 9.1.1+ with native Kotlin compilation)
- **Zero Material 2 Rule:** Never add `androidx.compose.material:material` or `material-icons-core` to dependencies.

---

## 2. Branching Strategy

- `main` is always releasable and builds cleanly with `./gradlew assembleDebug` and `./gradlew :app:testDebugUnitTest`.
- Create short-lived topic branches from `main`:
  - `feat/<short-description>` — new features or widgets
  - `fix/<short-description>` — bug fixes and regressions
  - `refactor/<short-description>` — internal architecture improvements
  - `docs/<short-description>` — documentation and workflow guides

---

## 3. Conventional Commits

All commits and PR titles follow [Conventional Commits 1.0.0](https://www.conventionalcommits.org/):

```text
<type>(<optional-scope>): <imperative summary>
```

Allowed types: `feat`, `fix`, `perf`, `refactor`, `style`, `test`, `docs`, `build`, `ci`, `chore`.

Examples:
- `feat(insights): add 24-hour circadian sun-to-moon strip to reports`
- `fix(timer): prevent pre-end alert from re-firing after +5m extension`
- `ci(release): validate decoded PKCS12 keystore before assembleRelease`

---

## 4. Coding & Architecture Standards

### Strict Material 3 Expressive Mandate
- **ZERO Material 2 imports:** Never import `androidx.compose.material.*` (except `androidx.compose.material.icons.*`).
- Use `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `SundialExpressiveShapes`, `HorizontalDivider()`, `NavigationSuiteScaffold`, `ModalBottomSheet` with drag handles, and `MotionScheme.expressive()`.
- Never hardcode hex color literals directly in Composables; route palette colors through `Theme.kt` or `SundialColorPalette`.
- Every interactive control must maintain a **48dp minimum touch target**, accessible `contentDescription`, and a `snake_case` `Modifier.testTag(...)`.

### Unidirectional Data Flow (UDF) & Offline-First
- Expose screen state via immutable `StateFlow<UiState>` from `@HiltViewModel` classes and collect using `collectAsStateWithLifecycle()`.
- Perform all database mutations atomically via Room DAOs / `database.withTransaction { ... }`.
- Never introduce cloud telemetry, third-party analytics SDKs, or broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`); use Android SAF (`CreateDocument` / `OpenDocument`) and scoped `MediaStore`.
- Keep source files modular and under ~500 lines.

### AGP 9+ Guardrail
- Android Gradle Plugin 9+ compiles Kotlin natively. **Do not** apply `org.jetbrains.kotlin.android` in `app/build.gradle.kts` or `gradle/libs.versions.toml`.

---

## 5. Testing & Verification

Run all local checks before opening a pull request:

```bash
# 1. Verify zero legacy Material 2 imports
grep -rnE "androidx\.compose\.material\.[^i]" app/src/main && exit 1 || echo "OK: Zero Material 2 imports"

# 2. Assemble Debug APK
./gradlew assembleDebug

# 3. Run Unit & Robolectric Tests
./gradlew :app:testDebugUnitTest
```

When adding domain logic (NLP parser rules, telemetry aggregations, backup/restore codecs, or timer transitions), add matching deterministic JVM or Robolectric unit tests under `app/src/test/java/com/studio/sundial/`.

---

## 6. Pull Request Checklist

- [ ] Code compiles cleanly with `./gradlew assembleDebug`.
- [ ] All JVM & Robolectric tests pass via `./gradlew :app:testDebugUnitTest`.
- [ ] Zero `androidx.compose.material.*` (non-icon) imports introduced.
- [ ] New UI controls include `Modifier.testTag(...)`, `contentDescription`, and 48dp touch targets.
- [ ] New Room entities, Hilt bindings, `@Serializable` models, or Glance widgets are covered by `app/proguard-rules.pro`.
- [ ] No keystores (`*.jks`, `*.p12`), `.env` secrets, or `local.properties` files are staged.
