# Finsche — Supabase Backend Setup Guide

Finsche uses **Supabase PostgreSQL**, **Supabase Auth** (Google OAuth + Email), **Supabase Storage**, and **Row Level Security (RLS)** for cloud authentication, multi-device sync, and group expense collaboration.

> **Security Rule**: Never place the Supabase `service_role` key inside the Android application. Only `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `GOOGLE_WEB_CLIENT_ID` belong in `local.properties`.

## 1. Create a Supabase Project
1. Go to https://supabase.com and create a new project.
2. Copy your **Project URL** and **anon public key** from **Settings → API**.

## 2. Apply Database Migrations
Open **SQL Editor** in Supabase Dashboard and run in order:
1. [`supabase/migrations/001_initial_schema.sql`](migrations/001_initial_schema.sql)
2. [`supabase/migrations/002_recurring_cron.sql`](migrations/002_recurring_cron.sql)

This creates all 13 tables (`profiles`, `bank_accounts`, `categories`, `transactions`, `savings`, `transfers`, `budgets`, `budget_members`, `group_expenses`, `expense_splits`, `settlements`, `recurring_transactions`, `notifications`), RLS policies, atomic RPC balance-update functions, Storage buckets (`avatars`, `budget-covers`), and the idempotent recurring transaction processor.

## 3. Enable `pg_cron` for Server-Side Recurring Entries
1. Go to **Database → Extensions** and enable `pg_cron`.
2. Uncomment the `cron.schedule(...)` block at the bottom of `002_recurring_cron.sql` and run it in the SQL Editor.

## 4. Configure Authentication
1. **Email Auth**: Enabled by default in **Authentication → Providers → Email**.
2. **Google OAuth**:
   - Create an OAuth 2.0 Web Client ID & Android Client ID (with package `com.finsche.app` and your debug/release SHA-1) in Google Cloud Console.
   - Enable **Google** under **Authentication → Providers** in Supabase and paste your Web Client ID & Secret.
   - Add redirect URL `finsche://login-callback` under **Authentication → URL Configuration**.
   - **Note**: Finsche requests only basic identity scopes (`openid`, `email`, `profile`). It does **not** request Gmail permissions during sign-in.

## 5. Configure Android `local.properties`
Copy `local.properties.example` to `local.properties` (already created locally with placeholders) and fill in:
```properties
sdk.dir=/path/to/Android/sdk
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
GOOGLE_WEB_CLIENT_ID=YOUR_GOOGLE_WEB_CLIENT_ID.apps.googleusercontent.com
```

When `SUPABASE_URL` / `SUPABASE_ANON_KEY` are left blank, Finsche runs honestly in **Local Persistence Mode** backed by Room SQLite on device so every feature, calculation, budget, group split, settlement, and chart works immediately without pretending a cloud backend is connected.
