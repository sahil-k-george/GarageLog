# Implementation Roadmap

Each phase is independently verifiable, compiles cleanly, passes its tests, and updates `docs/DEVELOPMENT_STATUS.md` before moving to the next phase.

---

## Phase 0 — Product Planning & Architecture (Current Phase)
- **Objective:** Inspect environment, finalize architecture, DB schema, UI/UX spec, reminder strategy, and technical risks.
- **Deliverables:** `PRODUCT_REQUIREMENTS.md`, `TECHNICAL_ARCHITECTURE.md`, `DATABASE_SCHEMA.md`, `UI_UX_SPECIFICATION.md`, `IMPLEMENTATION_ROADMAP.md`, `TECHNICAL_DECISIONS.md`.
- **Gate:** User review & approval of open questions.

---

## Phase 1 — Project Foundation & Design System
- **Objective:** Bootstrap the Android Gradle project, configure dependencies, Room DB shell, DataStore, Navigation, and Material 3 Design System.
- **Tasks:**
  - Initialize Gradle project + Wrapper (`assembleDebug` working with local SDK & JDK).
  - Configure `AndroidManifest.xml` (no `INTERNET` permission).
  - Implement `AppTheme` (light/dark colors, typography, spacing, reusable status chips, cards, empty states).
  - Set up `VehicleDatabase` with all entities, DAOs, TypeConverters, and pre-population callback.
  - Set up `PreferencesManager` (DataStore) and `AppContainer`.
  - Build 4-tab navigation shell + Settings route.
- **Verification:** `./gradlew assembleDebug`, unit tests for DB creation & DataStore defaults, theme/navigation smoke check.

---

## Phase 2 — Vehicle Management
- **Objective:** Full CRUD for vehicles + local vehicle photo + cascade-safe deletion.
- **Tasks:**
  - `VehicleRepository` & `AttachmentManager` (vehicle photo copy/delete).
  - `VehicleListScreen`, `AddEditVehicleScreen`, `VehicleDetailScreen` (Overview & Details sections).
  - Deletion confirmation dialog with child-record impact summary.
  - Dashboard vehicle strip integration.
- **Verification:** Unit tests for `VehicleRepository` & validation; Room DAO instrumented/Robolectric tests for CRUD & cascade delete; `./gradlew testDebugUnitTest assembleDebug`.

---

## Phase 3 — Documents & Renewals
- **Objective:** Local document records, SAF PDF/image attachments, custom document types, and dynamic expiry status.
- **Tasks:**
  - `DocumentStatusCalculator` (unit-tested pure domain logic).
  - `DocumentRepository` & `AttachmentManager` (PDF/image SAF copy, MIME validation, `FileProvider` viewing, missing-file handling).
  - `DocumentListScreen`, `AddEditDocumentScreen`, `DocumentDetailScreen`, `DocumentTypesScreen`.
  - Vehicle Detail "Documents" tab integration.
- **Verification:** Unit tests for `DocumentStatusCalculator` (Active, ExpiringSoon, Expired, leap-year/boundary dates), attachment copy/missing-file tests, build & UI verification.

---

## Phase 4 — Maintenance Management & Odometer
- **Objective:** Combined & component-level maintenance schedules (date, distance, combined), service history, receipt attachments, and odometer tracking.
- **Tasks:**
  - `MaintenanceDueCalculator` & `OdometerValidator` (pure domain logic).
  - `MaintenanceRepository` & `OdometerRepository` with Room `@Transaction` for logging service + updating schedule + updating odometer.
  - `MaintenanceOverviewScreen`, `MaintenanceScheduleConfigScreen`, `AddEditMaintenanceRecordScreen`, `MaintenanceDetailScreen`, `MaintenanceCategoriesScreen`, `OdometerManagementScreen`.
  - Vehicle Detail "Maintenance" & "History" tabs integration.
- **Verification:** Unit tests for Date-only, Distance-only, Combined (whichever comes first), `NeedsOdometer`, and `OdometerValidator` edge cases.

---

## Phase 5 — Reminder & Notification Engine
- **Objective:** Reliable offline WorkManager scheduling, deduplicated notifications, deep links, and boot/time-change recovery.
- **Tasks:**
  - `NotificationHelper` (channels, deep-link `PendingIntent`s, vehicle-specific copy).
  - `DailyReminderWorker` & `ReminderScheduler`.
  - `BootCompletedReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`).
  - `NotificationPreferencesScreen` + Android 13+ `POST_NOTIFICATIONS` permission flow.
  - Trigger rescheduling on document/schedule/record/odometer/preference changes.
- **Verification:** Unit tests for reminder trigger & deduplication logic; WorkManager `TestListenableWorkerBuilder` tests; manifest & permission check.

---

## Phase 6 — Dashboard & Feature Integration
- **Objective:** Unified Dashboard, consistent cross-screen status calculation, search/filtering, and UI/UX polish.
- **Tasks:**
  - Full `DashboardScreen` backed by live Room `Flow`s (vehicles count, expired/expiring docs, overdue/upcoming maintenance, recent activity).
  - Cross-screen search & status/vehicle/category filters.
  - Consistency audit across Dashboard, Vehicle Detail, Lists, and Notifications.
  - Accessibility, empty states, loading/error states, and Settings polish.
- **Verification:** End-to-end integration tests across repositories/ViewModels; full UI review.

---

## Phase 7 — Final QA, Security, Performance & Release Prep
- **Objective:** Comprehensive verification, offline/privacy audit, performance check, and release build.
- **Tasks:**
  - Inspect merged `AndroidManifest.xml` to confirm zero network permissions/SDKs.
  - Database migration verification (`exportSchema` check).
  - ProGuard / R8 release build (`assembleRelease` / `bundleRelease` instructions).
  - App icon, app name, versioning, privacy note, and installation guide.
- **Verification:** Clean build, full unit test suite pass, release build verification.

---

## Final Audit (Post-Phase 7)
- Independent audit producing `docs/FINAL_AUDIT_REPORT.md`, `docs/KNOWN_LIMITATIONS.md`, and `docs/V1_RELEASE_CHECKLIST.md`.
