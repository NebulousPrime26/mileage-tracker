[![Get it on Obtainium](assets/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.nebulousprime26.mileage_tracker%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FNebulousPrime26%2Fmileage-tracker%22%2C%22author%22%3A%22NebulousPrime26%22%2C%22name%22%3A%22MileageTracker%22%7D)

# Mileage

A personal mileage tracker for Android. Log trips, track distance and travel time, and see the totals broken down by year and by private vs. business use.

Built with the Kotlin Toolchain and Jetpack Compose.

## Disclaimer

This project was written entirely with AI assistance for prototyping and the initial release. It exists as a learning vehicle: from version 0.1.0 onwards, the code will be written by hand, with AI used only for direction and feedback. The goal is to learn Kotlin by building and maintaining this app myself.

## Features

On the landing page, **Continue** opens the trip log and **Settings** sits beside it (or just below when space is tight). Tap **Version · Release notes** beneath the app name to read the full changelog.

- **Trip log** — record each trip with start and end date-time, postal codes, odometer readings, license plate, and notes. Mark trips as private or business.
- **Auto-fill** — new trips default to where the last one finished: start postal code, odometer reading, and license plate carry over. Optionally assume a return leg and pre-fill the end postal code too.
- **Drafts** — save an incomplete trip and finish it later. Drafts are marked in the list and excluded from the auto-fill defaults.
- **Share trips as CSV** — tap **Share** and choose **Save CSV to folder** or **Send CSV to an app**. Both use the same unencrypted report.
- **Backup** — tap **Backup** to open a bottom sheet with **Create backup** and **Restore backup**. When creating a backup, keep its recovery key somewhere safe before saving the file to Downloads. The key is copied only if you tap **Copy key**. To restore, choose the backup file, paste or type its key, and review the current and incoming trip counts before replacing any trips. Existing backup files are supported.
- **Statistics** — line charts and a yearly table showing mileage or travel time, split into private, business, and total. Filter by date range, and switch between per-period and cumulative (mileage) or per-trip average (time).
- **Encrypted storage** — the trip database is encrypted with SQLCipher, and the key is wrapped by the Android Keystore so it never exists in plaintext on disk.
- **Settings** — theme (system / light / dark), layout positions, and behaviour toggles for the auto-fill features.
- **App updates** — tap **Check for updates** below **Backup** on the landing page to check for the latest stable GitHub release, view its notes, and download and install it with Android confirmation. Downloads are checked against the release metadata for size, SHA-256, application ID, and version.

## Responsive layouts

Action and form rows stay horizontal when their content fits, then stack on
narrow screens or with larger text. Field groups use a font-scaled minimum
width so typing does not change their layout. Chips, legends and trip details
can wrap. Landing and filter content scroll vertically; statistics tables
scroll horizontally when the measured labels and values need more space.
Charts reserve space for measured axis labels and omit crowded month labels.
Position preferences retain their item order when stacked.
Trip entry retains its original layout.

For UI changes, check English and Dutch at 320, 360 and 411 dp widths with
font scales 1.0, 1.3 and 2.0, in portrait and landscape. Check that every action
remains reachable (including with the keyboard open), the version does not
overlap landing actions, and the final trip can scroll clear of the floating
buttons. Scroll filter fields and check that dragging the handle still applies
filters while Cancel discards changes.

## Updating the app

On startup, Mileage checks once per app session for a newer stable release when
the active network has validated Wi-Fi internet access (not cellular). A
dismissible dialog offers to open App updates if a newer version is available.
There is no message when offline, already up to date, or the automatic check
fails. Rotating the device or returning from installation settings does not
repeat the startup check.

**Check on startup** in **Settings → App updates** is enabled by default.
Turn it off to disable startup checks; the choice is saved for future launches.
Manual checks, downloads, and installation remain available.

On the landing page, tap **Check for updates** below **Backup**, then **Download update** if a release is available.
The dialog shows only that version’s release notes, using the same layout and language as the landing-page changelog. It reads the English or Dutch changelog from the GitHub release tag, so it can show changes not yet bundled in the installed app. If the notes are unavailable, the update can still be downloaded.
Manual checks work over Wi-Fi or mobile data. If there is no internet connection, Mileage skips the request and lets you retry after reconnecting.
Downloads can be cancelled. After verification, tap **Install update**. On the first
update, allow Mileage to install apps in Android settings, then return to Mileage
and confirm installation in the Android installer. If permission is denied, you
can grant it later while the update dialog remains open. Closing the dialog
before installation deletes the finished download; you can download the update again.

Only stable GitHub releases are offered. Each release must include
`mileage-release.apk` and the matching `update.json`, generated by the release
workflow. Android enforces that the update uses the same signing identity as the
installed app; an incompatible signature or a cancelled installation is reported
as an update failure. Existing trips and settings are preserved by an in-place
update. No scheduled background checks, automatic downloads, or unattended
installations are performed. Closing the update dialog during a download does not cancel it;
tap **Check for updates** again to return to its progress without restarting the download.

## Code layout

Application startup, navigation, and theme code live in [src/app](src/app/).
The activity delegates app composition to [MileageApp](src/app/MileageApp.kt).
Screens and supporting code are grouped by capability under [src/feature](src/feature/),
including trips, statistics, settings, backup, changelog, and updates.
Shared presentation components live in [src/core/ui](src/core/ui/).

Backup state and actions belong to [BackupViewModel](src/feature/backup/BackupViewModel.kt).
The [landing route](src/feature/landing/LandingRoute.kt) wires CSV sharing and saving.
The [backup screen](src/feature/backup/ui/BackupScreen.kt) handles key entry,
backup file selection, and restore confirmation; the landing ViewModel handles changelog state.

Trip lists separate [row rendering](src/feature/trips/list/TripRow.kt),
[filter logic](src/feature/trips/list/TripFilter.kt), and
[filter UI](src/feature/trips/list/TripFilterSheet.kt).
Entry's [date/time field](src/feature/trips/entry/DateTimePickerField.kt) is separate
from form state and save validation.

Statistics separate [calculations](src/feature/stats/StatsCalculator.kt),
[charts](src/feature/stats/MonthlyLineChart.kt), and
[tables](src/feature/stats/StatsTable.kt).
Trip and statistics filters share a [date dialog](src/core/ui/FilterDateDialog.kt)
and [date-picker conversions](src/core/time/DatePickerConversions.kt).

Shared database code and migrations live in [src/data/database](src/data/database/).
Shared preferences and their models live in [src/data/preferences](src/data/preferences/).
Tests mirror the source packages under [tests/core](tests/core/),
[tests/data](tests/data/) and
[tests/feature](tests/feature/).

Historical Room schemas remain in [schemas](schemas/). The
`com.nebulousprime26.mileage_tracker.data.database.MileageDatabase` history uses
the original version 1 with `privateUse` and version 2 with `isPrivate`, matching
the existing migration. Older schema directories are retained unchanged.

## Tests

Ordinary unit tests use the JUnit Jupiter API and engine (JUnit 5).
Robolectric 4.11.1 tests retain their JUnit 4 runner and lifecycle annotations
and run on the JUnit Platform through the Vintage engine. JUnit 4 remains a
transitive dependency for these tests; it is no longer declared directly.
New tests should use `org.junit.jupiter.api.Test` unless they require the
Robolectric runner.

Run the test suite on Windows with `.\kotlin.bat test`.

To compare statistics performance, set `$env:MILEAGE_STATS_BENCHMARK = '1'`
in PowerShell and run the same suite on the baseline and candidate commits.
Compare the `Stats:` lines in test output on the same JDK and machine: Room
trip SELECTs when opening statistics, and median calculator time and allocated
bytes after warmup for identical 100- and 10,000-trip fixtures. Timing is not a
test threshold. Remove the opt-in with `Remove-Item Env:MILEAGE_STATS_BENCHMARK`.

## Tech stack

| Component | Choice |
| :--- | :--- |
| Language | Kotlin |
| UI | Jetpack Compose with Material 3 |
| Build | Kotlin Toolchain (Amper) |
| Database | Room + SQLCipher |
| Preferences | Preferences DataStore |
| Async | Coroutines and Flow |
| Min SDK | 26 |

## Prerequisites

- **JDK 21** — the Kotlin Toolchain requires it
- **Android SDK** — with `platform-tools` for `adb`, and a platform matching the compile SDK
- **Kotlin Toolchain** — the `./kotlin` wrapper in this repo downloads the toolchain on first run

## Getting started

Clone and build:

```bash
git clone https://github.com/NebulousPrime26/mileage-tracker.git
cd mileage-tracker
chmod +x ./kotlin
./kotlin build