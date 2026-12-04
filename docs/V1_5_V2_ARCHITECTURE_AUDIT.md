# GarageLog — V1.5 / V2 Architecture Audit (Phase 0)

**Audit Date:** 2026-12-04  
**Project:** GarageLog (`com.sahil.vehicletracker`)  
**Current Version:** `1.0.0` (`versionCode = 1`)  
**Scope:** Complete inspection of V1 codebase, database schema, storage, background workers, UI/navigation, permissions, dependencies, and compatibility with V1.5 / V2 requirements.

---

## 1. Repository & Build Baseline

- **Git Status:** Clean working tree on branch `master` (untracked initial V1 project files, no prior commits).
- **Build Toolchain:**
  - Gradle `9.3.1` | AGP `9.1.0` | Kotlin `2.2.10` | KSP `2.2.10-2.0.2`
  - `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`
  - Compose BOM `2025.02.00` (Material 3 + Material Icons Extended)
  - Room `2.7.0` (`exportSchema = true`, schema `1.json` present under `app/schemas/`)
  - DataStore Preferences `1.1.3`
  - WorkManager `2.10.0`
  - Coroutines `1.10.1`
  - Testing: JUnit `4.13.2`, Robolectric `4.14.1`, `androidx.room:room-testing`, `androidx.work:work-testing`
- **Baseline Verification:** **PASS** — `.\gradlew.bat assembleDebug` succeeded and `.\gradlew.bat testDebugUnitTest --rerun-tasks` executed 22 tests across 10 test suites (`DailyReminderWorkerTest`, `DashboardViewModelTest`, `DocumentRepositoryTest`, `DocumentStatusCalculatorTest`, `MaintenanceDueCalculatorTest`, `MaintenanceRepositoryTest`, `OdometerValidatorTest`, `ReminderEvaluatorTest`, `VehicleDatabaseTest`, `VehicleRepositoryTest`) with 0 failures, 0 errors, and 0 skipped.

---

## 2. Existing V1 Architecture & Functionality

### 2.1 Application Layering
GarageLog uses a clean single-module (`:app`) **MVVM + Repository + Domain Logic** architecture with manual dependency injection (`AppContainer` instantiated in `VehicleTrackerApp`):
- **DI (`di/AppContainer.kt`):** Lazy singletons for `VehicleDatabase`, `PreferencesManager`, `AttachmentManager`, `ReminderScheduler`, and 4 repositories (`VehicleRepository`, `DocumentRepository`, `MaintenanceRepository`, `OdometerRepository`).
- **Database (`data/local/db/`):** Room database `garagelog.db` (version 1) with 9 entities:
  1. `vehicles` (`VehicleEntity`)
  2. `document_types` (`DocumentTypeEntity`)
  3. `vehicle_documents` (`VehicleDocumentEntity`, FK -> `vehicles` CASCADE, `document_types` RESTRICT)
  4. `attachments` (`AttachmentEntity`, FK -> `vehicle_documents` CASCADE, `maintenance_records` CASCADE)
  5. `maintenance_categories` (`MaintenanceCategoryEntity`)
  6. `maintenance_schedules` (`MaintenanceScheduleEntity`, FK -> `vehicles` CASCADE, `maintenance_categories` RESTRICT, unique `(vehicleId, categoryId)`)
  7. `maintenance_records` (`MaintenanceRecordEntity`, FK -> `vehicles` CASCADE, `maintenance_categories` RESTRICT)
  8. `odometer_readings` (`OdometerReadingEntity`, FK -> `vehicles` CASCADE)
  9. `reminder_logs` (`ReminderLogEntity`, unique `(targetType, targetId, triggerKey)`)
