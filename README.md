# Sahl

<p align="center">
  <img src="docs/thumbnail.png" alt="سهل, Sahl's name in Arabic, ringed by zellige tiles">
</p>

[![Release](https://img.shields.io/github/v/release/Moudjib16/sahl)](https://github.com/Moudjib16/sahl/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Moudjib16/sahl/total)](https://github.com/Moudjib16/sahl/releases)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-pending-lightgrey?logo=f-droid&logoColor=white)](#install)

Sahl (سهل, "easy") is a personal Android app that keeps small everyday tools in one place: tasks, a budget, counters, countdowns, notes, shopping lists, habits, debts, a study timer and subscriptions. Each tool is its own module, and you choose which ones appear on Home and in the navigation bar.

Everything stays on the phone. There is no account and no server. The F-Droid flavor requests no network permission at all; the standalone GitHub release only uses the internet for a once-a-day request to GitHub for the latest release number, so the app can tell you when a new version is out (it sends nothing about you or your data, and you can turn it off in Settings).

<p align="center">
  <img src="docs/screenshots/home.png" width="30%" alt="Home screen showing cards for today's tasks, budget, counters, countdowns and notes">
  <img src="docs/screenshots/tasks.png" width="30%" alt="Task list with overdue, upcoming and completed tasks">
  <img src="docs/screenshots/budgets.png" width="30%" alt="Monthly limits per category with progress bars">
  <br>
  <img src="docs/screenshots/stats.png" width="30%" alt="Charts for spending by category and income against expenses">
  <img src="docs/screenshots/counters.png" width="30%" alt="Tally counter with a target traced around the eight-point star">
  <img src="docs/screenshots/countdowns.png" width="30%" alt="Countdowns in hours and days, with past dates separated below">
  <br>
  <img src="docs/screenshots/notes.png" width="30%" alt="Plain-text notes with pinned and recent items">
  <img src="docs/screenshots/shopping.png" width="30%" alt="Shopping list with quick add, quantities and items in the cart">
  <img src="docs/screenshots/habits.png" width="30%" alt="Habit calendar with current and best streaks and eight-point stars">
  <br>
  <img src="docs/screenshots/debts.png" width="30%" alt="Debts owed to you and by you, with a net balance, an overdue debt and a partly repaid one">
  <img src="docs/screenshots/timer.png" width="30%" alt="Study timer inside the eight-point star, with focus time today, this week and per label">
  <img src="docs/screenshots/subscriptions.png" width="30%" alt="Subscriptions with monthly and yearly totals, due renewals and a prompt to log the expense in Budget">
</p>

## What it does

**Tasks.** Lists with their own colours, due dates, priorities and reminders. Views for today, upcoming, overdue and completed tasks, plus search. Tasks can repeat daily, weekly, monthly or yearly and hold a checklist of subtasks; drag to reorder subtasks and lists, and move everything overdue to today in one tap. Swipe a task to complete or delete it, with undo. Completing a task turns its checkbox into a filled eight-point star.

**Budget.** Cash, CCP (Algérie Poste) and bank accounts with their balances, which can start below zero for an overdraft or a credit card. Income and expenses grouped by day and filtered by account or category, and transfers that move money between accounts without counting as spending. Rent, a salary or a subscription can repeat weekly, monthly or yearly and is added on its date. Everything exports as a CSV file for a spreadsheet. A monthly limit per category that turns saffron past 80% and red once it's exceeded; a new month starts with the previous month's limits. Charts for spending by category, income against expenses over six months, and the balance through the month.

**Counters.** Tally counters for laps, dhikr or stock. The whole screen is one large button that adds a step, with a smaller one to take a step back, and every tap gives a light vibration. An optional target is traced around the eight-point star, which fills when you reach it. Counts never go below zero.

**Countdowns.** Days left until an exam, a trip or a birthday, with "Today" and "Tomorrow" instead of 0 and 1. A countdown can have a time and count in hours instead of days, and a day when the clocks change counts as 23 or 25 hours. Dates that have passed move to their own section until you archive them.

**Notes.** Plain-text notes with no save button: a note is saved as you type and again when you leave it, so going back, switching apps or Android closing the app never loses a sentence. Pin, search, share as text, and delete with undo.

**Shopping.** Several lists. Quick add keeps the keyboard open for the next item and takes an optional quantity. Tap an item to put it in the cart, swipe it away to delete it, and clear the cart at the end; it's made to be used with one hand in a shop. A list can be shared as text with what's still to buy.

**Habits.** Habits on the weekdays you choose. Tick today from the list, or any earlier day from a month calendar. Days a habit isn't scheduled neither break nor extend its streak, and each habit shows its current and best streak. An optional streak freeze forgives the first missed day of each week.

**Debts.** Money you owe and money owed to you, per person. Record partial repayments, see what is left on each debt and which are overdue, and see your net balance. Amounts are typed on a keypad and kept in centimes, like the budget.

**Study timer.** Focus and break cycles, 25 and 5 minutes by default with a longer break every fourth round; all four lengths are editable. The end of a phase rings through the system alarm clock, so it is on time with the screen off or the app closed, and the notification counts down and has Pause and Stop. The next phase starts when you tap it. Finished focus time adds up per day, week and label, with a bar per label showing its share of the week. The screen can stay on while the timer runs.

**Subscriptions.** Weekly, monthly, quarterly and yearly subscriptions with monthly and yearly totals. Due and overdue renewals are highlighted with a one-tap "Mark paid" action that advances the next renewal date and offers to log the expense in Budget. Optional daily reminders notify you when a renewal is coming up. Checking off a shopping item, recording a debt repayment or completing a bill task also offers a one-tap shortcut to log it in Budget.

**Home and navigation.** One card per tool: what's due today, with stars that fill as tasks get done, how much of the month's budget is left, the counter you used last with a quick +1, the next countdown, your latest notes, what's left to buy, today's habits, what you owe and are owed, the running timer, and your upcoming subscriptions. The cards can be reordered, and a search field at the top finds tasks, notes, shopping items, debts and subscriptions. The navigation bar holds Home, Settings and up to three tools you pin; the others open from their card on Home.

**Widgets and shortcuts.** Four home-screen widgets: today's tasks, the last counter with a +1 that works without opening the app, today's habits to tick off, and the next countdown. Long-press the app icon for New task, New expense and New note.

**Settings.** Light, dark and AMOLED themes, with a custom accent color (eight Zellige palettes, synced to widgets) or your wallpaper colours as an option, and a currency: DZD by default, USD or EUR. Sahl speaks English, French and Arabic (right to left), following the phone or the language you pick, and shows numbers in Western digits or Eastern Arabic ones (١٢٣). The opening animation can be turned off. The first day of the week, the time new task reminders start at, and a monthly reminder to back up. Hide the tools you don't use and pin up to three to the navigation bar. App lock asks for your fingerprint, face or screen lock when Sahl opens and after a minute away. The About section shows what changed in each version and the open-source licenses.

Backup writes all data and settings to a JSON file you choose, and restore brings them back. The file is plain, unencrypted JSON holding your balances, transactions and notes, so keep it somewhere private.

## Install

Download the APK from the [latest release](https://github.com/Moudjib16/sahl/releases/latest) and open it on the phone. Android will ask once to allow installs from the app you opened it with. Sahl needs Android 8.0 or newer.

Updates install over the previous version and keep your data. Sahl tells you when a new version is out; turn that off in Settings if you prefer. Export a backup from Settings now and then anyway; it's the only copy outside the phone.

To get updates automatically without checking the releases page, add Sahl to [Obtainium](https://github.com/ImranR98/Obtainium) ([one-click add](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Moudjib16/sahl)). An F-Droid listing is also in progress.

## Building

You need a recent Android Studio (with AGP 9.5 support) or JDK 21+, and Android SDK Platform 37.2 installed via the SDK Manager.

```sh
./gradlew assembleGithubDebug  # app/build/outputs/apk/github/debug/ (with update check)
./gradlew assembleFdroidDebug  # app/build/outputs/apk/fdroid/debug/ (no INTERNET permission)
./gradlew test                 # unit tests
./gradlew installGithubDebug   # install on a connected device
```

On Windows, use `gradlew.bat`. If Gradle can't find a JDK, point `JAVA_HOME` at the one that ships with Android Studio (`<Android Studio>/jbr`).

Debug builds install as a separate app, "Sahl debug", so they never touch the data of an installed release.

The unit tests cover the Room DAOs and repositories, the view models, form validation, money formatting, app lock timing, date maths across month ends, leap years and clock changes, habit streaks, and backup and restore for each feature. Run them with `./gradlew test`.

Release builds are shrunk with R8, signed by CI and attached to a GitHub release when a `v*` tag is pushed. Signing a release locally is described in [docs/RELEASING.md](docs/RELEASING.md).

## How it's put together

Kotlin and Jetpack Compose with Material 3, MVVM, Hilt, Room, DataStore, WorkManager for reminders, kotlinx.serialization for backups and Vico for the charts.

```
app/                 the shell: navigation, Home, Settings, backup and app lock
build-logic/         Gradle convention plugins shared by the modules
core/common          money formatting, and the current date and time as flows that move on at midnight
core/datastore       user preferences
core/feature-api     the contract every feature implements
core/notifications   notification channels
core/ui              theme, fonts and shared components
feature/todo         tasks and reminders
feature/budget       accounts, transactions, monthly limits and charts
feature/counter      tally counters
feature/countdown    countdowns to dates
feature/notes        plain-text notes
feature/shopping     shopping lists
feature/habits       habits, streaks and the month calendar
feature/debts        debts, repayments and balances
feature/timer        study timer, alarm and notifications
feature/subscriptions subscriptions and renewal reminders
```

Each tool is a separate feature module that registers itself with Hilt through `AppFeature` and `BackupContributor`. The shell builds navigation, the Home cards and backups from whatever features are installed, and features never depend on each other. Each feature also keeps its own database. Adding a tool means adding a `feature/<name>` module, including it in `settings.gradle.kts` and adding it as a dependency of `app`.

Money is stored as whole numbers of centimes, never as floating point, and formatted only on screen.

## Fonts and icons

The app bundles [Alexandria](https://github.com/Gue3bara/Alexandria) and [IBM Plex Sans Arabic](https://github.com/IBM/plex), both under the SIL Open Font License 1.1; the license texts are in `app/src/main/assets/licenses/` and on the Open-source licenses screen in Settings. Most icons are from [Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0); the few it doesn't have, such as the tally marks, hourglass and basket, are drawn for Sahl in the same sharp style.

## Contributing

Contributions and bug reports are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) for the project conventions, how to run tests and how to add a new feature module.

## Support

Sahl is free, open-source, and has no ads or paid tiers. If it saves you time and you'd like to support ongoing maintenance, you can leave a tip on [Ko-fi](https://ko-fi.com/moudjib16) or [Liberapay](https://liberapay.com/Moudjib16).

[![Ko-fi](https://img.shields.io/badge/Ko--fi-Support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/moudjib16)
[![Liberapay](https://img.shields.io/badge/Liberapay-Donate-F6C915?logo=liberapay&logoColor=black)](https://liberapay.com/Moudjib16)

## License

MIT, see [LICENSE](LICENSE).
