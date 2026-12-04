# GarageLog — Local Backup & Encryption Design

## 1. Archive Structure

### Unencrypted Backup (`.zip`)
- `manifest.json` — Format version (`1`), app version (`versionName`, `versionCode`), Room database version (`2`), creation timestamp, entity counts, `dataSha256` (hex SHA-256 of `data.json`), and `attachments` inventory (each with `relativePath`, `sizeBytes`, `sha256`).
- `data.json` — Full JSON snapshot of all 9 Room tables (`vehicles`, `documentTypes`, `documents`, `attachments`, `maintenanceCategories`, `maintenanceSchedules`, `maintenanceRecords`, `odometerReadings`, `reminderLogs`) plus `preferences`.
- `attachments/<folder>/<file>` — All referenced local attachment files.

### Password-Protected Encrypted Backup (`.zip`)
- `manifest.json` — Outer manifest (`encrypted: true`, counts, and `encryption` metadata: `kdf`, `iterations`, `cipher`, `saltBase64`, `ivBase64`). No vehicle records, document details, or attachment filenames are exposed in plaintext.
- `payload.enc` — AES-256-GCM ciphertext of the complete inner unencrypted ZIP bytes.

---

## 2. Cryptographic Specification
- **Key Derivation Function:** `PBKDF2WithHmacSHA256` with **210,000 iterations**, **16-byte** cryptographically random salt (`java.security.SecureRandom`), deriving a **256-bit** AES key.
- **Authenticated Encryption:** `AES/GCM/NoPadding` with a **12-byte** random IV (`SecureRandom`) and **128-bit** authentication tag.
- **Password Handling:** Passwords are held transiently as `CharArray`, cleared immediately after key derivation / operation, and **never** persisted to disk, DataStore, or logs. No hardcoded keys exist.
- **Tamper & Wrong-Password Detection:** GCM authentication verifies both integrity and key correctness; any wrong password or bit flip triggers `AEADBadTagException`, aborting restore before touching live data.

---

## 3. Staging & Transactional Restore
1. Archive is extracted into a temporary staging directory under `cacheDir/backup_staging/` with Zip Slip path validation.
2. Manifest version, schema compatibility (`1..CURRENT_DB_VERSION`), and SHA-256 hashes of `data.json` and every attachment are verified before prompting the user.
3. After explicit user confirmation, existing `filesDir/attachments/` are copied to a temporary rollback directory.
4. All Room tables are cleared and repopulated inside a single `db.withTransaction { ... }` block.
5. Attachment files and DataStore preferences are updated. On any error, the Room transaction rolls back and the previous attachments are restored.
