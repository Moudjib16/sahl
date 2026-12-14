# Changelog

All notable changes to Sahl are documented here.

## [1.4.0] - 2026-12-14

### Added
- Subscriptions tracker with weekly, monthly, quarterly and yearly totals, due/overdue highlights, one-tap "Mark paid" and daily renewal reminders.
- Cross-feature Budget shortcuts ("Log expense" / "Log in Budget") from Shopping, Debts, bill tasks in Todo, and Subscriptions.
- Back-to-Home arrow in the top bar on unpinned feature screens.
- Custom accent color setting with eight Zellige palettes (synced to home-screen widgets).
- Swipeable welcome cards on fresh installs.
- Baseline Profile for faster cold starts.
- Ability to delete past Study Timer sessions from a collapsible "Recent sessions" list with Undo.
- Dedicated `fdroid` flavor (zero `INTERNET` permission) and Fastlane upstream metadata for F-Droid inclusion.

### Fixed
- Action snackbars (Undo and Budget shortcuts) now auto-dismiss instead of staying on screen indefinitely.
- Budget Stats "Balance across accounts" line chart now fits the entire month across the viewport without clipping recent days.
- Improved 200% font-scale and Arabic RTL layouts in Subscriptions, Bottom Navigation Bar, and Budget totals.
- Debts direction tiles now exit the Settled filter when tapped; Budget transfers and type switches auto-select a valid target account or category.
- Study Timer uses a distinct clock icon, ignores phases ended under 1 minute, uses proper Arabic minute plurals, and avoids notification ID collisions with task reminders.
- Completing a bill task keeps Undo available beside the Budget shortcut.
- Launcher shortcuts and widget deep links skip the splash animation for faster entry.

## [1.3.0] - 2026-12-12

### Added
- Four Glance home-screen widgets: Tasks today, Counter (+1 in place), Habits today (tick in place), and Countdown.
- Launcher icon shortcuts: New task, New expense, New note.
- Global search from Home across tasks, notes, shopping items and debts.
- Full French and Arabic translations (with RTL layout) plus Language and Western / Eastern Arabic digits settings.
- Dashboard card reordering, shopping list plain-text sharing, habit streak freeze, study timer per-label weekly bars and keep-screen-on toggle.
- Animated Zellige opening screen with a toggle in Settings.

## [1.2.0] - 2026-12-10

### Added
- Todo depth: recurring tasks, subtasks, drag-to-reorder subtasks and lists, and "Move overdue to today".
- Budget depth: transfers between accounts, recurring transactions, CSV export, negative account starting balances, and focused DZD / USD / EUR currencies.
- Settings and backup depth: preferences included in backups, first day of the week, default reminder time, monthly backup reminder, optional daily GitHub update check, "What's new" notes and open-source licenses screen.

## [1.1.0] - 2026-12-09

### Added
- Seven new modular tools: Counters, Countdowns (days and hours), Notes (instant autosave), Shopping lists, Habits (calendar and streaks), Debts & loans, and Study timer.
- Pinned bottom navigation bar (up to 3 tools alongside Home and Settings).

## [1.0.0] - 2026-12-08

### Added
- Initial release with modular Zellige shell, Home dashboard, Todo (lists, priorities, reminders), Budget (accounts, transactions, monthly limits, Vico charts), App Lock, and JSON backup/restore.
