# Technical Architecture

**Project:** Offline Vehicle Management Android Application  
**Architecture Pattern:** MVVM (Model–View–ViewModel) + Repository Pattern + Clean Modular Layers  
**UI Framework:** Jetpack Compose + Material 3  
**Persistence:** Room (SQLite) + Jetpack DataStore + App-Private File Storage

---

## 1. High-Level Layering

The application follows unidirectional data flow (UDF) across three clear layers inside a single `:app` Gradle module (kept cleanly separated by packages to avoid unnecessary multi-module build complexity in V1 while remaining easy to split later):

```
┌───────────────────────────────────────────────────────────┐
│                      UI Layer (Compose)                   │
│  Screens • Reusable Components • Navigation • M3 Theme    │
└─────────────────────────┬─────────────────────────────────┘
                          │ StateFlow<UiState> / Events
┌─────────────────────────▼─────────────────────────────────┐
│                   ViewModel & Domain Layer                │
│  ViewModels • Status Evaluators • Schedule Calculators    │
└─────────────────────────┬─────────────────────────────────┘
                          │ Suspend / Flow
┌─────────────────────────▼─────────────────────────────────┐
│                       Data Layer                          │
│  Repositories • Room DAOs • DataStore • AttachmentStore   │
└─────────────────────────┬─────────────────────────────────┘
                          │
┌─────────────────────────▼─────────────────────────────────┐
│                  System & Background Layer                │
│  WorkManager Workers • NotificationHelper • BootReceiver  │
└───────────────────────────────────────────────────────────┘
```

---

## 2. Package Structure

```text
com.sahil.vehicletracker
├── VehicleTrackerApp.kt              # Application class (AppContainer, NotificationChannels)
├── MainActivity.kt                   # Single-Activity host, edge-to-edge, NavHost
├── di/
│   └── AppContainer.kt               # Manual dependency injection container & ViewModel factories
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   ├── VehicleDatabase.kt    # RoomDatabase, TypeConverters, Prepopulate Callback, Migrations
│   │   │   ├── entities/             # @Entity classes
│   │   │   └── dao/                  # @Dao interfaces
│   │   ├── datastore/
│   │   │   └── PreferencesManager.kt # Jetpack DataStore wrapper
│   │   └── files/
│   │       └── AttachmentManager.kt  # SAF copy, MIME validation, FileProvider URI, safe delete
│   └── repository/
│       ├── VehicleRepository.kt
│       ├── DocumentRepository.kt
│       ├── MaintenanceRepository.kt
│       └── OdometerRepository.kt
├── domain/
│   ├── model/                        # Domain enums & computed status models (DocumentStatus, DueStatus)
│   └── logic/
│       ├── DocumentStatusCalculator.kt
│       ├── MaintenanceDueCalculator.kt
│       └── OdometerValidator.kt
├── worker/
│   ├── ReminderScheduler.kt          # Enqueues/cancels WorkManager jobs
│   ├── DailyReminderWorker.kt        # Periodic worker evaluating due/overdue documents & maintenance
│   ├── BootCompletedReceiver.kt      # Reschedules reminders after reboot / app update / time change
│   └── NotificationHelper.kt         # Builds & posts notifications with deep links
└── ui/
    ├── theme/                        # Color, Typography, Shape, Spacing, Theme
    ├── components/                   # Reusable cards, status chips, empty states, pickers, dialogs
    ├── navigation/                   # Routes (type-safe / sealed), BottomBar, AppNavHost
    └── screens/
        ├── dashboard/
        ├── vehicles/                 # List, Add/Edit, Detail (with tabs)
        ├── documents/                # List, Add/Edit, Detail, Category Manager
        ├── maintenance/              # Overview, Schedule Config, Add/Edit Record, Category Manager
        ├── odometer/                 # Odometer History & Update Sheet/Screen
        └── settings/                 # App Settings & Notification Preferences
```

---

## 3. Core Architectural Principles

1. **Single Source of Truth:**
   - Room is the single source of truth for all vehicle, document, maintenance, odometer, and notification-log data.
   - DataStore is the single source of truth for user preferences (theme, distance unit, reminder lead times, notification toggles).
   - UI never holds mutable domain state; ViewModels expose immutable `StateFlow` objects derived via `combine` / `stateIn` from Repository `Flow`s.

