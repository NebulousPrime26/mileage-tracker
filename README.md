# Mileage

Mileage is an Android trip log for private and business driving. Record odometer readings and travel times, then compare mileage or hours by month and year. Trips are stored in an encrypted database on your device. The app is available in English and Dutch.

## Install

Download `mileage-release.apk` from the [latest release](https://github.com/NebulousPrime26/mileage-tracker/releases/latest), or install with Obtainium:

[![Get it on Obtainium](assets/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.nebulousprime26.mileage_tracker%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FNebulousPrime26%2Fmileage-tracker%22%2C%22author%22%3A%22NebulousPrime26%22%2C%22name%22%3A%22MileageTracker%22%7D)

To update later, tap **Check for updates** on the landing page. Automatic Wi-Fi checks can be turned off in **Settings → App updates**.

After downloading an update, tap **Install update**. If prompted, tap **Allow installation** and return to Mileage. Mileage closes its update dialog when it opens the Android installer. Confirm the update there. If installation fails, Mileage shows the reason and lets you check for updates again.

## Using Mileage

- **Log trips:** Record times, postal codes, odometer readings, and the vehicle's license plate. Start where the previous trip ended, or save a draft to finish later.
- **Browse trips:** Trips are grouped by day, newest first. On narrow screens, trip details wrap beneath the route. Tap a trip to edit it or open its menu to delete it. Your filters and place in the list are kept when you return from editing or statistics.
- **Filter trips:** Tap **Filter** next to **Add trip** in the bottom bar. Filter by date, trip type, draft status, license plate, route, or distance. For dates, postal codes, and distances, you can fill in either field or both. **Clear filters** resets your selections; **Show trips** displays the matching count and applies them. Closing the filter discards your edits.
- **Review totals:** Filter by date and compare private and business driving in charts and yearly tables.
- **Share a report:** Save an unencrypted CSV to a folder or send it to another app.
- **Back up and restore:** Create an encrypted backup and keep its recovery key. Restoring replaces the trips on the device.

## Development

Mileage uses Kotlin, Jetpack Compose, and Room with SQLCipher. With JDK 21 and the Android SDK installed, run the included wrapper from the repository root:

| | macOS / Linux | Windows (PowerShell) |
| --- | --- | --- |
| Build | `./kotlin build` | `.\kotlin.bat build` |
| Test | `./kotlin test` | `.\kotlin.bat test` |

This is a Kotlin learning project. The prototype and initial release were AI-assisted; from version 0.1.0, the plan is to write the code by hand and use AI only for guidance and feedback.

UI icons are bundled as [Material Symbols](https://github.com/google/material-design-icons/tree/10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7/symbols/android) vector drawables (Outlined family, filled, 24dp), under the [Apache 2.0 license](res/raw/material_symbols_license.txt).

[Changelog](CHANGELOG.md) · [MIT license](LICENSE)
