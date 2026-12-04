# GarageLog — V1.5 / V2 Implementation Plan

This document outlines the phased implementation plan to extend GarageLog V1.0 into V1.5 and V2.0 while preserving all existing V1 data, Room schema compatibility, and local-first architecture.

---

## Phase 1: UI Redesign & Vehicle Visuals
- **Goals:** Premium automotive visual identity, Dashboard vehicle showcase/carousel, 3-tier vehicle image system (User-uploaded -> Optional online model image -> Bundled category illustrations), and UI polish across detail/document/maintenance screens.
- **Key Files:**
  - `VehicleEntity.kt` + Room Migration `1 -> 2` (add `photoSource` and `photoAttribution` columns; nullable/defaulted so V1 rows migrate cleanly).
  - `res/drawable/` vector illustrations for `TWO_WHEELER`, `CAR`, `OTHER_FOUR_WHEELER`, `ELECTRIC_VEHICLE`.
  - `data/remote/` (or `data/online/`) replaceable `VehicleImageProvider` interface + Wikimedia Commons (or similar attribution-friendly, keyless public API) implementation using `HttpURLConnection` / lightweight client, strictly opt-in.
  - `PreferencesManager.kt`: `onlineImageLookupEnabled: Boolean = false`.
  - `DashboardScreen.kt`, `VehicleDetailScreen.kt`, `AddEditVehicleScreen.kt`, `LocalImage.kt`, `Theme.kt`, `Type.kt`.
  - `AndroidManifest.xml`: Add `android.permission.INTERNET` (only used when user explicitly enables/triggers online image lookup).

## Phase 2: Legal & Informational Section
- **Goals:** Accessible Legal & Information section under Settings covering all 7 required pages.
- **Key Files:**
  - `SettingsScreen.kt` & `AppNavHost.kt`: Add navigation to Legal & Information hub and detail screens.
  - `ui/screens/settings/LegalScreens.kt` (or dedicated package `ui/screens/legal/`):
    1. Terms & Conditions
    2. Privacy Policy
    3. Application Disclaimer
    4. Credits & Acknowledgements
    5. Open-Source Licences (accurate list from `libs.versions.toml`)
    6. About the Application (app name, `BuildConfig.VERSION_NAME`, `BuildConfig.VERSION_CODE`, description, publisher placeholder)
    7. Contact & Support (placeholder contact channels clearly marked for publisher confirmation)

## Phase 3: Local Backup & Restore (with Optional Encryption)
- **Goals:** Complete, portable, local ZIP backup & staging-based restore with optional AES-GCM password protection.
- **Key Files:**
  - `DailyReminderWorker.kt`: Fix to reuse `AppContainer.database` singleton.
  - `data/backup/`: `BackupModels.kt` (manifest + snapshot DTOs), `BackupCrypto.kt` (PBKDF2WithHmacSHA256 + AES-256-GCM), `BackupManager.kt` (export ZIP via SAF, validate/decrypt/stage/restore in `@Transaction`).
  - `PreferencesManager.kt`: Store `lastBackupTimestampEpochMillis: Long?`.
  - `ui/screens/settings/BackupRestoreScreen.kt` & `BackupRestoreViewModel.kt`.
  - Unit tests for round-trip backup/restore, corrupted archives, and wrong password handling.

## Phase 4: PDF & CSV Exports
- **Goals:** Generate formatted PDF reports and RFC 4180 CSV exports using SAF and `FileProvider` sharing.
- **Key Files:**
  - `res/xml/file_paths.xml`: Add `<cache-path name="exports" path="exports/" />`.
  - `data/export/PdfReportGenerator.kt` (using `android.graphics.pdf.PdfDocument`).
  - `data/export/CsvExporter.kt` (UTF-8, proper escaping, consistent date/number formatting).
  - `ui/screens/export/ExportScreen.kt` & `ExportViewModel.kt` (accessible from Settings & Vehicle Detail).
  - Unit tests for CSV escaping, special characters, and PDF/report data assembly.

## Phase 5: Maintenance Timeline & Vehicle Status Overview
- **Goals:** Shared vehicle status summary (`All caught up`, `Attention needed`, `Action required`) and filterable chronological maintenance timeline.
- **Key Files:**
  - `domain/logic/VehicleStatusCalculator.kt`
  - `domain/logic/MaintenanceTimelineBuilder.kt`
  - Update `DashboardViewModel.kt`, `DashboardScreen.kt`, `VehicleDetailViewModel.kt`, `VehicleDetailScreen.kt`.
  - Unit tests for status aggregation, timeline ordering, and filtering.

## Phase 6: Android Calendar Integration
- **Goals:** Optional Android Calendar Provider integration with duplicate prevention and distance-only guardrails.
- **Key Files:**
  - `AndroidManifest.xml`: Add `READ_CALENDAR` and `WRITE_CALENDAR` permissions.
  - `CalendarEventMappingEntity.kt` + `CalendarMappingDao.kt` + Room Migration.
  - `data/calendar/CalendarSyncManager.kt`: Query calendars, create/update/delete events, handle missing provider or user-deleted events.
  - `PreferencesManager.kt`: Calendar sync enabled, target `calendarId`, selected categories, estimated-date opt-in for distance-only schedules.
  - `ui/screens/settings/CalendarSettingsScreen.kt` & `CalendarSettingsViewModel.kt`.

## Phase 7: Android Home-Screen Widgets
- **Goals:** Privacy-safe home-screen widgets (Upcoming Reminders, Selected Vehicle Status, Compact Overdue Items) backed by existing repositories.
- **Key Files:**
  - Evaluate `androidx.glance:glance-appwidget` vs `RemoteViews` during Phase 7 setup.
  - `ui/widget/` receivers, providers, and configuration activity (for Selected Vehicle widget).
  - `res/xml/*_widget_info.xml` + `AndroidManifest.xml` receiver declarations.
  - Hook widget refresh calls into repositories / `DailyReminderWorker`.

## Phase 8: Biometric Application Lock
- **Goals:** Optional AndroidX Biometric + device credential app lock.
- **Key Files:**
  - `gradle/libs.versions.toml` & `app/build.gradle.kts`: Add `androidx.biometric:biometric` (and `androidx.fragment:fragment-ktx` if needed).
  - `MainActivity.kt`: Change base class from `ComponentActivity` to `FragmentActivity`.
  - `security/AppLockManager.kt` & `PreferencesManager.kt` (`appLockEnabled`, `appLockTimeoutSeconds`).
  - Lock overlay / gate in `MainActivity` / `GarageLogAppShell`, exempting active SAF/external intents from immediate re-lock.

## Phase 9: Final Integration & Release Audit
- **Goals:** End-to-end verification across all V1 + V1.5 + V2 features, offline mode testing, manifest/permission/legal audit, updated launcher icon & splash screen, release APK/AAB, and final docs (`V1_5_V2_FINAL_AUDIT.md`, `V1_5_V2_RELEASE_NOTES.md`, `KNOWN_LIMITATIONS.md`).
