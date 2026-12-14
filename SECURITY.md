# Security Policy

## Local-first privacy

Sahl stores all personal data locally on your device in private Room databases and Jetpack DataStore preferences. There is no user account, no analytics and no remote server.

The only network request Sahl makes is an optional, once-a-day check against the GitHub Releases API (`https://api.github.com/repos/Moudjib16/sahl/releases/latest`) to tell you when a new version is available. No user or device data is sent, and you can disable this check in **Settings → About → Check for updates**.

## Backups

Exported backup files are plain, unencrypted JSON containing your tasks, balances, transactions, debts, notes and settings. Store exported backups in a private location and delete temporary copies when you no longer need them.

## Reporting a vulnerability

If you discover a security or privacy issue (for example, an unintended data leak, exported component vulnerability, or App Lock bypass), please report it privately through GitHub Security Advisories on this repository instead of opening a public issue. Include the Sahl version, Android version, and clear steps to reproduce.
