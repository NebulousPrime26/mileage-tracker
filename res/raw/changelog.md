## [0.1.0] - 2026-12-30

### Added
- Preview filter matches before applying. Trips shows the count as 6/24.
- Keep your filters and scroll position after editing or visiting Stats.

### Changed
- The redesigned trip list groups trips by day. Tap a trip to edit it.
- Overnight trips show arrival dates; drafts hide distances.
- Redesigned the trip filter functionality.

### Fixed
- The filter panel no longer flashes on screen when opening the trip list.
- Filter and Add trip no longer cover the list.
- Renamed the English trip entry labels of time for clarity.

### Removed
- Replaced the deprecated material-icons-core dependency with bundled Material Symbols.

## [0.0.7] - 2026-12-27

### Added
- Save a trip CSV to a folder or send it to another app from Share.
- Compare the trips on your device with the number in a backup before restoring it.

### Changed
- Use Backup to create or restore an encrypted copy of your trips.
- Find Settings beside Continue and tap the version to read all release notes.
- Check for updates below Backup. Automatic Wi-Fi checks are still optional.

### Fixed
- If you are offline, update checks explain how to reconnect and try again.
- Available updates now show formatted notes in the app's language.
- If you close the update dialog after downloading but before installing, Mileage deletes the file.

## [0.0.6] - 2026-12-24

### Added
- More tests for trips, backups, statistics and database upgrades.

### Changed
- Code organised by feature for easier maintenance.

### Fixed
- Long labels on small screens or with larger text.
- Hard-to-reach controls and overlapping content.
- Cramped statistics tables and overlapping chart labels.

## [0.0.5] - 2026-12-24

### Added
- Download and install updates from Settings.
- Check for updates on startup over Wi-Fi.
- Automatic checks are on by default and can be turned off.

### Fixed
- Typos in the English changelog.
- Shorter changelog entries for easier reading on phones.

### Other
- Kotlin Toolchain: 0.13.0 to 0.15.0.
- activity-compose: 1.13.0 to 1.13.1.
- sqlcipher-android: 4.20.0 to 4.22.0.
- room-testing: 2.6.1 to 2.8.5.
- robolectric: 4.11.1 to 4.18.1.
- androidx.test:core: 1.5.0 to 1.7.0.
- junit 4.13.2 replaced by junit-jupiter-api 6.1.3.

## [0.0.4] - 2026-11-29

### Added
- Changelog on the landing screen.
- Dutch changelog translation.

### Changed
- Safer database upgrades.
- Modular code for future changes.

### Other
- Kotlin Toolchain: 0.12.2 to 0.13.0.
- sqlcipher-android: 4.19.1 to 4.20.0.
- datastore-preferences: 1.2.1 to 1.3.0.
- lifecycle-viewmodel-compose: 2.11.0 to 2.11.1.
- lifecycle-runtime-compose: 2.11.0 to 2.11.1.

## [0.0.3] - 2026-09-29

### Fixed
- Auto-fill after saving a draft.

## [0.0.2] - 2026-09-27

### Fixed
- Missing drafts in the trip list.

## [0.0.1] - 2026-09-27

### Added
- Trip logging with drafts and private/business categories.
- Dates, postal codes, odometer readings, license plates, and notes.
- Auto-fill from completed trips, with optional return trips.
- Mileage and travel-time statistics by year or date range.
- Separate statistics for private and business trips.
- Theme, layout, and auto-fill settings.
- SQLCipher-encrypted storage with Android Keystore-protected keys.