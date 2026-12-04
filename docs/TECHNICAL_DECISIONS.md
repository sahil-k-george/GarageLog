# Technical Decisions & Risk Register

**Project:** Offline Vehicle Management Android Application  
**Last Updated:** Phase 0 Planning

---

## 1. Environment Findings & Critical Build Decision

During workspace inspection (`c:\Users\sahil\ANTIGRAVITY_PROJECTS\vehicle_tracker`), the following environment state was observed:
- **Workspace:** Empty directory (no existing source code, no `.git` repo).
- **JDK Installed:** Eclipse Temurin OpenJDK **25.0.3+9-LTS** (`JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.3.9-hotspot\`). No JDK 17 or JDK 21 is currently installed on the machine.
- **Android SDK:** Present at `%LOCALAPPDATA%\Android\Sdk` with platforms `android-34`, `android-35`, `android-37.0` and build-tools `34.0.0`, `36.0.0`, `37.0.0`. `ANDROID_HOME` is not set as an environment variable (will be configured via `local.properties`).
- **Gradle / Devices:** No global `gradle` binary installed (Gradle Wrapper will be used). No ADB devices/emulators currently connected.

### Decision TD-01: JDK 25 vs. Gradle / AGP Compatibility
- **Risk:** Gradle 8.x does not support running on JDK 25 (Gradle 8.13 maxes out at JDK 23).
- **Options:**
  1. **Recommended:** Use **Gradle 9.x** + **AGP 8.9+ / 9.x** (with `jvmTarget = 17` for Android bytecode), OR install **JDK 17 / JDK 21** (e.g., via `winget` or Android Studio JBR) and use standard **Gradle 8.11.1 + AGP 8.7.3**.
  2. Configure Gradle Java Toolchains if needed.
- **Action Required:** Confirm with user before Phase 1 whether installing JDK 17/21 alongside JDK 25 is acceptable if Gradle 8.x is preferred, or if we should target Gradle 9.x.

---

## 2. Architecture & Library Decisions

### Decision TD-02: Manual DI (`AppContainer`) vs. Hilt
- **Choice:** Manual Dependency Injection via `AppContainer` + `ViewModelProvider.Factory`.
- **Rationale:** The app has a single module, 4 repositories, and ~10 ViewModels. Manual DI avoids KSP/Hilt annotation-processing build overhead, eliminates Hilt/JDK-25 compatibility risks, and keeps the dependency graph completely transparent and easy to test. Can be migrated to Hilt in the future if the app grows significantly.

### Decision TD-03: SDK Versions
- **`minSdk = 26` (Android 8.0):** Provides native `java.time` (`LocalDate`), native `NotificationChannel`, and modern `WorkManager` support without core library desugaring. Covers >95% of active Android devices.
- **`compileSdk = 35` / `targetSdk = 35` (Android 15):** Installed locally (`android-35`), stable, and fully supported by current Jetpack Compose & Material 3 BOMs.

### Decision TD-04: Strictly Offline Image & PDF Handling
- **Choice:** Native `BitmapFactory` / `ImageDecoder` (wrapped in a lightweight `rememberLocalImageBitmap` helper on `Dispatchers.IO` with LRU memory cache) OR Coil 2/3 with zero network dependencies (`coil-compose` without `coil-network-*`).
- **Rationale:** Using `ImageDecoder`/`BitmapFactory` or offline-only Coil ensures zero `INTERNET` permission leakage. We will inspect the merged `AndroidManifest.xml` in Phase 7 to guarantee `android.permission.INTERNET` is absent.

### Decision TD-05: Reminder Scheduling (`WorkManager` vs. `AlarmManager`)
- **Choice:** `WorkManager` (`PeriodicWorkRequest` every 24h + `OneTimeWorkRequest` on data/odometer/preference changes + `BootCompletedReceiver`).
- **Rationale:** Vehicle documents and maintenance reminders are day-granularity and distance-granularity events, not second-exact alarms. Using `WorkManager` avoids requesting `SCHEDULE_EXACT_ALARM` (which triggers Play Store policy scrutiny and user permission prompts on Android 13+) and survives device reboots cleanly.
- **Trade-off:** Android Doze / OEM battery savers (Xiaomi, Samsung, OnePlus) may defer background work by a few hours. We will document this honestly in app settings and never promise exact-minute delivery.

### Decision TD-06: Single-Module Structure
- **Choice:** Single `:app` module with strict package boundaries (`data`, `domain`, `ui`, `worker`, `di`).
- **Rationale:** Faster Gradle syncs and simpler navigation/DI for V1 without sacrificing clean architecture.

---

## 3. Permissions Strategy

Only two manifest permissions are required:
1. `android.permission.POST_NOTIFICATIONS` (runtime permission on Android 13+ / API 33+, requested contextually with an explanation dialog, never blocking app usage if denied).
2. `android.permission.RECEIVE_BOOT_COMPLETED` (normal permission, auto-granted, used by `BootCompletedReceiver` to ensure WorkManager scheduling remains active after reboot).

**Explicitly Excluded:** `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `SCHEDULE_EXACT_ALARM`, `CAMERA` (unless user later requests in-app camera capture; V1 uses SAF `OpenDocument`).

---

## 4. Technical Risks & Edge Cases

| Risk / Edge Case | Impact | Mitigation |
|---|---|---|
| **OEM Battery Optimization** | Delayed notifications on aggressive OEMs | Use `WorkManager` daily check + evaluate on every app foreground open (`ProcessLifecycleOwner` / `MainActivity.onStart`) so statuses & overdue alerts are always accurate when opened. |
| **Odometer Typo / Lower Reading** | Corrupts distance-based maintenance schedules | Validate `newReading >= latestValidReading`. If lower, block by default and offer an explicit "Correct previous reading" flow rather than silently accepting invalid data. |
| **Vehicle with No Odometer** | Division/subtraction errors on distance schedules | Domain calculator returns `NeedsOdometer` status; UI prompts user to enter initial odometer instead of showing negative/bogus remaining km. |
| **Missing / Corrupted Attachment** | Crash when opening PDF or rendering image | Always check `file.exists() && file.canRead()` before opening; catch `ActivityNotFoundException` when launching external PDF viewer and show a helpful snackbar. |
| **System Clock / Timezone Change** | Missed or premature date reminders | Store calendar dates as timezone-independent `EpochDay`; listen to `TIME_SET` and `TIMEZONE_CHANGED` to trigger `OneTimeWorkRequest` re-evaluation. |
| **Orphaned Attachment Files** | Wasted device storage | Delete physical files *only after* Room `@Transaction` commit succeeds; provide a "Storage & Cache" info row in Settings. |