2. **Consistent Status Calculation:**
   - Document expiry status (`Active`, `ExpiringSoon`, `Expired`) and Maintenance due status (`Ok`, `DueSoon`, `Overdue`, `NeedsOdometer`) are computed by pure, unit-tested domain calculators (`DocumentStatusCalculator`, `MaintenanceDueCalculator`).
   - Both the UI (Dashboard, Lists, Detail screens) and `DailyReminderWorker` call the exact same domain calculators so statuses never contradict each other.

3. **Transactional Data Integrity:**
   - Complex operations (e.g., completing a maintenance record + updating the schedule + optionally inserting an odometer reading; deleting a vehicle + cleaning up its attachment files) use Room `@Transaction` blocks.
   - File deletion for attachments happens *after* the DB transaction succeeds, ensuring DB records are never left pointing to deleted files if a transaction rolls back.

4. **Offline-First & Zero Network:**
   - No `INTERNET` permission in `AndroidManifest.xml`.
   - No Retrofit, OkHttp, Firebase, or remote SDKs.
   - Image loading uses local file decoding / lightweight Coil (if used, configured strictly for local `File`/`Uri` without network fetcher) or native `BitmapFactory` / `ImageDecoder` on `Dispatchers.IO`.

---

## 4. Reminder & Notification Architecture

- **Primary Mechanism:** `WorkManager` `PeriodicWorkRequest` running once every 24 hours (with a flex window or initial delay targeting the user's preferred reminder hour, e.g., 09:00 local time).
- **Immediate Evaluation:** A `OneTimeWorkRequest` (debounced/unique) is enqueued whenever:
  - A document is added or edited.
  - A maintenance schedule is configured or a record is completed.
  - An odometer reading is updated (to immediately evaluate distance-based thresholds).
  - Reminder preferences change.
- **Deduplication (`ReminderLogEntity`):**
  - To prevent spamming the user when `DailyReminderWorker` runs or when the odometer is updated multiple times, a `reminder_logs` table records `(targetType, targetId, triggerKey, sentAtEpochMillis)`.
  - Example `triggerKey`s: `"DOC_ADVANCE_7"`, `"DOC_DUE"`, `"DOC_OVERDUE_2026-12-04"`, `"MAINT_DIST_SOON"`, `"MAINT_DATE_DUE"`.
  - When a document's expiry date is renewed or a maintenance item is completed, old `reminder_logs` for that target are cleared so the next cycle can notify normally.
- **Device Restart & Time Changes:**
  - `BootCompletedReceiver` listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, and `TIME_SET`, ensuring the `PeriodicWorkRequest` is scheduled and running an immediate check if needed.
- **Honest Delivery Semantics:**
  - Uses WorkManager rather than `SCHEDULE_EXACT_ALARM`, respecting Android's battery optimization and background execution rules. Notifications are delivered reliably within the user's preferred window, not guaranteed to the exact second.

---

## 5. Attachment Management Strategy

- **Selection:** Android Storage Access Framework (`ActivityResultContracts.OpenDocument`) filtered to `application/pdf`, `image/jpeg`, `image/png`, `image/webp`.
- **Storage:** Selected files are copied into `context.filesDir/attachments/` organized by subfolder (`vehicles/`, `documents/`, `receipts/`) using a UUID filename to prevent collisions.
- **Size & Type Validation:** Reject unsupported MIME types with a clear message; enforce a reasonable per-file warning/limit (e.g., 25 MB) to protect local storage.
- **Viewing:**
  - Images can be previewed in-app (zoomable dialog/screen) or opened externally.
  - PDFs are opened via `Intent(Intent.ACTION_VIEW)` using `FileProvider` (`androidx.core.content.FileProvider`) with `FLAG_GRANT_READ_URI_PERMISSION`, handling `ActivityNotFoundException` gracefully if no PDF viewer is installed.
- **Missing File Resilience:** Before opening or previewing, `AttachmentManager` verifies `file.exists() && file.canRead()`. If missing, UI displays an actionable "Attachment file unavailable" state rather than crashing.
