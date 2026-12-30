# Changelog

## [0.1.0] - 2026-12-30

### Added
- Preview the number of matching trips before applying filters. The Trips header shows the total when unfiltered and the matching count out of the total when filtered (for example, 6/24).
- Keep filters and scroll position when returning from trip editing or statistics.

### Changed
- Group trips by day, newest first. Each row shows the route and license plate together, wraps on narrow screens, and shows the arrival date for overnight trips. Drafts show a badge instead of a distance.
- Tap a trip to edit it or use its menu to delete it with confirmation. Filter and Add trip now share a bottom bar on the side selected in Settings.
- Date, route and distance filters accept either bound independently. Choose Any date in the picker to clear a date without changing other filters. Distance inputs accept decimal commas and points; invalid or reversed ranges cannot be applied.
- Clarified the English trip entry labels to Start time and End time.

### Fixed
- The filter sheet no longer flashes when opening the trip list. Swiping it closed discards pending edits instead of applying them.
- Trip rows now scroll above the action buttons rather than underneath them.
- The release workflow writes signing properties where the module expects them and removes them during cleanup.

### Removed
- Removed the deprecated `androidx.compose.material:material-icons-core` dependency. The app now bundles only the Material Symbols it uses.

## [0.0.7] - 2026-12-27

### Added
- Save a trip CSV to a folder or send it to another app from Share.
- Preview the number of trips on the device and in a backup before confirming a restore.

### Changed
- Separated CSV sharing from encrypted backup and restore. Recovery keys are copied only on request.
- Grouped Continue and Settings on the landing page. Tap the version to read the full changelog.
- Moved manual update checks below Backup. The automatic Wi-Fi check can still be turned off in Settings.
- Moved CSV generation off the UI thread and reduced repeated work in trip filtering, trip validation and statistics.

### Fixed
- Manual update checks now explain when there is no internet connection and offer a retry.
- The update dialog shows formatted English or Dutch notes for the offered version instead of raw GitHub release text.
- Closing the update dialog after a download finishes now deletes the uninstalled APK.

## [0.0.6] - 2026-12-24

### Added
- Regression tests for database migrations, backup compatibility, trip filtering, statistics, date conversions, and adaptive layout sizing.

### Changed
- Reorganised app code by feature, with shared database, preferences, UI, and date helpers.
- Separated screen wiring, backup state, trip-list components, and statistics calculations for easier maintenance.

### Fixed
- Text overflow on small screens and with larger fonts, including Dutch labels on landing actions, trip lists and filters, settings, statistics, and changelog headers.
- Unreachable landing and filter controls, and trip-list content covered by floating buttons.
- Cramped statistics tables and overlapping chart labels.

## [0.0.5] - 2026-12-24

### Added
- Tests.
- In-app updates from Settings, including release notes, verified downloads, download cancellation, and Android installation confirmation.
- Automatic update checks on startup over Wi-Fi, with a dismissible prompt when a newer stable release is available.
- An enabled-by-default setting to turn automatic update checks on or off while keeping manual updates available.

### Fixed
- Typos in the English changelog.
- Shortened English and Dutch in-app changelog entries, including past releases, for better readability on phones.

### Removed
- Debug APK build when performing a PR.

### Other
- Bump "Kotlin Toolchain" compiler from 0.13.0 to 0.15.0.
- Bump "activity-compose" dependency from 1.13.0 to 1.13.1.
- Bump "sqlcipher-android" dependency from 4.20.0 to 4.22.0.
- Bump "room-testing" dependency from 2.6.1 to 2.8.5.
- Bump "robolectric" dependency from 4.11.1 to 4.18.1.
- Bump "androidx.test:core" dependency from 1.5.0 to 1.7.0.
- Replace "junit" dependency 4.13.2 with "junit-jupiter-api" 6.1.3.

## [0.0.4] - 2026-11-29

### Added
- In-app changelog accessible from the landing screen.
- Complete Dutch localization for the changelog.

### Changed
- Implemented a database migration pattern to ensure safe schema upgrades.
- Refactored codebase to modularise features (for future changes).

### Other
- Bump "Kotlin Toolchain" compiler from 0.12.2 to 0.13.0.
- Bump "sqlcipher-android" dependency from 4.19.1 to 4.20.0.
- Bump "datastore-preferences" depedency from 1.2.1 to 1.3.0.
- Bump "lifecycle-viewmodel-compose" depedency from 2.11.0 to 2.11.1.
- Bump "lifecycle-runtime-compose" depedency from 2.11.0 to 2.11.1.

## [0.0.3]

### Fixed
- Restore auto-fill behavior after saving a trip as a draft. (#27)

## [0.0.2]

### Fixed
- Draft trips not visible in the trips menu. (#25)

## [0.0.1]

### Added
- Trip drafts, private/business trip types, and trip details including dates, postal codes, odometer readings, license plate, and notes.
- Auto-fill defaults from the last completed trip, with an option to pre-fill a return trip.
- Yearly and date-range statistics for mileage and travel time, split by private and business use.
- Theme, layout, and auto-fill settings.
- Encrypted local trip storage using SQLCipher and Android Keystore-backed key management.