- **Migrations:** None yet (currently at schema version 1).
- **Preferences (`PreferencesManager.kt`):** Jetpack DataStore (`user_preferences`) storing theme mode, distance unit (`KM`/`MILES`), document/maintenance reminder lead times, thresholds, and preferred reminder hour.
- **Attachment Storage (`AttachmentManager.kt`):** Copies SAF `OpenDocument` URIs into app-private `filesDir/attachments/{vehicles,documents,receipts}/<uuid>.<ext>`, enforcing a 25 MB limit and MIME allowlist (`image/jpeg`, `image/jpg`, `image/png`, `image/webp`, `application/pdf`). Exposes files via `FileProvider` (`${applicationId}.fileprovider`, `res/xml/file_paths.xml`).
- **Domain Logic (`domain/logic/`):**
  - `DocumentStatusCalculator`: Evaluates `ACTIVE`, `EXPIRING_SOON`, `EXPIRED`.
  - `MaintenanceDueCalculator`: Evaluates `DATE_ONLY`, `DISTANCE_ONLY`, `COMBINED` schedules into `OK`, `DUE_SOON`, `OVERDUE`, `NEEDS_ODOMETER`, `PAUSED`.
  - `OdometerValidator`: Validates monotonically non-decreasing readings.
  - `ReminderEvaluator`: Generates `PendingReminder`s with deduplication keys.
