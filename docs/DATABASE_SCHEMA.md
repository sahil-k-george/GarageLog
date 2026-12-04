# Database Schema & Entity Relationships

**Engine:** SQLite via AndroidX Room  
**Schema Export:** Enabled (`exportSchema = true`) for versioned migration testing  
**Date/Time Storage:**
- Calendar dates (e.g., `expiryDate`, `issueDate`, `purchaseDate`, `completionDate`): `Long` representing **Epoch Day** (`LocalDate.toEpochDay()`), avoiding timezone drift on date-only fields.
- Timestamps (e.g., `createdAt`, `updatedAt`, `recordedAt`, `sentAt`): `Long` representing **Epoch Milliseconds** (`System.currentTimeMillis()`).

---

## 1. Entity Relationship Overview

```text
VehicleEntity (1) ──────────< (N) VehicleDocumentEntity (N) >────────── (1) DocumentTypeEntity
      │                                     │
      │ (1)                                 │ (1)
      │                                     ▼ (N)
      │                              AttachmentEntity
      │                                     ▲ (N)
      ├──────────< (N) MaintenanceScheduleEntity (N) >── (1) MaintenanceCategoryEntity
      │                                                       ▲
      ├──────────< (N) MaintenanceRecordEntity (N) ───────────┘
      │                       │ (1)
      │                       └──────> (N) AttachmentEntity
      │
      └──────────< (N) OdometerReadingEntity
```

`ReminderLogEntity` tracks dispatched notifications by `(targetType, targetId, triggerKey)` to prevent duplicate alerts.  
`AppPreferences` are stored in **Jetpack DataStore** (not Room) for lightweight key-value preference access.

---

## 2. Table Definitions

