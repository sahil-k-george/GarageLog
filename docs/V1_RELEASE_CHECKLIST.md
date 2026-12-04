# V1 Release Checklist & Build Instructions

## 1. Pre-Release Checklist
- [x] All V1 features implemented (Vehicles, Documents, Maintenance, Odometer, Reminders, Dashboard, Settings)
- [x] Zero `INTERNET` permission in merged manifest
- [x] Room schema exported (`app/schemas/com.sahil.vehicletracker.data.local.db.VehicleDatabase/1.json`)
- [x] All 22 unit tests pass (`.\gradlew.bat testDebugUnitTest --no-daemon`)
- [x] Debug APK builds (`app/build/outputs/apk/debug/app-debug.apk`)
- [x] Release APK builds with R8 & resource shrinking (`app/build/outputs/apk/release/app-release-unsigned.apk`)
- [x] Release lint (`lintVitalRelease`) passes with zero errors
- [ ] Sign release APK / AAB with your release keystore
- [ ] Smoke-test on physical Android device (Android 8.0+ and Android 13+ notification permission flow)

---

## 2. Build & Signing Instructions

### Debug APK (Direct Install for Testing)
```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"
.\gradlew.bat assembleDebug --no-daemon
```
Output: `app\build\outputs\apk\debug\app-debug.apk`

Install on a connected device via ADB:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

### Signed Release APK / AAB
1. Generate a keystore (if you don't have one) using `keytool`.
2. Add a `signingConfigs` block in `app/build.gradle.kts` (reading credentials from `local.properties` or environment variables—never commit keystores or passwords).
3. Run:
```powershell
$env:GRADLE_USER_HOME = "$PWD\.gradle-home"
.\gradlew.bat assembleRelease bundleRelease --no-daemon
```
