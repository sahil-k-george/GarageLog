# Known Limitations — GarageLog V2.0.0

1. **Notification Delivery Timing:** Reminders are scheduled via `WorkManager` rather than exact alarms. Devices with aggressive OEM battery optimization may defer daily checks until exiting Doze mode.
2. **External PDF Viewer Requirement:** Attached PDFs and exported PDFs are opened/shared via Android's `Intent.ACTION_VIEW` / `Intent.ACTION_SEND` using `FileProvider`; an external PDF viewer app is required to view PDFs on-device.
3. **Biometric Application Lock Not Included:** Phase 8 (Biometric App Lock) was skipped per user request; rely on your device's OS-level lock screen for device access protection.
4. **Calendar Sync & Distance-Only Schedules:** Distance-only maintenance schedules do not receive calendar dates unless the user explicitly enables estimated-date calendar placeholders. Calendar synchronisation across devices depends on the user's device calendar provider.
5. **Online Image Lookup Availability:** Optional Wikimedia Commons image lookup requires internet connectivity when triggered and falls back to bundled generic illustrations when offline or unavailable.
6. **Legal Placeholders:** Publisher name, support email, website URL, business address, and governing jurisdiction in `LegalDocuments.kt` are placeholders awaiting publisher confirmation and legal review.
7. **Live Device Verification Pending:** All 39 automated tests ran under JVM/Robolectric; physical device/emulator smoke testing should be completed before public distribution.
