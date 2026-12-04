# Product Requirements Document (PRD)

**Project:** Offline Vehicle Management Android Application  
**Version:** V1.0  
**Platform:** Android (Min SDK 26 / Android 8.0, Target SDK 35 / Android 15)  
**Language:** English  
**Connectivity:** Strictly Offline (No accounts, no cloud, no internet permission)

---

## 1. Product Vision & Target Audience

A polished, reliable, offline-first Android application for individuals and families to manage personal vehicles, track important documents and expiry dates, configure component-level and general maintenance schedules, log odometer readings, and receive timely local reminders.

### Target Users
- Individuals owning one or more personal vehicles (two-wheelers, cars, EVs, other four-wheelers).
- Families sharing a single device or managing household vehicles in one place without needing separate accounts or cloud sync.

### Explicitly Out of Scope for V1
- User accounts, login, or online authentication.
- Cloud synchronization, remote databases, or online APIs.
- Family-member ownership profiles or multi-user permissions.
- Fleet management (commercial drivers, trip logs, dispatch).
- Fuel expense tracking and mileage/efficiency calculators.
- Advanced financial analytics, charts, or tax reporting.
- Subscriptions, ads, or analytics SDKs.

---

## 2. Core Functional Requirements

### 2.1 Vehicle Management
- **Registration (Minimal Friction):**
  - **Required:** Vehicle nickname (e.g., "Dad's Swift", "My Activa"), Vehicle category (`Two-Wheeler`, `Car`, `Other Four-Wheeler`, `Electric Vehicle`).
  - **Optional:** Manufacturer, Model, Registration number.
- **Extended Vehicle Profile (Optional, editable anytime):**
  - Fuel type (Petrol, Diesel, CNG, Electric, Hybrid, Other).
  - Purchase date.
  - Engine capacity (cc or kWh/motor rating for EVs).
  - Current odometer reading.
  - Vehicle photo (stored locally).
  - Additional notes / specifications.
- **Operations:** Add, view list, view consolidated vehicle profile, edit, and delete (with explicit confirmation explaining cascade deletion of associated documents, maintenance schedules/records, odometer logs, and local attachments).

### 2.2 Document Management
- **Default Document Categories (Pre-seeded):**
  - Insurance
  - PUCC (Pollution Under Control Certificate)
  - Registration Certificate (RC)
  - Road Tax
  - Fitness Certificate
- **Custom Document Categories:** Users can create, rename, and delete custom document types (preventing deletion of types currently referenced by documents, or reassigning safely).
- **Document Record Fields:**
  - Document type / name (required)
  - Expiry date (required)
  - Document number (optional)
  - Issue date (optional)
  - Notes (optional)
  - Attachment(s) — PDF or common image formats (`JPEG`, `PNG`, `WEBP`) (optional, stored locally via SAF copy).
- **Document Statuses:**
  - `Active`: Expiry date is beyond the configured "expiring soon" threshold.
  - `Expiring Soon`: Expiry date is within the configured advance warning window (default: 30 days, configurable).
  - `Expired`: Expiry date is before today's local date (computed dynamically against current date, never stale).
- **Missing Attachment Handling:** If a referenced local file is missing or unreadable, display a clear non-crashing state allowing the user to re-attach or remove the reference.

### 2.3 Maintenance Management
- **Two Tracking Modes:**
  1. **General / Combined Servicing:** Track overall periodic service with notes on work done.
  2. **Individual Component Tracking:** Independently track specific components:
     - Pre-seeded: Engine Oil, Oil Filter, Air Filter, Tyres, Battery, Brake Pads, Coolant, Chain & Sprocket, General Servicing.
     - **Custom Categories:** Users can add custom maintenance categories.
- **Configurable Schedules (Per Vehicle + Per Category):**
  - **Date-based:** Every *N* months or *N* days.
  - **Distance-based:** Every *N* km (or miles, per user unit preference).
  - **Combined:** Both date and distance intervals; whichever threshold is reached first triggers `Due Soon` / `Overdue`.
  - No universal intervals forced on all vehicles — users define or customize intervals per vehicle/component.
- **Maintenance Records (History):**
  - **Required:** Maintenance category.
  - **Defaulted:** Completion date (defaults to today, editable).
  - **Optional:** Odometer reading at service, Cost, Workshop/Mechanic name, Parts replaced, Notes, Bill/Receipt attachment (PDF/image).
  - Completing a maintenance record automatically updates the corresponding schedule's `lastCompletedDate` and `lastCompletedOdometer` (if provided and valid) and recalculates the next due date/odometer.

### 2.4 Odometer Management
- Manual odometer updates per vehicle.
- Historical log of odometer readings (timestamp, value, source: manual update vs. maintenance record).
- **Validation:**
  - Reject negative values.
  - Warn or block readings lower than the latest valid reading (with an explicit override option only if correcting an earlier typo, or ability to edit/delete an erroneous recent entry).
  - Handle vehicles with no odometer reading yet gracefully (distance-based schedules show "Odometer needed" rather than crashing or showing bogus numbers).

### 2.5 Reminder & Notification System
- **Local Android Notifications** (no network required).
- **Reminder Types:**
  - Document expiry reminders (advance intervals: e.g., 30, 15, 7, 3, 1 days before + due date + overdue follow-up).
  - Maintenance date reminders (advance days + due date + overdue).
  - Maintenance distance reminders (when remaining distance ≤ configured threshold, e.g., 500 km, or overdue — triggered upon odometer update without spamming repeated notifications on every edit).
- **Preferences:** Separate toggles and interval configurations for Document reminders vs. Maintenance reminders, plus preferred quiet/notification time window.
- **Reliability:** Reschedule on app launch, data changes, preference changes, device reboot (`BOOT_COMPLETED`), and app update (`MY_PACKAGE_REPLACED`). Handle `POST_NOTIFICATIONS` permission gracefully on Android 13+.

### 2.6 Dashboard & Navigation
- **Dashboard:**
  - Summary of registered vehicles (quick switcher / horizontal or compact cards).
  - Actionable attention sections: Overdue documents, Upcoming document expirations, Overdue maintenance, Upcoming maintenance.
  - Recent maintenance activity feed.
  - Helpful empty states guiding new users to add their first vehicle.
- **Consolidated Vehicle View:** Quick access to Overview, Documents, Maintenance (Schedules & History), Odometer, and Vehicle Details.
- **Search & Filtering:** Filter by vehicle, document type, maintenance category, and status (`All`, `Overdue`, `Due Soon`, `Active`).

---

## 3. Non-Functional Requirements

- **Privacy:** Zero network permissions (`INTERNET` must NOT be in `AndroidManifest.xml`). All data and attachments remain in app-private storage (`Room` + `filesDir`).
- **Data Integrity:** Room foreign keys with explicit cascade/restrict rules, transactional writes for multi-table updates, never silently delete user records or attachments.
- **Responsiveness & Performance:** Fast cold start, reactive UI via Kotlin `Flow`, off-main-thread I/O (`Dispatchers.IO`), efficient SQLite queries with proper indices.
- **Accessibility & Design:** Material 3 light and dark themes, minimum 48dp touch targets, semantic content descriptions, vector icons only (no emojis as UI icons), English copy throughout.
