# MiniFinance — Offline Personal Finance & IOU Tracker

An ultra-lightweight, **100% offline** native Android personal finance and lent/borrowed (IOU) tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room Database**, **Jetpack Glance**, **WorkManager**, **AlarmManager**, and **kotlinx.serialization**.

> **Zero cloud. Zero internet permission. Zero storage permissions. Zero analytics.** Every rupee you log stays exclusively inside a local SQLite database on your device.

---

## Table of Contents

1. [At a Glance](#at-a-glance)
2. [Line-by-Line Requirements & Compliance Matrix](#line-by-line-requirements--compliance-matrix)
3. [Complete Feature Guide (Every Screen)](#complete-feature-guide-every-screen)
   - [Home / Dashboard Screen](#1-home--dashboard-screen)
   - [Quick Add Bottom Sheet & Dialog Activity](#2-quick-add-bottom-sheet--dialog-activity)
   - [People / IOUs Screen (Lent & Borrowed)](#3-people--ious-screen-lent--borrowed)
   - [Monthly Summary & Budgets Screen](#4-monthly-summary--budgets-screen)
   - [Custom Reminders Screen](#5-custom-reminders-screen)
   - [Backup & Restore Screen](#6-backup--restore-screen)
4. [Home Screen Widgets (3 Independent Glance Widgets)](#home-screen-widgets-3-independent-glance-widgets)
5. [Monthly Excel (`.xlsx`) Export](#monthly-excel-xlsx-export)
6. [JSON Backup & Restore (SAF)](#json-backup--restore-saf)
7. [Notifications & Reminders Architecture](#notifications--reminders-architecture)
8. [Data Model & Room Database Schema (v2)](#data-model--room-database-schema-v2)
9. [Categories & Payment Modes](#categories--payment-modes)
10. [Design System & Aesthetics](#design-system--aesthetics)
11. [Permissions & Privacy Posture](#permissions--privacy-posture)
12. [Architecture & Source File Map](#architecture--source-file-map)
13. [Tech Stack & Exact Dependencies](#tech-stack--exact-dependencies)
14. [Building & Installing](#building--installing)

---

## At a Glance

| Property | Value |
| :--- | :--- |
| **App Name** | MiniFinance |
| **Application ID / Package** | `com.minifinance.tracker` |
| **Version** | `1.0.0` (`versionCode = 1`) |
| **Min SDK** | `26` (Android 8.0 Oreo) |
| **Target SDK** | `35` (Android 15) |
| **Compile SDK** | `37` |
| **Java Compatibility** | Java 17 bytecode (built cleanly on Android Studio JBR 25) |
| **Network Access** | **None** (`INTERNET` permission is NOT declared) |
| **Storage Access** | **None** (uses Android Storage Access Framework / SAF) |
| **Database** | Room SQLite (`minifinance.db`), Schema **v2** with explicit `MIGRATION_1_2` |
| **Backup Format** | Pretty-printed JSON (`.json`), backward compatible with schema **v1** and **v2** |
| **Spreadsheet Export** | Pure-Kotlin OOXML `.xlsx` workbook (3 separate sheets, zero heavy libraries) |
| **Home Screen Widgets** | **3** independent Jetpack Glance widgets (4×2 Quick Add, 2×1 `+ Expense`, 1×1 `+`) |
| **Notifications** | Month-End Summary (`WorkManager`) + Custom Reminders (`AlarmManager` + `BootReceiver`) |
| **Release Optimization** | `isMinifyEnabled = true`, `isShrinkResources = true` (ProGuard/R8 rules included) |
| **Debug APK Size** | ~15 MB (`app/build/outputs/apk/debug/app-debug.apk`) |

---

## Line-by-Line Requirements & Compliance Matrix

| # | Requirement | Status | How It Is Implemented |
| :--- | :--- | :---: | :--- |
| **1** | No `INTERNET` permission in `AndroidManifest.xml` | ✅ | Strictly omitted; 100% local SQLite storage. |
| **2** | Strictly minimal & lightweight dependencies | ✅ | Compose BOM, Material 3, Room, Glance, WorkManager, Navigation Compose, Lifecycle/ViewModel, Activity Compose, Core KTX, `kotlinx-serialization-json`, Coroutines. Zero Firebase, analytics, charting, DI, or `material-icons-extended`. |
| **3** | Min SDK `26`, Target SDK `35` | ✅ | Configured in `app/build.gradle.kts`. |
| **4** | Light & Dark system themes with calm monochrome + single accent palette | ✅ | Warm alabaster/charcoal monochrome surfaces with muted emerald (`#1A7F5A` / `#4AC296`) and soft coral (`#C44545` / `#EF7E7E`), subtle `1dp` borders, tabular numerals (`tnum`). |
| **5** | `ExpenseEntity` (`id`, `amount`, `category`, `paymentMode`, `note`, `timestamp`) | ✅ | Room table `expenses`, indexed on `timestamp`. |
| **6** | `LoanEntity` (`id`, `type`, `personName`, `amount`, `paidBackAmount`, `paymentMode`, `createdTimestamp`, `promisedReturnDate`, `settledDate`, `isSettled`, `note`) | ✅ | Room table `loans`, indexed on `createdTimestamp` and `(type, isSettled)`. |
| **7** | `RepaymentEntity` (`id`, `loanId` FK, `amountPaid`, `paymentMode`, `timestamp`) | ✅ | Room table `repayments`, cascading FK (`ON DELETE CASCADE`) to `loans.id`, indexed on `loanId` and `timestamp`. |
| **8** | `BudgetEntity` (`monthYear` PK, `limitAmount`) | ✅ | Room table `budgets`, primary key `"YYYY-MM"`. |
| **9** | `ReminderEntity` (`id`, `title`, `message`, `dayOfMonth`, `hour`, `minute`, `isRecurringMonthly`, `isEnabled`, `createdTimestamp`) | ✅ | Room table `reminders`, added in schema **v2** via explicit `MIGRATION_1_2` without touching existing tables. |
| **10** | 3-tab bottom nav (**Home**, **People**, **Summary**) + top-bar icons | ✅ | Home top bar has **Bell** (Reminders) and **Gear** (Backup & Settings). Bottom bar remains strictly 3 tabs. |
| **11** | Home: Today's spend card + monthly budget bar | ✅ | Prominent `₹X today` display with monthly spend vs. budget progress bar (emerald / amber ≥ 80% / coral > 100%). |
| **12** | Home: Compact **You'll Get Back** & **You Owe** cards | ✅ | Side-by-side summary cards showing outstanding totals & person counts; tapping jumps straight to the corresponding filter on **People**. |
| **13** | Home: Activity feed grouped by date with daily spend subtotal | ✅ | Groups expenses, loans, and repayments under `Today`, `Yesterday`, `EEE, d MMM`, etc. Shows exact time, category/person, optional note, and tiny payment mode pill badge. |
| **14** | Quick Add Bottom Sheet (`+` FAB) with 3 tabs (**Expense**, **Lent**, **Borrowed**) | ✅ | Includes Amount, Category chips (Expense), Person Name (Lent/Borrowed), Payment Mode chips, Material 3 `DatePickerDialog` (Lent/Borrowed), optional note, and auto-stamping of date & time. |
| **15** | People / Debts filter (**Owe Me**, **I Owe**, **Settled**) | ✅ | Displays live counts, sorts overdue unsettled items first, highlights overdue due dates in soft coral with an `Overdue` pill. |
| **16** | Record partial or full repayments with payment mode & history | ✅ | Modal with amount input, quick `Full amount` chip, payment mode chips, atomic Room `@Transaction` update, automatic settlement when `paidBackAmount >= amount - 0.005`, and expandable history list per card. |
| **17** | Monthly Summary & Budgets screen with month selector | ✅ | `< MMM yyyy >` selector, editable monthly budget, 6 metrics (`Total Spent`, `Avg Daily Spend`, `Total Lent`, `Total Recovered`, `Total Borrowed`, `Total Repaid`), Category breakdown bars, and Payment Mode breakdown bars. |
| **18** | Month-End Report Notification (`WorkManager`) | ✅ | Self-rescheduling `OneTimeWorkRequest` for 8:00 PM on the last day of every month. Handles `POST_NOTIFICATIONS` on Android 13+. |
| **19** | SAF JSON Backup & Restore (zero storage permissions) | ✅ | `CreateDocument` / `OpenDocument` pickers, pretty-printed JSON with `version` field, validation, confirmation preview, atomic `@Transaction` **Replace** or **Merge** (with loan ID remapping & duplicate skipping), and **Last Backup Date** reminder. |
| **20** | Existing 4×2 Glance Quick Action Widget | ✅ | Shows **Today's Spend** & **Monthly Budget Remaining**, 3 quick-action buttons (`+ Expense`, `+ Lent`, `+ Borrowed`) launching `QuickAddActivity` deep-linked to that tab, and **clicking the widget body/header opens `MainActivity`**. |
| **21** | Small `+ Expense` Glance Widget (2×1 resizable) | ✅ | Independent receiver `QuickExpenseWidgetReceiver`, minimal `+` icon + `Expense` label launching `QuickAddActivity` (`EXPENSE` tab). |
| **22** | 1×1 `+` Shortcut Glance Widget | ✅ | Independent receiver `ShortcutExpenseWidgetReceiver`, fixed non-resizable `1x1` (`resizeMode="none"`, `40dp` min), emerald tile with centered `+` icon launching `QuickAddActivity` (`EXPENSE` tab). |
| **23** | Monthly Excel (`.xlsx`) Export (pure Kotlin, zero heavy libraries) | ✅ | SAF export on **Summary** screen (`finance_report_YYYY-MM.xlsx`) using `java.util.zip.ZipOutputStream` + OOXML XML for 3 separate sheets: `Expenses` (with `SUM` Total row), `Lent`, and `Borrowed`. |
| **24** | `EMI` and `Savings` expense categories with crisp icons | ✅ | Added to `ExpenseCategory` with custom lightweight vector icons (`ic_category_emi.xml`, `ic_category_savings.xml`). Works across Quick Add, Home, Summary, Excel export, and JSON backup/restore. |
| **25** | Custom user-defined recurring/one-time reminders | ✅ | Full CRUD UI + `AlarmManager` scheduling (month-length clamping, exact-with-safe-fallback), dedicated `custom_reminders` channel, `BootReceiver` (`RECEIVE_BOOT_COMPLETED`), and backward-compatible backup support. |

---

## Complete Feature Guide (Every Screen)

### 1. Home / Dashboard Screen
- **Header**: Displays app title (`MiniFinance`), current month label (`Dec 2026 · Offline ledger`), **Bell icon** (opens Custom Reminders), and **Gear icon** (opens Backup & Restore).
- **Today's Spend Card**:
  - Prominently shows total amount spent **today** (e.g., `₹450 today`) using Indian number grouping and tabular numerals.
  - Shows current month spending vs. Monthly Budget with a thin horizontal progress bar:
    - **Emerald**: Safe (`< 80%` of budget)
    - **Amber**: Approaching limit (`80%–100%`)
    - **Soft Coral**: Over budget (`> 100%`)
  - If no budget is set for the current month, shows a subtle `Set budget →` prompt.
  - Tapping the card navigates directly to **Summary**.
- **Summary Cards Row**:
  - **You'll Get Back**: Sum of remaining balances for unsettled `LENT` loans + active person count. Tapping opens **People → Owe Me**.
  - **You Owe**: Sum of remaining balances for unsettled `BORROWED` loans + active person count. Tapping opens **People → I Owe**.
- **Recent Activity Feed**:
  - Combines the latest **150** entries across **Expenses**, **Loans** (created), and **Repayments** (received/repaid).
  - Grouped by calendar date descending (`Today`, `Yesterday`, `EEE, d MMM`, or full date for previous years).
  - Displays a **daily expense subtotal** (`Spent ₹X`) next to each date header.
  - Each row shows:
    - Title (category name, `Lent to <Person>`, `Borrowed from <Person>`, `Received from <Person>`, or `Repaid to <Person>`)
    - Subtle icon for `EMI` and `Savings` expenses
    - Tiny clean payment mode pill badge (`UPI`, `Cash`, `Credit Card`, `Debit Card`, `Bank Transfer`)
    - Exact timestamp (`hh:mm a`) and optional note
    - Color-coded signed amount
  - Tapping an expense row opens a confirmation dialog to delete it (automatically refreshes all totals and the home screen widget).
- **Floating Action Button (`+`)**: Opens the **Quick Add Bottom Sheet**.

### 2. Quick Add Bottom Sheet & Dialog Activity
Shared composable (`QuickAddForm`) used by both the in-app `ModalBottomSheet` and the widget-launched translucent `QuickAddActivity`:
- **3 Segmented Tabs**: `Expense` | `Lent` | `Borrowed`.
- **Expense Tab**:
  - Numeric amount input (`₹` prefix, decimal safe).
  - Category chips: `Food`, `Travel`, `Bills`, `Shopping`, `Health`, `EMI` *(with bank icon)*, `Savings` *(with savings icon)*, `Other`.
  - Payment Mode chips: `UPI`, `Cash`, `Credit Card`, `Debit Card`, `Bank Transfer`.
  - Optional note.
  - One-tap **Save Expense** (auto-stamps exact current date & time).
- **Lent / Borrowed Tabs**:
  - Numeric amount input.
  - Person name input (required, auto-capitalized words).
  - Payment Mode chips (captures *how* the money was given/taken).
  - Optional due / promised return date via Material 3 `DatePickerDialog` (stored as end-of-day timestamp; includes a quick `Clear` action).
  - Optional note.
  - **Save Lent** (emerald button) / **Save Borrowed** (soft coral button).
- **Validation**: Requires amount `> 0` and non-blank person name for loans.

### 3. People / IOUs Screen (Lent & Borrowed)
- **Header**: Displays total outstanding for the selected filter (`Total to receive`, `Total to repay`, or `N settled records`).
- **Segmented Filter**: `Owe Me (N)` | `I Owe (N)` | `Settled (N)`.
- **Smart Sorting**: Active lists show **overdue** loans first, then earliest due date, then newest created. Settled lists show most recently settled first.
- **Loan Card Contents**:
  - Person name + `Overdue` (soft coral pill) or `Settled` (emerald pill) status badge.
  - Payment mode pill badge (and original type pill when viewed in Settled).
  - Remaining balance (or original amount when settled) and `"of ₹X"` subtitle.
  - Exact creation date & time (`Recorded d MMM yyyy, hh:mm a`).
  - Promised return / due date (highlighted in soft coral if overdue) or settled date.
  - Optional note.
  - Progress bar showing partial repayment progress when `0 < paidBackAmount < amount`.
- **Actions**:
  - **Record Repayment** button (on unsettled loans): opens modal with amount input, quick **`Full amount (₹X)`** chip, payment mode chips, and validation. Saves both the `RepaymentEntity` and updated `LoanEntity` inside a single Room `@Transaction`, automatically marking `isSettled = true` and recording `settledDate` when `paidBackAmount >= amount - 0.005`.
  - **History (N)** expandable section: reveals every recorded repayment with amount, payment mode pill, and exact date & time.
  - **Delete** icon button with confirmation dialog (cascades to delete linked repayments).

### 4. Monthly Summary & Budgets Screen
- **Month Selector**: `< MMM yyyy >` chevrons to browse any past, current, or future month.
- **Monthly Budget Card**:
  - Displays current limit (or `Not set`) with **Set Budget** / **Edit** button.
  - Dialog allows setting, updating, or clearing (`0` / `Clear`) the budget for the currently selected month only.
  - Shows thin progress bar + spent + remaining/over amount (color-coded emerald / amber / coral).
- **2×3 Summary Metrics Grid**:
  - `Total Spent` (sum of expenses in the selected month)
  - `Avg Daily Spend` (current month divides by days elapsed so far; past months divide by full days in that month; future months show `₹0`)
  - `Total Lent` (loans of type `LENT` created in that month)
  - `Total Recovered` (repayments received on `LENT` loans during that month)
  - `Total Borrowed` (loans of type `BORROWED` created in that month)
  - `Total Repaid` (repayments made on `BORROWED` loans during that month)
- **By Category Card**: Sorted descending by spend with amount, percentage, and thin horizontal progress bar (shows crisp icons for `EMI` and `Savings`).
- **By Payment Mode Card**: Sorted descending by spend (`UPI`, `Cash`, `Credit Card`, `Debit Card`, `Bank Transfer`) with amount, percentage, and thin emerald progress bar.
- **Monthly Excel Report Card**: One-tap **Export Monthly Excel (`.xlsx`)** button using SAF for the currently selected month (see [Monthly Excel Export](#monthly-excel-xlsx-export)).
- **Month-End Summary Alert Card**: Shows `Active` badge when notifications are enabled, or an `Enable` button to request `POST_NOTIFICATIONS` on Android 13+.

### 5. Custom Reminders Screen
Accessed via the **Bell icon** on the Home screen top bar (bottom navigation stays 3 tabs):
- **Permission Banner**: Appears gracefully on Android 13+ when `POST_NOTIFICATIONS` is denied, with a one-tap `Enable` button. Also prompts when creating or turning on a reminder.
- **Reminder Cards**:
  - Title + optional message.
  - Schedule pill badge (e.g., `Every 1st at 9:00 AM`, `Every 23rd at 6:00 PM`, or `Once on 15th at 10:30 AM`).
  - `Off` pill for one-time reminders that have completed and auto-disabled.
  - Material 3 `Switch` to enable/disable (immediately schedules or cancels the alarm).
  - Delete icon button (with confirmation dialog; cancels pending alarm before deleting).
  - Tapping a card opens the **Edit Reminder** sheet.
- **Add / Edit Reminder Modal (`+` FAB)**:
  - **Title** (required)
  - **Message / note** (optional)
  - **Day of month selector** (`1`–`31` scrollable chip strip, with a helpful note when day > 28 that shorter months like February clamp to the last valid day)
  - **Time picker** (Material 3 `TimePicker` in a dialog, 12-hour AM/PM format)
  - **Repeat every month** toggle (`true` = repeats monthly; `false` = fires once then auto-disables)

### 6. Backup & Restore Screen
Accessed via the **Gear icon** on the Home screen top bar:
- **Last Backup Card**: Displays exact timestamp of the last successful export (`d MMM yyyy, hh:mm a`) or `No backup saved yet` (stored in private `SharedPreferences`).
- **Export Backup (`.json`)**: Uses Android SAF (`CreateDocument("application/json")`), suggests `finance_backup_YYYY-MM-DD.json`.
- **Restore from Backup**: Uses Android SAF (`OpenDocument`), parses and validates JSON structure, schema version (`1..2`), positive finite amounts, valid month keys (`YYYY-MM`), loan FK integrity, and reminder field ranges. Shows a confirmation dialog preview:
  - *"Found X expenses, Y loans, Z repayments, W budgets[, R reminders]."*
  - Export timestamp & schema version.
  - **Merge** (safe default, green) vs. **Replace** (destructive, coral) vs. **Cancel**.
- **Privacy Guarantee Card**: Confirms zero internet and zero storage permissions.

---

## Home Screen Widgets (3 Independent Glance Widgets)

All 3 widgets are registered as **separate** `<receiver>` entries in `AndroidManifest.xml`, so all three appear independently in the Android widget picker and support Light/Dark system themes.

| Widget Name (Picker Label) | Receiver & Provider XML | Size & Resizing | What It Shows & Does |
| :--- | :--- | :--- | :--- |
| **MiniFinance Quick Add** | `FinanceWidgetReceiver`<br>`finance_widget_info.xml` | 4×2 target (`250×110dp` min, `180×90dp` min resize, horizontal & vertical resizable, 30-min refresh) | Displays **Today's Spend** & **Monthly Budget Remaining** (or `No budget set` / `₹X over`). **3 action buttons**: `+ Expense`, `+ Lent`, `+ Borrowed` (deep-linked to `QuickAddActivity` on that tab). **Tapping anywhere on the widget body/header opens `MainActivity`.** |
| **MiniFinance + Expense** | `QuickExpenseWidgetReceiver`<br>`quick_expense_widget_info.xml` | 2×1 target (`70×40dp` min, `48×40dp` min resize, horizontal & vertical resizable) | Minimal Light/Dark card with a circular `+` icon and `Expense` label. Tapping opens `QuickAddActivity` directly on the **Expense** tab. |
| **Quick Expense (1x1)** | `ShortcutExpenseWidgetReceiver`<br>`shortcut_expense_widget_info.xml` | 1×1 target (`40×40dp` min, `resizeMode="none"`) | Compact rounded square emerald tile with a single centered crisp `+` icon. Entire 1×1 tile opens `QuickAddActivity` directly on the **Expense** tab. |

### `QuickAddActivity` (Widget Deep-Link Target)
- Translucent dialog-style `ComponentActivity` (`Theme.MiniFinance.Dialog`).
- `exported="false"`, `excludeFromRecents="true"`, `launchMode="singleInstance"`, `taskAffinity=""`.
- Reads `EXTRA_TAB` (`EXPENSE`, `LENT`, or `BORROWED`). Each widget action sets a unique `Intent.action` (`ACTION_QUICK_ADD_<TAB>`) so Android `PendingIntent`s never overwrite each other.
- Saves straight to Room, triggers `FinanceWidget().updateAll(context)`, shows a short toast confirmation, and finishes immediately.

---

## Monthly Excel (`.xlsx`) Export

Implemented in `MonthlyExcelExporter.kt` using **zero external libraries** — pure Kotlin `java.util.zip.ZipOutputStream` generating standards-compliant OOXML XML files:
- `[Content_Types].xml`
- `_rels/.rels`
- `xl/workbook.xml`
- `xl/_rels/workbook.xml.rels`
- `xl/styles.xml` (bold shaded header style, `#,##0.00` currency format, total row styling)
- `xl/worksheets/sheet1.xml` (`Expenses`)
- `xl/worksheets/sheet2.xml` (`Lent`)
- `xl/worksheets/sheet3.xml` (`Borrowed`)

### Technical Highlights
- Uses `inlineStr` cells with XML 1.0 character escaping and control-character stripping (so notes containing `&`, `<`, `>`, quotes, or special symbols never corrupt the workbook).
- Numeric cells store real floating-point values formatted with `Locale.US` (formulas work out of the box in Excel, Google Sheets, LibreOffice Calc, and Apple Numbers).
- Frozen header row (`ySplit="1"`) and pre-sized column widths on all 3 sheets.
- Suggested SAF filename: **`finance_report_YYYY-MM.xlsx`**.
- MIME type: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`.

### Sheet Schemas (Filtered to Selected Month, Sorted Chronologically)
1. **`Expenses`**: `Date & Time` | `Category` | `Payment Mode` | `Amount` | `Note`
   - Includes a bold **`Total`** row at the bottom using a live Excel formula (`=SUM(D2:D<last>)`) with pre-computed cached value (or `0.00` when the month has no expenses).
2. **`Lent`**: `Created Date & Time` | `Person Name` | `Original Amount` | `Paid Back` | `Remaining` | `Payment Mode` | `Promised Return Date` | `Status (Pending/Settled)` | `Note`
3. **`Borrowed`**: `Created Date & Time` | `Person Name` | `Original Amount` | `Repaid` | `Remaining` | `Payment Mode` | `Due Date` | `Status (Pending/Settled)` | `Note`

---

## JSON Backup & Restore (SAF)

- **Schema version**: `CURRENT_BACKUP_SCHEMA_VERSION = 2`.
- **Backward compatibility**: Accepts both **v1** (no `reminders` key) and **v2** (with `reminders`) backup files seamlessly via `ignoreUnknownKeys = true` and `= emptyList()` defaults.
- **Top-level JSON structure**:
  ```json
  {
    "version": 2,
    "app": "MiniFinance",
    "exportedAt": 1798717000000,
    "expenses": [ ... ],
    "loans": [ ... ],
    "repayments": [ ... ],
    "budgets": [ ... ],
    "reminders": [ ... ]
  }
  ```
- **Validation before restore**: Rejects empty files, unsupported versions, blank categories/names/titles, non-finite or non-positive amounts, invalid `YYYY-MM` months, out-of-range reminder days/hours/minutes, and repayments referencing unknown loan IDs.
- **Atomic restore (`database.withTransaction`)**:
  - **Replace**: Clears all 5 tables in FK-safe order (`repayments` → `loans` → `expenses` → `budgets` → `reminders`) and inserts backup rows preserving IDs.
  - **Merge**: Preserves existing local data. Upserts budgets by `monthYear`; skips exact-duplicate expenses, loans, repayments, and reminders; **remaps `loanId` values** when inserting new loans so repayments always link to the correct loan; recomputes loan `paidBackAmount` / `isSettled` from combined repayments.
- **Post-restore sync**: Refreshes the Glance widget and cancels/reschedules reminder alarms to match the restored database.

---

## Notifications & Reminders Architecture

### A. Automatic Month-End Summary (`WorkManager`)
- File: `MonthEndReportWorker.kt`
- Channel: `month_end_summary_channel` (`Month-End Summary`)
- Schedules a unique self-rescheduling `OneTimeWorkRequest` for **8:00 PM on the last day of the month** (correctly handles 28, 29, 30, and 31-day months).
- Message format: *"Month End Summary: You spent ₹X this month (Budget: ₹Y)."* (or omits budget if none is set).
- Tapping the notification opens `MainActivity` directly on the **Summary** tab (`EXTRA_OPEN_TAB = "summary"`).
- Checks `POST_NOTIFICATIONS` runtime permission on Android 13+ before posting.

### B. Custom User-Defined Reminders (`AlarmManager`)
- Files: `ReminderScheduler.kt`, `ReminderReceiver.kt`, `BootReceiver.kt`
- Channel: `custom_reminders` (`Custom Reminders`)
- **Short-month clamping**: If `dayOfMonth` exceeds a month's length (e.g., `31` in February), it automatically clamps to that month's last valid day (`28` or `29`).
- **Exact-with-safe-fallback**: Uses `setExactAndAllowWhileIdle` when exact alarms are allowed (pre-Android 12 or `canScheduleExactAlarms()` is true), and catches `SecurityException` / falls back cleanly to `setAndAllowWhileIdle` without forcing an extra permission prompt.
- **Trigger handling (`ReminderReceiver`)**:
  - Uses `goAsync()` safely on `Dispatchers.IO`.
  - Verifies the reminder still exists and `isEnabled == true`.
  - Posts notification (checking `POST_NOTIFICATIONS` on Android 13+); tapping opens `MainActivity`.
  - If `isRecurringMonthly == true`, reschedules for the next month (`now.plusMinutes(1)` avoids same-minute re-firing).
  - If `isRecurringMonthly == false`, automatically flips `isEnabled = false` in Room.
- **Reboot persistence (`BootReceiver`)**: Listens for `android.intent.action.BOOT_COMPLETED` and re-schedules every enabled reminder from Room.

---

## Data Model & Room Database Schema (v2)

Database file: `minifinance.db` (`exportSchema = true`). Schema snapshots live in:
- `app/schemas/com.minifinance.tracker.data.local.AppDatabase/1.json`
- `app/schemas/com.minifinance.tracker.data.local.AppDatabase/2.json`

### Explicit Migration
- **`MIGRATION_1_2`**: Runs `CREATE TABLE IF NOT EXISTS reminders (...)`. Existing tables (`expenses`, `loans`, `repayments`, `budgets`) are **100% untouched** — zero data loss on upgrade. No destructive fallback is used.

### Tables

#### 1. `expenses` (`ExpenseEntity`)
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Primary key, auto-generated |
| `amount` | `Double` | Expense amount |
| `category` | `String` | Category label (e.g., `Food`, `EMI`, `Savings`) |
| `paymentMode` | `PaymentMode` | Stored as `String` via `Converters` |
| `note` | `String` | Optional note (default `""`) |
| `timestamp` | `Long` | Indexed; epoch ms recorded on creation |

#### 2. `loans` (`LoanEntity`)
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Primary key, auto-generated |
| `type` | `LoanType` | `LENT` or `BORROWED` (indexed with `isSettled`) |
| `personName` | `String` | Counterparty name |
| `amount` | `Double` | Original loan principal |
| `paidBackAmount` | `Double` | Cumulative amount repaid (default `0.0`) |
| `paymentMode` | `PaymentMode` | How money was transferred |
| `createdTimestamp` | `Long` | Indexed; epoch ms when recorded |
| `promisedReturnDate` | `Long?` | Nullable due / promised return date |
| `settledDate` | `Long?` | Nullable epoch ms set when fully repaid |
| `isSettled` | `Boolean` | Default `false`; auto-set when repaid in full |
| `note` | `String` | Optional note (default `""`) |

*(Computed property: `remainingAmount = (amount - paidBackAmount).coerceAtLeast(0.0)`.)*

#### 3. `repayments` (`RepaymentEntity`)
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Primary key, auto-generated |
| `loanId` | `Long` | Indexed FK → `loans.id` (`ON DELETE CASCADE`) |
| `amountPaid` | `Double` | Partial or full repayment amount |
| `paymentMode` | `PaymentMode` | Payment mode used for this repayment |
| `timestamp` | `Long` | Indexed; epoch ms of repayment |

#### 4. `budgets` (`BudgetEntity`)
| Column | Type | Notes |
| :--- | :--- | :--- |
| `monthYear` | `String` | Primary key, format `"YYYY-MM"` (e.g., `"2026-12"`) |
| `limitAmount` | `Double` | Monthly spending budget limit |

#### 5. `reminders` (`ReminderEntity`) — *Added in v2*
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Primary key, auto-generated |
| `title` | `String` | Notification title |
| `message` | `String` | Optional note/body (default `""`) |
| `dayOfMonth` | `Int` | `1`–`31` (clamped to month's last valid day) |
| `hour` | `Int` | `0`–`23` (default `9`) |
| `minute` | `Int` | `0`–`59` (default `0`) |
| `isRecurringMonthly` | `Boolean` | Default `true` (if `false`, auto-disables after firing) |
| `isEnabled` | `Boolean` | Default `true` |
| `createdTimestamp` | `Long` | Epoch ms when created |

---

## Categories & Payment Modes

### Expense Categories (`ExpenseCategory`)
| Category | Icon |
| :--- | :--- |
| `Food` | Text pill |
| `Travel` | Text pill |
| `Bills` | Text pill |
| `Shopping` | Text pill |
| `Health` | Text pill |
| **`EMI`** | Custom vector icon (`ic_category_emi.xml`) |
| **`Savings`** | Custom vector icon (`ic_category_savings.xml`) |
| `Other` | Text pill |

### Payment Modes (`PaymentMode`)
- `UPI` (`"UPI"`)
- `CASH` (`"Cash"`)
- `CREDIT_CARD` (`"Credit Card"`)
- `DEBIT_CARD` (`"Debit Card"`)
- `BANK_TRANSFER` (`"Bank Transfer"`)

---

## Design System & Aesthetics

- **Light Palette**: Warm alabaster background (`#F6F6F3`), crisp white cards (`#FFFFFF`), `1dp` border (`#E5E5DF`), surface variant pills (`#EFEEE9`), primary text (`#141514`), muted emerald (`#1A7F5A` / soft `#E5F3EC`), soft coral (`#C44545` / soft `#FAEAEA`), muted amber (`#B36E12` / soft `#F9F0E0`).
- **Dark Palette**: Calm charcoal background (`#0F1110`), elevated surface (`#181B19`), subtle border (`#292D2A`), variant pills (`#222623`), primary text (`#F2F3F0`), emerald (`#4AC296` / soft `#172F26`), coral (`#EF7E7E` / soft `#331D1D`), amber (`#E8B05A` / soft `#312614`).
- **Typography**: System sans-serif with tight headline tracking and **`fontFeatureSettings = "tnum"`** (tabular numerals) so financial figures align vertically.
- **Formatting**: Indian rupee (`₹`) with `en-IN` grouping (e.g., `₹1,25,000`), hiding `.00` for whole numbers and showing 2 decimals when fractional.
- **Icons**: 22 custom lightweight `24dp` XML vector drawables in `res/drawable/` (zero `material-icons-extended` bloat).

---

## Permissions & Privacy Posture

| Permission | Declared? | Reason |
| :--- | :---: | :--- |
| `android.permission.INTERNET` | **NO** | Strictly offline app. |
| `READ/WRITE/MANAGE_EXTERNAL_STORAGE` | **NO** | Backup & Excel export use Android SAF file pickers. |
| `android.permission.POST_NOTIFICATIONS` | **Yes** | Optional runtime permission on Android 13+ for Month-End & custom reminders. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | **Yes** | Re-schedules enabled custom reminders after device restart. |

- `android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml` excluding database & shared prefs from automatic cloud/device backups (you control backups explicitly via SAF JSON export).

---

## Architecture & Source File Map

Follows clean **MVVM + Repository** architecture with manual lightweight dependency wiring inside `MiniFinanceApp`:

```text
app/src/main/java/com/minifinance/tracker/
├── MiniFinanceApp.kt                  # App container, notification channels, WorkManager init
├── MainActivity.kt                    # Edge-to-edge host, POST_NOTIFICATIONS prompt, tab deep link
├── QuickAddActivity.kt                # Translucent dialog activity launched from widgets
├── data/
│   ├── model/Enums.kt                 # PaymentMode, LoanType, ExpenseCategory, QuickAddTab
│   ├── local/
│   │   ├── Entities.kt                # Expense, Loan, Repayment, Budget, Reminder entities
│   │   ├── Converters.kt              # Enum <-> String Room TypeConverters
│   │   ├── LoanWithRepayments.kt      # Room @Relation model
│   │   ├── Daos.kt                    # ExpenseDao, LoanDao, RepaymentDao, BudgetDao, ReminderDao
│   │   └── AppDatabase.kt             # Room DB v2 + explicit MIGRATION_1_2
│   ├── prefs/AppPreferences.kt        # SharedPreferences (last backup timestamp, notif prompt flag)
│   ├── backup/
│   │   ├── BackupModels.kt            # @Serializable DTOs (v1/v2 compatible) & preview models
│   │   └── BackupManager.kt           # SAF JSON export, validation, atomic Replace/Merge restore
│   ├── export/
│   │   └── MonthlyExcelExporter.kt    # Pure-Kotlin ZipOutputStream OOXML 3-sheet .xlsx writer
│   └── repository/
│       └── FinanceRepository.kt       # Single source of truth, transactions, widget & alarm sync
├── reminder/
│   ├── ReminderScheduler.kt           # AlarmManager scheduler, month clamping, channel & formatters
│   ├── ReminderReceiver.kt            # BroadcastReceiver posting notifications & rescheduling
│   └── BootReceiver.kt                # Restores enabled alarms on BOOT_COMPLETED
├── worker/
│   └── MonthEndReportWorker.kt        # Self-rescheduling WorkManager last-day-of-month alert
├── widget/
│   ├── FinanceWidget.kt               # 4x2 Quick Action widget (body opens MainActivity)
│   ├── FinanceWidgetReceiver.kt
│   ├── QuickExpenseWidget.kt          # 2x1 "+ Expense" resizable widget
│   ├── QuickExpenseWidgetReceiver.kt
│   ├── ShortcutExpenseWidget.kt       # 1x1 "+" fixed shortcut tile
│   └── ShortcutExpenseWidgetReceiver.kt
├── util/
│   └── Formatters.kt                  # en-IN currency, dates, day headers, month ranges, overdue check
└── ui/
    ├── theme/ (Color.kt, Type.kt, Theme.kt)
    ├── components/ (CommonComponents.kt, QuickAddSheet.kt)
    ├── navigation/AppNavHost.kt       # 3-tab NavHost + Backup & Reminders routes
    ├── home/ (HomeViewModel.kt, HomeScreen.kt)
    ├── people/ (PeopleViewModel.kt, PeopleScreen.kt)
    ├── summary/ (SummaryViewModel.kt, SummaryScreen.kt)
    ├── reminders/ (RemindersViewModel.kt, RemindersScreen.kt)
    └── backup/ (BackupViewModel.kt, BackupScreen.kt)
```

---

## Tech Stack & Exact Dependencies

From `gradle/libs.versions.toml`:

| Component | Version |
| :--- | :--- |
| Android Gradle Plugin (`agp`) | `9.1.1` (built-in Kotlin support) |
| Gradle Wrapper | `9.3.1` |
| Kotlin Compiler Plugins (`compose`, `serialization`) | `2.3.10` |
| KSP | `2.3.6` |
| Jetpack Compose BOM | `2026.08.00` |
| AndroidX Core KTX | `1.18.0` |
| Lifecycle (`runtime-ktx`, `runtime-compose`, `viewmodel-compose`) | `2.10.0` |
| Activity Compose | `1.12.2` |
| Navigation Compose | `2.9.6` |
| Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.8.4` |
| Jetpack Glance (`glance-appwidget`, `glance-material3`) | `1.2.0` |
| WorkManager (`work-runtime-ktx`) | `2.11.0` |
| Kotlinx Serialization JSON | `1.10.0` |
| Kotlinx Coroutines Android | `1.10.2` |

---

## Building & Installing

### Option 1: Android Studio
1. Open `/Users/shubhammishra1101/shubham_development/MiniFinanceTracker` in Android Studio.
2. Let Gradle sync finish.
3. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option 2: Terminal (with Gradle Wrapper)
```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
gradle wrapper --gradle-version 9.3.1
./gradlew assembleDebug
```
The compiled debug APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Git Notes
- `.gitignore` is configured to **keep `.apk` files tracked** (`!*.apk` and `!app/build/outputs/apk/**/*.apk`) so APKs can be pushed directly to Git for phone downloads.
- `app/schemas/` is tracked to version Room migrations (`1.json`, `2.json`).
- Personal exported backups (`finance_backup_*.json`), keystores, `local.properties`, and Gradle/build caches remain ignored.
