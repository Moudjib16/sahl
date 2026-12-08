# Sahl

Sahl (سهل, "easy") is a personal Android app that keeps small everyday tools in one place. Version 1.0 has a task list and a budget tracker. Everything stays on the phone: there is no account and no server, and the app doesn't even have the internet permission.

<p align="center">
  <img src="docs/screenshots/home.png" width="24%" alt="Home screen with today's tasks and this month's budget">
  <img src="docs/screenshots/tasks.png" width="24%" alt="Task list with overdue, upcoming and completed tasks">
  <img src="docs/screenshots/budgets.png" width="24%" alt="Monthly limits per category with progress bars">
  <img src="docs/screenshots/stats.png" width="24%" alt="Charts for spending by category and income against expenses">
</p>

## What it does

**Tasks.** Lists with their own colours, due dates, priorities and reminders. Views for today, upcoming, overdue and completed tasks, plus search. Swipe a task to complete or delete it, with undo. Completing a task turns its checkbox into a filled eight-point star.

**Budget.** Cash, CCP and bank accounts with their balances. Income and expenses grouped by day and filtered by account or category. A monthly limit per category that turns saffron past 80% and red once it's exceeded; a new month starts with the previous month's limits. Charts for spending by category, income against expenses over six months, and the balance through the month.

**Home.** One card per tool: what's due today, with a row of stars that fill in as tasks get done, and how much of the month's budget is left.

**Settings.** Light, dark and AMOLED themes, with your wallpaper colours as an option. A currency (DZD by default). Tools you don't use can be hidden. App lock asks for your fingerprint, face or screen lock when Sahl opens and after a minute away. Backup writes all data to a JSON file you choose, and restore brings it back.

## Install

Download the APK from the latest [release](../../releases) and open it on the phone. Android will ask once to allow installs from the app you opened it with. Sahl needs Android 8.0 or newer.

Updates install over the previous version and keep your data. Export a backup from Settings now and then anyway; it's the only copy outside the phone.

## Building

You need Android Studio (latest stable) or JDK 21+, and the Android SDK Platform 37.2.

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/
./gradlew test                 # unit tests
./gradlew installDebug         # install on a connected device
```

On Windows, use `gradlew.bat`. If Gradle can't find a JDK, point `JAVA_HOME` at the one that ships with Android Studio (`<Android Studio>/jbr`).

Debug builds install as a separate app, "Sahl debug", so they never touch the data of an installed release.

### Release builds

Release builds are shrunk with R8 and signed with a key that isn't in the repository. Locally, put a `keystore.properties` file in the project root (it's ignored by git):

```properties
storeFile=/path/to/sahl-release.jks
storePassword=...
keyAlias=sahl
keyPassword=...
```

Then `./gradlew assembleRelease` writes the signed APK to `app/build/outputs/apk/release/`. Without the file the build still works, but the APK is unsigned.

CI reads the same values from the `SAHL_KEYSTORE_BASE64`, `SAHL_KEYSTORE_PASSWORD`, `SAHL_KEY_ALIAS` and `SAHL_KEY_PASSWORD` repository secrets. Pushing a tag such as `v1.0.0` runs the tests, builds the signed APK and attaches it to a GitHub release.

## How it's put together

Kotlin and Jetpack Compose with Material 3, MVVM, Hilt, Room, DataStore, WorkManager for reminders, kotlinx.serialization for backups and Vico for the charts.

```
app/                 the shell: navigation, Home, Settings, backup and app lock
build-logic/         Gradle convention plugins shared by the modules
core/common          plain Kotlin utilities such as money formatting
core/datastore       user preferences
core/feature-api     the contract every feature implements
core/notifications   notification channels
core/ui              theme, fonts and shared components
feature/todo         tasks and reminders
feature/budget       accounts, transactions, monthly limits and charts
```

Each tool is a separate feature module that registers itself with Hilt through `AppFeature` and `BackupContributor`. The shell builds navigation, the Home cards and backups from whatever features are installed, and features never depend on each other. Each feature also keeps its own database. Adding a tool means adding a `feature/<name>` module, including it in `settings.gradle.kts` and adding it as a dependency of `app`.

Money is stored as whole numbers of centimes, never as floating point, and formatted only on screen.

## Fonts and icons

The app bundles [Alexandria](https://github.com/Gue3bara/Alexandria) and [IBM Plex Sans Arabic](https://github.com/IBM/plex), both under the SIL Open Font License 1.1; the license texts are in `core/ui/licenses/`. Icons are from [Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0).
