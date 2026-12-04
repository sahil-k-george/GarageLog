# GarageLog — V1.5 / V2 Database Changes

**Baseline Schema:** `VehicleDatabase` version `1` (`app/schemas/.../1.json`).  
**Rule:** All schema changes must preserve existing V1 user data via explicit Room `Migration(from, to)` objects, tested with `MigrationTestHelper` in `VehicleDatabaseTest`. No `fallbackToDestructiveMigration()` is permitted.

---

## Planned Schema Migrations

### Migration 1 → 2 (Phase 1: Vehicle Visuals)
- **Table:** `vehicles`
- **Changes:**
  - Add `photoSource TEXT NOT NULL DEFAULT 'NONE'` (maps to `VehiclePhotoSource`: `NONE`, `USER_UPLOADED`, `ONLINE_RETRIEVED`).
  - Add `photoAttribution TEXT` (nullable; stores credit/license string when `ONLINE_RETRIEVED` is used).
- **Data Preservation:**
  - Existing V1 rows where `photoPath IS NOT NULL` will be updated in the migration SQL:
    `UPDATE vehicles SET photoSource = 'USER_UPLOADED' WHERE photoPath IS NOT NULL AND photoPath != ''`
- **Justification:** Distinguishes user-uploaded photos (which take priority) from online-retrieved model images and tracks required attribution metadata.

### Migration 2 → 3 (Phase 6: Android Calendar Integration)
- **New Table:** `calendar_event_mappings`
  - `id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL`
  - `targetType TEXT NOT NULL` (`DOCUMENT` or `MAINTENANCE`)
  - `targetId INTEGER NOT NULL`
  - `calendarId INTEGER NOT NULL`
  - `externalEventId INTEGER NOT NULL`
  - `syncHash TEXT NOT NULL`
  - `lastSyncedAt INTEGER NOT NULL`
- **Indices:**
  - Unique index on `(targetType, targetId)` (or `(targetType, targetId, calendarId)`) to prevent duplicate calendar events for the same record.
- **Justification:** Required to update, cancel, or clean up calendar events created by GarageLog without touching unrelated user calendar events.

---

## Unchanged Tables (Preserved from V1)
- `document_types`
- `vehicle_documents`
- `attachments`
- `maintenance_categories`
- `maintenance_schedules`
- `maintenance_records`
- `odometer_readings`
- `reminder_logs`

No speculative schema changes are planned for Phases 2, 3, 4, 5, 7, or 8.
