# UI/UX Specification & Design System

**Design Philosophy:** Precision automotive-inspired utility — clean, structured, high-contrast, and calm. Designed to feel like a modern consumer product (inspired by refined instrument clusters and minimalist logbooks), never a generic CRUD form app.

---

## 1. Visual Identity & Design System

### 1.1 Color Palette (Material 3)
Restrained, high-legibility palette with semantic status colors:

| Role | Light Theme | Dark Theme | Usage |
|---|---|---|---|
| **Primary** | `#1E4D7B` (Deep Steel Blue) | `#8AB8E6` (Mist Steel) | Primary actions, active tabs, FAB |
| **On Primary** | `#FFFFFF` | `#0A2540` | Text/icons on Primary |
| **Primary Container** | `#D6E6F5` | `#163A5C` | Selected chips, subtle highlights |
| **Secondary** | `#4A5568` (Slate) | `#A0AEC0` | Secondary buttons, metadata accents |
| **Background** | `#F7F8FA` (Cool Alabaster) | `#101216` (Obsidian) | App canvas |
| **Surface** | `#FFFFFF` | `#181B20` (Graphite) | Cards, bottom sheets, dialogs |
| **Surface Variant** | `#EDF0F4` | `#23272F` | Input fields, subtle dividers, badges |
| **Outline / Border** | `#D5DCE4` | `#2E3440` | 1dp hairline card/input borders |
| **Status: Active / OK** | `#1B7A4B` (Emerald) | `#5CD693` | Valid documents, up-to-date maintenance |
| **Status: Due Soon** | `#B86E00` (Amber) | `#F5B041` | Expiring soon / due soon |
| **Status: Overdue / Expired** | `#C62828` (Crimson) | `#EF6C6C` | Expired documents, overdue service |

*Strict Avoidances:* No neon gradients, no glassmorphism/blur, no oversized rounded pill cards, no emojis in place of vector icons (`Icons.Rounded.*` / `Icons.Outlined.*`).

### 1.2 Typography & Spacing
- **Typography:** Material 3 default system sans-serif (`Roboto` / platform default) with tabular figures (`fontFeatureSettings = "tnum"`) for odometer readings, dates, days remaining, and costs.
- **Spacing Scale:** `4dp` (micro), `8dp` (tight), `12dp` (compact), `16dp` (standard screen padding & card padding), `24dp` (section separation).
- **Corner Radii:** `8dp` (chips, small badges), `12dp` (cards, inputs), `16dp` (bottom sheets, dialogs).
- **Elevation:** Flat `0dp` cards with `1dp` subtle outline border (`BorderStroke`) for crisp hierarchy in both light and dark modes.

---

## 2. Navigation Structure

### 2.1 Top-Level Bottom Navigation (4 Tabs)
1. **Dashboard** (`dashboard`) — Fleet-at-a-glance, attention items, recent activity, Settings icon in TopAppBar.
2. **Vehicles** (`vehicles`) — All registered vehicles, quick odometer/status summary, `+` Add Vehicle.
3. **Documents** (`documents`) — Cross-vehicle document tracker with status/vehicle filters, `+` Add Document.
4. **Maintenance** (`maintenance`) — Cross-vehicle due/overdue maintenance & service history, `+` Log Service.

### 2.2 Complete Screen Inventory (16 Screens)

| # | Screen Name | Route | Purpose |
|---|---|---|---|
| 1 | **DashboardScreen** | `dashboard` | Summary metrics, horizontal vehicle strip, overdue/upcoming docs & maintenance, recent service feed, onboarding empty state. |
| 2 | **VehicleListScreen** | `vehicles` | Searchable/filterable list of all vehicles with category badge, reg no., latest odometer, and health summary. |
| 3 | **AddEditVehicleScreen** | `vehicle/form?id={id}` | Minimal registration (Nickname, Category required; Make, Model, Reg No. optional) + expandable "More Details" (Fuel, Purchase Date, Engine, Odometer, Photo, Notes). |
| 4 | **VehicleDetailScreen** | `vehicle/{id}` | Consolidated hub with vehicle header + 4 tabs: **Overview**, **Documents**, **Maintenance**, **History** (plus Edit, Delete, Update Odometer actions). |
| 5 | **DocumentListScreen** | `documents?vehicleId={id}` | Filterable by vehicle, document type, and status (`All`, `Expired`, `Expiring Soon`, `Active`). |
| 6 | **AddEditDocumentScreen** | `document/form?id={id}&vehicleId={vId}` | Select vehicle, document type (with inline "+ Custom Type"), expiry date, optional number/issue date/notes, SAF attachment picker. |
| 7 | **DocumentDetailScreen** | `document/{id}` | Status banner, full metadata, attachment list with in-app image preview / external PDF open, Edit & Delete actions. |
| 8 | **DocumentTypesScreen** | `settings/document-types` | Manage pre-seeded & custom document categories. |
| 9 | **MaintenanceOverviewScreen** | `maintenance?vehicleId={id}` | Segmented toggle: **Upcoming / Schedules** vs. **Service History**, filterable by vehicle & category. |
| 10 | **MaintenanceScheduleConfigScreen** | `maintenance/schedule?vehicleId={vId}&categoryId={cId}&scheduleId={sId}` | Configure Date-only, Distance-only, or Combined interval per vehicle + category; pause/resume or delete schedule. |
| 11 | **AddEditMaintenanceRecordScreen** | `maintenance/record/form?id={id}&vehicleId={vId}&categoryId={cId}` | Log completed service: Category (required), Date (default today), optional Odometer, Cost, Workshop, Parts, Notes, Receipt attachments. |
| 12 | **MaintenanceDetailScreen** | `maintenance/record/{id}` | Inspect completed service record, receipt attachments, edit/delete. |
| 13 | **MaintenanceCategoriesScreen** | `settings/maintenance-categories` | Manage pre-seeded & custom maintenance categories. |
| 14 | **OdometerManagementScreen** | `vehicle/{id}/odometer` | Current reading card, "Update Odometer" input with validation, full chronological reading log with edit/delete for erroneous entries. |
| 15 | **SettingsScreen** | `settings` | Theme (System/Light/Dark), Distance Unit (km/mi), links to Notification Preferences, Document Types, Maintenance Categories, Storage Info, About (Offline Privacy). |
| 16 | **NotificationPreferencesScreen** | `settings/notifications` | Separate Document & Maintenance reminder toggles, advance day chips (`30, 15, 7, 3, 1`), distance lead threshold, due/overdue toggles, preferred reminder hour, permission status banner. |

---

## 3. Key UX States & Safeguards
- **Empty States:** Every list/tab has a tailored empty state with a vector icon, concise explanation, and a single primary CTA (e.g., "Add your first vehicle", "No documents yet").
- **Destructive Confirmations:** Deleting a vehicle shows exact counts of linked documents, maintenance records, and attachments that will also be permanently removed.
- **Validation Feedback:** Inline field errors below inputs (e.g., empty nickname, invalid odometer reading lower than latest) with clear recovery hints.
- **Touch Targets & Accessibility:** All interactive icons/chips/buttons meet ≥48dp minimum touch target size and include descriptive `contentDescription`s.