### 2.1 `vehicles`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `nickname` | `String` | NOT NULL | e.g., "Dad's Swift" |
| `category` | `String` (Enum) | NOT NULL | `TWO_WHEELER`, `CAR`, `OTHER_FOUR_WHEELER`, `ELECTRIC_VEHICLE` |
| `manufacturer` | `String?` | Nullable | Optional |
| `model` | `String?` | Nullable | Optional |
| `registrationNumber` | `String?` | Nullable | Optional |
| `fuelType` | `String?` (Enum) | Nullable | `PETROL`, `DIESEL`, `CNG`, `ELECTRIC`, `HYBRID`, `OTHER` |
| `purchaseDateEpochDay` | `Long?` | Nullable | Optional |
| `engineCapacity` | `String?` | Nullable | e.g., "125 cc", "1.2 L", "40 kWh" |
| `currentOdometer` | `Int?` | Nullable | Cached latest valid reading (in user's unit or km) |
| `photoPath` | `String?` | Nullable | Relative path inside `filesDir/attachments/vehicles/` |
| `notes` | `String?` | Nullable | Additional specifications |
| `createdAt` | `Long` | NOT NULL | Epoch millis |
| `updatedAt` | `Long` | NOT NULL | Epoch millis |

### 2.2 `document_types`
Pre-seeded on database creation (`RoomDatabase.Callback.onCreate`) with `isSystemDefault = true`.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `name` | `String` | NOT NULL, UNIQUE | e.g., "Insurance", "PUCC", "Registration Certificate", "Road Tax", "Fitness Certificate" |
| `isSystemDefault` | `Boolean` | NOT NULL, Default false | System defaults cannot be deleted |
| `createdAt` | `Long` | NOT NULL | |

### 2.3 `vehicle_documents`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `vehicleId` | `Long` | FK -> `vehicles.id` (`ON DELETE CASCADE`), Indexed | |
| `documentTypeId` | `Long` | FK -> `document_types.id` (`ON DELETE RESTRICT`), Indexed | Prevents deleting a type in use |
| `customTitle` | `String?` | Nullable | Optional override/subtitle |
| `documentNumber` | `String?` | Nullable | Policy / RC / Certificate number |
| `issueDateEpochDay` | `Long?` | Nullable | Optional |
| `expiryDateEpochDay` | `Long` | NOT NULL, Indexed | Required for expiry & reminder calculation |
| `notes` | `String?` | Nullable | Optional |
| `createdAt` | `Long` | NOT NULL | |
| `updatedAt` | `Long` | NOT NULL | |

### 2.4 `maintenance_categories`
Pre-seeded with `isSystemDefault = true`:
`General Servicing`, `Engine Oil`, `Oil Filter`, `Air Filter`, `Tyres`, `Battery`, `Brake Pads`, `Coolant`, `Chain and Sprocket`.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `name` | `String` | NOT NULL, UNIQUE | |
| `isSystemDefault` | `Boolean` | NOT NULL, Default false | |
| `createdAt` | `Long` | NOT NULL | |

### 2.5 `maintenance_schedules`
One schedule per `(vehicleId, categoryId)` pair.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `vehicleId` | `Long` | FK -> `vehicles.id` (`ON DELETE CASCADE`), Indexed | |
| `categoryId` | `Long` | FK -> `maintenance_categories.id` (`ON DELETE RESTRICT`), Indexed | |
| `scheduleType` | `String` (Enum) | NOT NULL | `DATE_ONLY`, `DISTANCE_ONLY`, `COMBINED` |
| `intervalMonths` | `Int?` | Nullable | Used when `DATE_ONLY` or `COMBINED` (nullable if using days) |
| `intervalDays` | `Int?` | Nullable | Optional finer-grained day interval |
| `intervalDistance` | `Int?` | Nullable | Used when `DISTANCE_ONLY` or `COMBINED` |
| `lastCompletedDateEpochDay` | `Long?` | Nullable | Updated when a record is logged |
| `lastCompletedOdometer` | `Int?` | Nullable | Updated when a record with odometer is logged |
| `nextDueDateEpochDay` | `Long?` | Nullable, Indexed | Precomputed / recalculated on save |
| `nextDueOdometer` | `Int?` | Nullable, Indexed | Precomputed / recalculated on save |
| `isEnabled` | `Boolean` | NOT NULL, Default true | Allows pausing a schedule without losing config |
| `createdAt` | `Long` | NOT NULL | |
| `updatedAt` | `Long` | NOT NULL | |

**Unique Index:** `(vehicleId, categoryId)`

### 2.6 `maintenance_records`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `vehicleId` | `Long` | FK -> `vehicles.id` (`ON DELETE CASCADE`), Indexed | |
| `categoryId` | `Long` | FK -> `maintenance_categories.id` (`ON DELETE RESTRICT`), Indexed | |
| `completionDateEpochDay` | `Long` | NOT NULL, Indexed | Defaults to today |
| `odometerAtService` | `Int?` | Nullable | Optional |
| `cost` | `Double?` | Nullable | Optional |
| `workshopName` | `String?` | Nullable | Optional |
| `partsReplaced` | `String?` | Nullable | Optional |
| `notes` | `String?` | Nullable | Optional |
| `createdAt` | `Long` | NOT NULL | |
| `updatedAt` | `Long` | NOT NULL | |

### 2.7 `attachments`
Supports multiple attachments on both `vehicle_documents` and `maintenance_records` with full SQLite referential integrity.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `documentId` | `Long?` | FK -> `vehicle_documents.id` (`ON DELETE CASCADE`), Indexed | Null if maintenance receipt |
| `maintenanceRecordId` | `Long?` | FK -> `maintenance_records.id` (`ON DELETE CASCADE`), Indexed | Null if document attachment |
| `relativePath` | `String` | NOT NULL | Relative to `filesDir/attachments/` |
| `displayName` | `String` | NOT NULL | Original filename from SAF |
| `mimeType` | `String` | NOT NULL | e.g., `application/pdf`, `image/jpeg` |
| `sizeBytes` | `Long` | NOT NULL | |
| `createdAt` | `Long` | NOT NULL | |

### 2.8 `odometer_readings`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `vehicleId` | `Long` | FK -> `vehicles.id` (`ON DELETE CASCADE`), Indexed | |
| `reading` | `Int` | NOT NULL | Non-negative integer |
| `recordedDateEpochDay` | `Long` | NOT NULL | |
| `source` | `String` (Enum) | NOT NULL | `MANUAL_UPDATE`, `MAINTENANCE_RECORD`, `VEHICLE_SETUP` |
| `notes` | `String?` | Nullable | |
| `createdAt` | `Long` | NOT NULL, Indexed | Used for chronological ordering |

### 2.9 `reminder_logs`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | PK, AutoGenerate | |
| `targetType` | `String` (Enum) | NOT NULL | `DOCUMENT`, `MAINTENANCE` |
| `targetId` | `Long` | NOT NULL | `vehicle_documents.id` or `maintenance_schedules.id` |
| `triggerKey` | `String` | NOT NULL | Unique key per notification threshold/day |
| `sentAt` | `Long` | NOT NULL | Epoch millis |

**Unique Index:** `(targetType, targetId, triggerKey)`

---

## 3. DataStore Preferences (`AppPreferences`)

Stored in `user_preferences.preferences_pb`:
- `themeMode`: `SYSTEM` | `LIGHT` | `DARK` (default `SYSTEM`)
- `distanceUnit`: `KM` | `MILES` (default `KM`)
- `documentRemindersEnabled`: `Boolean` (default `true`)
- `documentAdvanceDays`: `Set<Int>` (default `{30, 15, 7, 3, 1}`)
- `documentExpiringSoonThresholdDays`: `Int` (default `30`)
- `documentNotifyOnDueDate`: `Boolean` (default `true`)
- `documentNotifyWhenOverdue`: `Boolean` (default `true`)
- `maintenanceRemindersEnabled`: `Boolean` (default `true`)
- `maintenanceAdvanceDays`: `Set<Int>` (default `{15, 7, 1}`)
- `maintenanceAdvanceDistance`: `Int` (default `500`)
- `maintenanceNotifyOnDue`: `Boolean` (default `true`)
- `maintenanceNotifyWhenOverdue`: `Boolean` (default `true`)
- `preferredReminderHour`: `Int` (0–23, default `9`)

---

## 4. Integrity & Deletion Rules

1. **Deleting a Vehicle:**
   - Before confirming deletion, UI queries counts of associated documents, maintenance schedules, maintenance records, and attachments and shows them in the confirmation dialog.
   - Repository collects all `relativePath`s (vehicle photo + document attachments + receipt attachments), executes `vehicleDao.delete(vehicle)` (Room cascades to all child rows), and *after* DB commit deletes the physical files from `filesDir/attachments/`.
2. **Deleting a Document or Maintenance Record:**
   - Collects attachment `relativePath`s, deletes the DB row (Room cascades `attachments`), then deletes the physical files.
3. **Deleting Custom Categories (`DocumentType` / `MaintenanceCategory`):**
   - `ON DELETE RESTRICT` prevents accidental deletion if records reference it. UI checks reference count first and informs the user if in use.
