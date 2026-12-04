# GarageLog — V1.5 / V2 Technical Decisions

## TD-1: Online Vehicle Image Retrieval Provider (Phase 1)
- **Decision:** Define a replaceable `VehicleImageProvider` interface in the data layer. Implement it against a keyless, attribution-friendly public API (e.g., Wikimedia Commons MediaWiki API) using standard `java.net.HttpURLConnection` + `org.json.JSONObject` (zero heavy HTTP SDKs).
- **Rationale:** Avoids hardcoded API keys, avoids scraping arbitrary websites, respects open licensing with attribution stored alongside the vehicle, and keeps APK size small. Strictly opt-in and never transmits registration numbers, notes, or document data—only `manufacturer` + `model` (+ category keyword). Downloaded images are cached locally via `AttachmentManager` so they continue working offline.

## TD-2: Backup Serialization & Encryption (Phase 3)
- **Decision:**
  - **Container:** Standard `java.util.zip.ZipOutputStream` / `ZipInputStream` containing `manifest.json`, `data.json`, and `attachments/...`.
  - **JSON:** Built-in `org.json` (or `kotlinx-serialization-json` if preferred; `org.json` adds zero dependencies and zero R8/ProGuard surface).
  - **Encryption:** Optional password-based encryption using JCA `PBKDF2WithHmacSHA256` (210,000 iterations, 16-byte random salt) deriving a 256-bit AES key for `AES/GCM/NoPadding` (12-byte random IV, 128-bit auth tag).
- **Rationale:** Built into Android API 26+ (Conscrypt), audited, standard authenticated encryption, zero third-party crypto dependencies, and detects tampering/wrong passwords via GCM `AEADBadTagException`.

## TD-3: PDF & CSV Generation (Phase 4)
- **Decision:** Use Android's native `android.graphics.pdf.PdfDocument` for PDF reports and a custom RFC 4180-compliant UTF-8 CSV writer.
- **Rationale:** Zero external PDF/CSV library bloat, full control over typography, page numbers, and empty states, and 100% offline compatibility.

## TD-4: Calendar Integration via Android Calendar Provider (Phase 6)
- **Decision:** Use `android.provider.CalendarContract` directly via `ContentResolver` rather than Google Calendar REST API.
- **Rationale:** Works offline with any local or account-backed calendar app on the device, requires no OAuth/Google Sign-In/cloud credentials, and automatically syncs across devices if the user's chosen calendar account supports provider sync.

## TD-5: BiometricPrompt Activity Host (Phase 8)
- **Decision:** Update `MainActivity` from `ComponentActivity` to `androidx.fragment.app.FragmentActivity` (provided transitively by `androidx.biometric:biometric`).
- **Rationale:** `BiometricPrompt` requires `FragmentActivity`. `FragmentActivity` is fully compatible with Jetpack Compose `setContent {}` and `enableEdgeToEdge()`.

## TD-6: Shared Database Singleton in Workers (Phase 3 Prerequisite)
- **Decision:** Update `DailyReminderWorker` to obtain `VehicleDatabase` from `(applicationContext as VehicleTrackerApp).container.database` (retaining `dbOverride` for Robolectric/unit tests).
- **Rationale:** Prevents multiple Room instances from existing in the same process, ensuring transactional safety during backup restoration and reliable widget/worker updates.
