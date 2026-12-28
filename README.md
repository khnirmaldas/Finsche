# Finsche — Personal Finance & Group Expense Management App

> **"Your Money, Organized"**

Finsche is a native Android fintech application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room (offline-first SQLite)**, and **Supabase** (**PostgreSQL + Auth + Storage + RLS**).

## Brand Identity
Uses the supplied official Finsche brand assets (never replaced):
- Full logo with wordmark & tagline: `app/src/main/res/drawable-nodpi/finsche_logo_full.png`
- Brand icon & adaptive launcher icon: `app/src/main/res/drawable-nodpi/finsche_logo_icon.png` + `mipmap-*`
- Palette: Teal `#50BE9B`, Blue `#5585C1`, Navy `#25245F`, White `#FFFFFF`, Light Background `#F7F9FC`

## Key Features Implemented
- **Splash, 3-Step Onboarding & Auth**: Animated Navy wave splash screen with persistent session routing, 3-step onboarding pager, Google OAuth (Android Credential Manager → Supabase `IDToken`), Email Sign-In / Sign-Up, Forgot Password, and honest Local Mode banner when Supabase keys are not yet configured.
- **Home Dashboard**: Header with Finsche logo, greeting, notification bell (badge + read state), profile avatar, month/year selector, **hidden-by-default balance card** (`₹ ••••••` with eye toggle), Income/Expenses/Savings summary cards, monthly cash flow, active budgets progress, and recent transactions with *See All*.
- **Transactions & Bank Accounts**: Center `+` modal sheet (Expense default / Income / Saving & Transfer). Full Expense flow (including **Vehicle → Petrol / Maintenance / Insurance / Other**, custom category Add/Edit/Delete, credit/debt tracking, recurring toggle OFF by default), Income flow, separate Saving (SIP, Atal Pension Yojana, Fixed Deposit, Chitty, Other + custom) & Transfer flows, and full Bank Account CRUD (primary account auto-selection, archive protection when history exists, per-account history).
- **Budgets, Group Splitting & Settlements**: Personal/Travel/Event/Group/Custom budgets, participant management, all **5 split methods** (Equal selected, Custom amounts, Percentage, By headcount, Specific participants — verified with the 12-people / 6-ticket ₹12,000 → ₹2,000 test), automatic single-entry sync when the current user pays, *You will get* / *You owe* settlement checkboxes, confirmation dialog selecting the settlement bank account, immutable audit log, and idempotency keys preventing duplicate settlements.
- **Insights & Analytics**: Weekly / Monthly / Yearly / Custom filters, Income/Expense/Savings/Cash Flow summary, native Compose **Donut**, **Spending Trend Line**, **Income vs Expense Bar**, and **Savings Growth Line** charts, budget performance bars, and data-backed observations (only generated when real data exists).
- **Recurring Transactions**: Expenses / Income / Savings tabs, Daily/Weekly/Monthly/Yearly/Custom intervals, Edit/Pause/Resume/Stop, idempotent local processing, plus server-side PostgreSQL `pg_cron` processor (`supabase/migrations/002_recurring_cron.sql`).
- **Security & Privacy**: `FLAG_SECURE` screenshot protection toggle, hidden-by-default balance mask, no sensitive balances in notifications, `android:allowBackup="false"`, and zero hardcoded `service_role` keys.

## Architecture
- `core/` — Theme, Indian currency (`₹1,23,456`) & date formatters, DataStore preferences, Supabase client factory
- `domain/` — Clean domain models, `SplitCalculator`, `GroupBalanceCalculator`, `RecurrenceCalculator`, `InsightGenerator`
- `data/` — Room SQLite database (13 tables mirroring PostgreSQL), DAOs, mappers, `AuthRepository`, `FinscheRepository` (atomic `withTransaction` balance updates)
- `di/` — Hilt singleton modules
- `ui/` — Reusable components, Compose Canvas charts, navigation host with persistent 5-tab bottom bar + center `+` button, and all feature screens

## Build & Setup
1. **Supabase Backend (optional for local mode, required for cloud sync & Google OAuth)**:
   Follow [`supabase/README.md`](supabase/README.md) to run migrations `001_initial_schema.sql` and `002_recurring_cron.sql`, then add your keys to `local.properties` (see `local.properties.example`).
2. **Build & Test**:
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```
   - Debug APK output (configured on native APFS to avoid exFAT AppleDouble `._*` conflicts): `~/.cache/finsche-build/app/outputs/apk/debug/app-debug.apk`
   - Unit test suite (`FinancialCalculatorsTest`): covers Goa Trip 12-people / 6-ticket ₹12,000 → ₹2,000 splitting, rounding reconciliation, percentage validation, settlement debt clearing, Indian currency grouping & masking, recurrence advancement, and insight generation.
# Finsche
