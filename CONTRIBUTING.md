# Contributing to Sahl

Thanks for taking an interest in Sahl. The codebase is organized so each tool lives in its own Gradle module and stays easy to read and change.

## Prerequisites

- Recent Android Studio with AGP 9.5 support (or JDK 21+)
- Android SDK Platform 37.2 installed through the SDK Manager

If Gradle cannot find a JDK on Windows or Linux, point `JAVA_HOME` to Android Studio's bundled `jbr` directory.

## Building and testing

```sh
./gradlew assembleDebug   # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew test            # runs all JVM unit tests across modules
./gradlew installDebug    # installs "Sahl debug" alongside any release install
```

On Windows, use `gradlew.bat`.

Every change should keep both `./gradlew assembleDebug` and `./gradlew test` passing.

## Architecture and conventions

- **Module boundaries:** `feature/*` modules may only depend on `core/*`. Features never depend on each other; cross-feature actions go through `FeatureIntent` and `FeatureLinks` in `core/feature-api`.
- **One database per feature:** each tool owns its own Room database with exported schemas (`schemas/`). Any change to a shipped schema requires a Room migration (never `fallbackToDestructiveMigration`).
- **Money:** always stored as `Long` in minor units (centimes) and formatted only at the UI edge with `MoneyFormatter`. Never use `Float` or `Double` for money.
- **Translations:** keep all user-facing strings in `values/strings.xml`, `values-fr/strings.xml` and `values-ar/strings.xml`, using Android `<plurals>` where counts vary (including Arabic's six plural forms).
- **Design:** reuse `core/ui` tokens (`SahlTheme`, `SahlIcons`, `SahlMotion`, `EmptyState`, `ConfirmDialog`, `SwatchPicker`).
- **Commits:** use short conventional commits (`feat(todo): ...`, `fix(budget): ...`, `docs: ...`). Keep each commit focused on one concern.

## Adding a new feature module

1. Create `feature/<name>` using the `sahl.feature` (and `sahl.room` if persisted) convention plugins from `build-logic/`.
2. Implement `AppFeature` and `BackupContributor` (and optionally `SearchSource`) and bind them into Hilt sets with `@Binds @IntoSet`.
3. Register the module in `settings.gradle.kts` and add it as a dependency of `:app`.
4. Add unit tests for the DAO/repository, ViewModel, and backup round-trip.

## Pull requests

Open an issue first for larger changes or new features so the scope and design fit the rest of the app. Keep PRs focused, include tests for logic changes, and attach screenshots for UI changes (light/dark or Arabic RTL where relevant).
