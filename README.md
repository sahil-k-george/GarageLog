# GarageLog

> [!WARNING]
> **Disclaimer & Intended Use — Use strictly at your own discretion.**
>
> GarageLog was designed primarily as a personal utility to help keep an eye on vehicle document due dates and maintenance schedules. It is **not** an official, certified, or law-enforcement application, and it is **not** a replacement for any legal apps or official document proofs (such as government-issued digital wallets, registration certificates, insurance portals, or emission certificates).
>
> Always carry and verify your original/official documents as required by local law. The author is **not liable** for any misuse, non-intended use, missed deadlines, fines, legal issues, or damages resulting from the use of this repository or application.

---

## Overview

**GarageLog** (`v2.1.0`) is an offline-first Android application built with Kotlin and Jetpack Compose for tracking personal or family vehicles, document expiration dates, maintenance schedules, service history, and odometer readings.

## Screenshots

> *Note: The images below are UI mockups using fictional sample data.*

![GarageLog Dashboard and Vehicles](docs/screenshots/garagelog-dashboard-vehicles.jpg)

![GarageLog Documents and Vehicle Details](docs/screenshots/garagelog-documents-details.jpg)

## Key Features

- **Dashboard & Vehicle Showcase**
  - At-a-glance fleet summary cards for total vehicles, overdue items, and upcoming items.
  - Swipeable vehicle showcase carousel with vehicle imagery, registration badge, document/service status pills, overall status (`All caught up`, `Attention needed`, `Action required`), and odometer readout.
  - Quick access to expired/upcoming documents, overdue/upcoming maintenance, and recent service activity.
- **Vehicles & Odometer Tracking**
  - Searchable and category-filterable vehicle list (`Two-Wheeler`, `Car`, `Other Four-Wheeler`, `Electric Vehicle`).
  - Supports user-uploaded vehicle photos, optional opt-in Wikimedia Commons model image lookup, and bundled offline vector illustrations.
  - Odometer logging with validation and history tracking.
- **Document Management**
  - Track Insurance, PUCC, Registration Certificate, Road Tax, Fitness Certificate, and custom document categories.
  - Configurable "Expiring Soon" thresholds and local attachments.
- **Maintenance Schedules & Timeline**
  - Date-based, distance-based, or combined maintenance intervals.
  - Chronological maintenance timeline combining completed service records, upcoming/overdue schedules, and document renewals.
- **Portability & Backups**
  - Local ZIP backup and restore with manifest and SHA-256 integrity verification, plus optional password-encrypted backups (`PBKDF2WithHmacSHA256` + `AES-256-GCM`).
  - PDF report generation and UTF-8 CSV exports.
- **Reminders, Calendar & Widgets**
  - Daily WorkManager reminder checks and notifications.
  - Optional Android Calendar Provider sync for document expiries and date-based maintenance schedules.
  - Three home-screen widgets (Upcoming Reminders, Selected Vehicle Status, Compact Overdue Summary).

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Persistence:** Room (SQLite), Jetpack DataStore
- **Background Work:** WorkManager
- **Min SDK:** Android 8.0 (API 26) | **Target / Compile SDK:** Android 15 (API 35)

## Building from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/sahil-k-george/GarageLog.git
   cd GarageLog
   ```
2. Build the debug APK and run unit tests:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
   *(On Windows, use `.\gradlew.bat assembleDebug testDebugUnitTest`.)*
3. To build a signed release APK, configure `keystore.properties` in the project root (not tracked in git) and run:
   ```bash
   ./gradlew assembleRelease
   ```

## Installation

You can download the signed `app-release.apk` from the [GitHub Releases](https://github.com/sahil-k-george/GarageLog/releases) page and install it on an Android 8.0+ device.