- **Background Workers (`worker/`):**
  - `DailyReminderWorker` (CoroutineWorker) scheduled daily via `ReminderScheduler` (`WorkManager`) and triggered immediately on data/preference changes.
  - `BootCompletedReceiver` reschedules on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`.
- **UI & Navigation (`ui/`):**
  - Single-Activity (`MainActivity : ComponentActivity`) with `enableEdgeToEdge()`, `GarageLogTheme` (Steel Blue / Slate Material 3 Light & Dark + `LocalSemanticColors`).
  - `AppNavHost.kt` (`GarageLogAppShell`) with 4 bottom-nav tabs (`Dashboard`, `Vehicles`, `Documents`, `Service`) + 12 detail/form/settings routes (16 screens total).

### 2.2 Existing Permissions
- Source `AndroidManifest.xml`: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.
- **No `INTERNET` permission** in V1.

---

## 3. Compatibility Assessment for V1.5 / V2

| Phase / Feature | Compatibility | Key Findings & Required Adjustments |
|---|---|---|
| **Phase 1: UI Redesign & Vehicle Visuals** | **High** | `VehicleEntity.photoPath` + `VehicleAvatar` already support local images with fallback icons. Need bundled generic vector/drawable illustrations per `VehicleCategory`, carousel/showcase on Dashboard, and optional opt-in online vehicle-model image retrieval (requires adding `INTERNET` permission, strictly gated behind user opt-in and transmitting only `manufacturer` + `model` + `category`). |
| **Phase 2: Legal & Informational Section** | **High** | `SettingsScreen` currently has only a static privacy card. Easy to add a Legal & Information hub and 7 dedicated screens. Open-source licences must reflect actual `libs.versions.toml` dependencies; legal entity/contact fields will use clear publisher placeholders. |
| **Phase 3: Local Backup & Restore (incl. Encrypted)** | **High** | Room + DataStore + `filesDir/attachments/` are cleanly isolated. **Finding:** `DailyReminderWorker` currently calls `VehicleDatabase.create(applicationContext)` directly instead of `AppContainer.database`; must be unified to a single DB instance before implementing DB restore. Built-in Android JCA (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) avoids heavy crypto dependencies. |
| **Phase 4: PDF & CSV Exports** | **High** | Android's built-in `android.graphics.pdf.PdfDocument` (API 19+) and pure Kotlin RFC 4180 CSV writer require zero external libraries. Need to add `cache-path` for `exports/` in `res/xml/file_paths.xml` for `FileProvider` sharing alongside SAF `CreateDocument`. |
| **Phase 5: Maintenance Timeline & Vehicle Status** | **High** | `DocumentStatusCalculator` and `MaintenanceDueCalculator` are already pure and shared. Need a new `VehicleStatusCalculator` (no numeric health score) and `MaintenanceTimelineBuilder` consumed identically by Dashboard and `VehicleDetailScreen`. |
| **Phase 6: Android Calendar Integration** | **Medium-High** | Requires optional `READ_CALENDAR` / `WRITE_CALENDAR` runtime permissions and a new Room table (`calendar_event_mappings`) via DB migration to track external event IDs and prevent duplicates. Distance-only maintenance must not get fabricated dates unless explicitly enabled. |
| **Phase 7: Home-Screen Widgets** | **High** | Can use Jetpack Glance (`glance-appwidget`) or `RemoteViews` consuming `AppContainer` repositories directly. Must omit sensitive document numbers/attachments from widget surfaces. |
| **Phase 8: Biometric Application Lock** | **Medium** | **Critical Finding:** `MainActivity` currently extends `ComponentActivity`, whereas `androidx.biometric.BiometricPrompt` requires `FragmentActivity`. `MainActivity` must be updated to extend `FragmentActivity`. Must also handle SAF/FileProvider external intents so returning from file pickers doesn't lock the user out unexpectedly. |

---

## 4. Architectural Limitations & Risks Identified

1. **Duplicate `RoomDatabase` Instantiation in `DailyReminderWorker`:**
   - `DailyReminderWorker.kt:31` calls `VehicleDatabase.create(applicationContext)` when `dbOverride == null` instead of reusing `(applicationContext as VehicleTrackerApp).container.database`. In V1.5/V2 (especially during backup restore and widget updates), multiple Room instances in one process risk stale invalidation trackers and SQLite lock contention. **Fix:** Use `AppContainer.database` when `applicationContext is VehicleTrackerApp`.
2. **`MainActivity` Base Class for BiometricPrompt:**
   - `ComponentActivity` cannot host `BiometricPrompt`. **Fix:** Switch `MainActivity` to `FragmentActivity` (via `androidx.fragment:fragment-ktx` or `androidx.biometric:biometric` transitive dependency) in Phase 8.
3. **Manifest `allowBackup="true"` Interaction with App Lock & Encrypted Backups:**
   - `AndroidManifest.xml` currently has `android:allowBackup="true"`. We should review whether Android Auto Backup behavior should be documented or configured in `KNOWN_LIMITATIONS.md` / Privacy Policy.
4. **KSP + AGP 9.1.0 Flag:**
   - `gradle.properties` uses `android.disallowKotlinSourceSets=false` for KSP `2.2.10-2.0.2` compatibility. New dependencies using KSP or Compose must be verified against Kotlin `2.2.10` and Compose BOM `2025.02.00`.
5. **Offline-First & Permission Discipline:**
   - Adding `INTERNET` (Phase 1) and `READ_CALENDAR` / `WRITE_CALENDAR` (Phase 6) changes the app's zero-network/minimal-permission profile. Every external capability must be strictly opt-in, clearly disclosed in the UI and Privacy Policy, and never block core offline functionality.

---

## 5. Proposed Implementation Sequence

1. **Phase 1:** UI Redesign & Vehicle Visuals (Dashboard showcase/carousel, bundled vehicle illustrations, optional opt-in online image retrieval, UI polish).
2. **Phase 2:** Legal & Informational Section (Terms, Privacy Policy, Disclaimer, Credits, Open-Source Licences, About, Contact & Support).
3. **Phase 3:** Local Backup & Restore (ZIP + manifest + SHA-256 integrity, staging-based transactional restore, optional AES-GCM + PBKDF2 password encryption; also fix `DailyReminderWorker` DB singleton).
4. **Phase 4:** PDF & CSV Exports (Vehicle info, maintenance history, document expiry, summary & date-range PDFs; tabular CSVs; SAF + FileProvider sharing).
5. **Phase 5:** Maintenance Timeline & Vehicle Status Overview (Shared `VehicleStatusCalculator`, chronological timeline with filters, Dashboard & `VehicleDetailScreen` consistency).
6. **Phase 6:** Android Calendar Integration (Calendar Provider, runtime permissions, `calendar_event_mappings` DB migration, sync preferences, disconnect/cleanup).
7. **Phase 7:** Android Home-Screen Widgets (Upcoming reminders, selected vehicle status, compact overdue items; privacy-safe, data-change refresh).
8. **Phase 8:** Biometric Application Lock (`FragmentActivity` migration, AndroidX Biometric + device credential fallback, background timeout handling).
9. **Phase 9:** Final Integration & Release Audit (Full regression, offline verification, manifest/permission audit, legal audit, app icon & splash screen, release AAB/APK, final docs).
