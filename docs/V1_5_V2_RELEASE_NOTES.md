# GarageLog V2.0.0 — Release Notes

**Version:** `2.0.0` (`versionCode = 2`)  
**Min SDK:** Android 8.0 (API 26) | **Target SDK:** Android 35

---

## What's New in V1.5 / V2.0

### Visuals & Dashboard Redesign
- **Vehicle Showcase Carousel:** Redesigned Dashboard with a swipeable vehicle showcase displaying hero visuals, registration plate badges, document/maintenance status pills, overall status, and odometer readouts.
- **3-Tier Vehicle Imagery:** Supports user-uploaded photos (priority), optional opt-in Wikimedia Commons model image lookup with attribution, and bundled automotive vector illustrations as offline fallback.
- **Updated Icon & Splash Screen:** Refined GarageLog launcher icon and light/dark Android 12+ splash screen.

### Vehicle Status & Maintenance Timeline
- **Consistent Vehicle Status Overview:** Shared status evaluation (`All caught up`, `Attention needed`, `Action required`) across Dashboard and Vehicle Details based strictly on entered records.
- **Chronological Maintenance Timeline:** Filterable timeline combining completed service records, upcoming/overdue schedules, and document renewals by state, category, and date range.

### Portability: Backup, Restore & Exports
- **Local ZIP Backup & Restore:** Versioned ZIP archives with manifest & SHA-256 integrity checks, staging-based transactional restore, and rollback protection.
- **Optional Encrypted Backups:** Password-protected backups using `PBKDF2WithHmacSHA256` + `AES-256-GCM`.
- **PDF & CSV Exports:** Generate formatted PDF reports (Vehicle Summary, Vehicle Info, Maintenance History, Document Expiry) and UTF-8 CSV spreadsheets via Storage Access Framework or `FileProvider` sharing.

### Productivity & Legal
- **Optional Android Calendar Integration:** Sync document expiries and date-based maintenance schedules to your chosen device calendar via Android Calendar Provider.
- **Home-Screen Widgets:** Three privacy-safe widgets (Upcoming Reminders, Selected Vehicle Status, Compact Overdue Summary) with day/night theming and deep-link navigation.
- **Legal & Information Section:** Dedicated hub under Settings with Terms & Conditions, Privacy Policy, Disclaimer, Credits, Open-Source Licences, About, and Support.

---

## Installation Instructions
- **Debug APK (for testing):** `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- **Release Distribution:** Sign `app/build/outputs/apk/release/app-release-unsigned.apk` or `app/build/outputs/bundle/release/app-release.aab` with your release keystore before distribution.
