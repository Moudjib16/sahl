# Sahl

Sahl (سهل, "easy") is a personal Android app that collects small everyday tools in one place. It starts with a todo list and a budget tracker. Everything is stored on the device: there is no account and no server.

## Building

Requirements:

- Android Studio (latest stable), or a JDK 21+ for command-line builds
- Android SDK Platform 37.2

Open the project in Android Studio, or from the command line:

```sh
./gradlew assembleDebug        # debug APK in app/build/outputs/apk/debug/
./gradlew test                 # unit tests
./gradlew installDebug         # install on a connected device or emulator
```

On Windows use `gradlew.bat`. If Gradle cannot find a JDK, point `JAVA_HOME` at the one bundled with Android Studio (`<Android Studio>/jbr`).

## Project layout

```
app/                 the shell: navigation, Home dashboard, Settings
build-logic/         Gradle convention plugins shared by the modules
core/common          plain Kotlin utilities such as money formatting
core/datastore       user preferences
core/feature-api     the contract every feature implements
core/ui              theme, fonts and shared components
feature/todo         tasks and reminders
feature/budget       accounts, transactions and monthly budgets
```

Each feature is a separate module that registers itself with Hilt through `AppFeature`. The shell builds its navigation and dashboard from whatever features are installed, and features never depend on each other. Adding a tool means adding a `feature/<name>` module, including it in `settings.gradle.kts` and adding it as a dependency of `app`.

## Fonts

The app bundles [Alexandria](https://github.com/Gue3bara/Alexandria) and [IBM Plex Sans Arabic](https://github.com/IBM/plex), both under the SIL Open Font License 1.1. The license texts are in `core/ui/licenses/`. Icons are from [Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0).
