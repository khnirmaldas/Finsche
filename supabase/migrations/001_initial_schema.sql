-- ============================================================================
-- Finsche — "Your Money, Organized"
-- Supabase PostgreSQL Schema Migration 001: Tables, Indexes, RLS, Atomic RPCs
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Helper: updated_at trigger
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

-- ============================================================================
-- 1. PROFILES
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL DEFAULT '',
    email TEXT NOT NULL,
    phone TEXT DEFAULT '',
    avatar_url TEXT,
    currency_code TEXT NOT NULL DEFAULT 'INR',
    currency_symbol TEXT NOT NULL DEFAULT '₹',
    hide_balance_default BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 2. BANK ACCOUNTS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.bank_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    bank_name TEXT NOT NULL,
    account_holder TEXT NOT NULL,
    account_type TEXT NOT NULL CHECK (account_type IN ('SAVINGS', 'CURRENT', 'CREDIT', 'WALLET', 'CASH', 'OTHER')),
    last_four_digits TEXT CHECK (char_length(last_four_digits) <= 4),
    opening_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    current_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    color_hex TEXT DEFAULT '#25245F',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_bank_accounts_user ON public.bank_accounts(user_id);
CREATE UNIQUE INDEX idx_bank_accounts_one_primary
    ON public.bank_accounts(user_id)
    WHERE is_primary = TRUE AND is_archived = FALSE;

CREATE TRIGGER trg_bank_accounts_updated_at
    BEFORE UPDATE ON public.bank_accounts
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 3. CATEGORIES (supports parent/subcategory hierarchy, e.g. Vehicle -> Petrol)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE, -- NULL for system defaults
    parent_id UUID REFERENCES public.categories(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category_type TEXT NOT NULL CHECK (category_type IN ('EXPENSE', 'INCOME', 'SAVING', 'GROUP')),
    icon_name TEXT NOT NULL DEFAULT 'category',
    color_hex TEXT NOT NULL DEFAULT '#5585C1',
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_categories_user ON public.categories(user_id);
CREATE INDEX idx_categories_type ON public.categories(category_type);
CREATE INDEX idx_categories_parent ON public.categories(parent_id);

CREATE TRIGGER trg_categories_updated_at
    BEFORE UPDATE ON public.categories
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 4. BUDGETS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.budgets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    description TEXT DEFAULT '',
    budget_type TEXT NOT NULL CHECK (budget_type IN ('PERSONAL', 'TRAVEL', 'EVENT', 'GROUP', 'CUSTOM')),
    total_allocated NUMERIC(14,2) NOT NULL CHECK (total_allocated >= 0),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    cover_image_url TEXT,
    category_ids UUID[] DEFAULT '{}',
    is_shared BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_date >= start_date)
);

CREATE INDEX idx_budgets_owner ON public.budgets(owner_id);
CREATE INDEX idx_budgets_dates ON public.budgets(start_date, end_date);

CREATE TRIGGER trg_budgets_updated_at
    BEFORE UPDATE ON public.budgets
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 5. BUDGET MEMBERS (supports both Finsche users and external participants)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.budget_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    budget_id UUID NOT NULL REFERENCES public.budgets(id) ON DELETE CASCADE,
    user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    display_name TEXT NOT NULL,
    email TEXT,
    phone TEXT,
    role TEXT NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER')),
    is_external BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_budget_members_budget ON public.budget_members(budget_id);
CREATE INDEX idx_budget_members_user ON public.budget_members(user_id);

CREATE TRIGGER trg_budget_members_updated_at
    BEFORE UPDATE ON public.budget_members
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 6. RECURRING TRANSACTIONS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.recurring_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    bank_account_id UUID NOT NULL REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    category_id UUID REFERENCES public.categories(id) ON DELETE SET NULL,
    transaction_type TEXT NOT NULL CHECK (transaction_type IN ('EXPENSE', 'INCOME', 'SAVING')),
    title TEXT NOT NULL,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    counterparty TEXT,
    notes TEXT DEFAULT '',
    frequency TEXT NOT NULL CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY', 'CUSTOM')),
    interval_days INT CHECK (interval_days IS NULL OR interval_days > 0),
    start_date DATE NOT NULL,
    end_date DATE,
    next_occurrence DATE NOT NULL,
    last_processed_date DATE,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED', 'STOPPED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_recurring_user_status ON public.recurring_transactions(user_id, status);
CREATE INDEX idx_recurring_due ON public.recurring_transactions(next_occurrence) WHERE status = 'ACTIVE';

CREATE TRIGGER trg_recurring_updated_at
    BEFORE UPDATE ON public.recurring_transactions
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 7. TRANSACTIONS (Single source of truth for personal cash ledger)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    bank_account_id UUID NOT NULL REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    category_id UUID REFERENCES public.categories(id) ON DELETE SET NULL,
    category_name TEXT NOT NULL DEFAULT 'Others',
    subcategory_name TEXT,
    transaction_type TEXT NOT NULL CHECK (transaction_type IN ('EXPENSE', 'INCOME', 'SAVING', 'TRANSFER_OUT', 'TRANSFER_IN', 'SETTLEMENT_IN', 'SETTLEMENT_OUT')),
    title TEXT NOT NULL,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    counterparty TEXT,
    notes TEXT DEFAULT '',
    tx_date DATE NOT NULL,
    is_credit_debt BOOLEAN NOT NULL DEFAULT FALSE,
    budget_id UUID REFERENCES public.budgets(id) ON DELETE SET NULL,
    group_expense_id UUID,
    recurring_id UUID REFERENCES public.recurring_transactions(id) ON DELETE SET NULL,
    transfer_id UUID,
    settlement_id UUID,
    idempotency_key TEXT UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_user_date ON public.transactions(user_id, tx_date DESC);
CREATE INDEX idx_transactions_bank ON public.transactions(bank_account_id);
CREATE INDEX idx_transactions_budget ON public.transactions(budget_id);
CREATE INDEX idx_transactions_type ON public.transactions(user_id, transaction_type);
-- Prevent duplicate auto-generated recurring entries for the same date
CREATE UNIQUE INDEX idx_transactions_recurring_unique
    ON public.transactions(recurring_id, tx_date)
    WHERE recurring_id IS NOT NULL;

CREATE TRIGGER trg_transactions_updated_at
    BEFORE UPDATE ON public.transactions
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 8. SAVINGS (tracked separately from ordinary expenses)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.savings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    bank_account_id UUID NOT NULL REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    category_id UUID REFERENCES public.categories(id) ON DELETE SET NULL,
    category_name TEXT NOT NULL,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    saving_date DATE NOT NULL,
    notes TEXT DEFAULT '',
    is_recurring BOOLEAN NOT NULL DEFAULT FALSE,
    recurring_id UUID REFERENCES public.recurring_transactions(id) ON DELETE SET NULL,
    transaction_id UUID REFERENCES public.transactions(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_savings_user_date ON public.savings(user_id, saving_date DESC);

CREATE TRIGGER trg_savings_updated_at
    BEFORE UPDATE ON public.savings
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 9. TRANSFERS (never counted as income or expense)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.transfers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    source_account_id UUID NOT NULL REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    destination_account_id UUID NOT NULL REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    transfer_date DATE NOT NULL,
    notes TEXT DEFAULT '',
    out_transaction_id UUID REFERENCES public.transactions(id) ON DELETE SET NULL,
    in_transaction_id UUID REFERENCES public.transactions(id) ON DELETE SET NULL,
    idempotency_key TEXT UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (source_account_id <> destination_account_id)
);

CREATE INDEX idx_transfers_user_date ON public.transfers(user_id, transfer_date DESC);

CREATE TRIGGER trg_transfers_updated_at
    BEFORE UPDATE ON public.transfers
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 10. GROUP EXPENSES
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.group_expenses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    budget_id UUID NOT NULL REFERENCES public.budgets(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    paid_by_member_id UUID NOT NULL REFERENCES public.budget_members(id) ON DELETE RESTRICT,
    paid_by_user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    category_name TEXT NOT NULL,
    description TEXT NOT NULL,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    expense_date DATE NOT NULL,
    split_method TEXT NOT NULL CHECK (split_method IN ('EQUAL_SELECTED', 'CUSTOM_AMOUNT', 'PERCENTAGE', 'BY_HEADCOUNT', 'SPECIFIC_PARTICIPANTS')),
    linked_transaction_id UUID REFERENCES public.transactions(id) ON DELETE SET NULL,
    idempotency_key TEXT UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_group_expenses_budget ON public.group_expenses(budget_id, expense_date DESC);

CREATE TRIGGER trg_group_expenses_updated_at
    BEFORE UPDATE ON public.group_expenses
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 11. EXPENSE SPLITS
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.expense_splits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_expense_id UUID NOT NULL REFERENCES public.group_expenses(id) ON DELETE CASCADE,
    member_id UUID NOT NULL REFERENCES public.budget_members(id) ON DELETE CASCADE,
    user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    owed_amount NUMERIC(14,2) NOT NULL CHECK (owed_amount >= 0),
    percentage NUMERIC(7,4),
    is_payer BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (group_expense_id, member_id)
);

CREATE INDEX idx_expense_splits_expense ON public.expense_splits(group_expense_id);
CREATE INDEX idx_expense_splits_member ON public.expense_splits(member_id);

-- ============================================================================
-- 12. SETTLEMENTS (audit log + idempotent duplicate prevention)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.settlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    budget_id UUID NOT NULL REFERENCES public.budgets(id) ON DELETE CASCADE,
    recorded_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    from_member_id UUID NOT NULL REFERENCES public.budget_members(id) ON DELETE RESTRICT,
    to_member_id UUID NOT NULL REFERENCES public.budget_members(id) ON DELETE RESTRICT,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    direction TEXT NOT NULL CHECK (direction IN ('RECEIVE', 'PAY')),
    bank_account_id UUID REFERENCES public.bank_accounts(id) ON DELETE RESTRICT,
    linked_transaction_id UUID REFERENCES public.transactions(id) ON DELETE SET NULL,
    settlement_date DATE NOT NULL DEFAULT CURRENT_DATE,
    notes TEXT DEFAULT '',
    status TEXT NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('PENDING', 'CONFIRMED', 'REVERSED')),
    idempotency_key TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_settlements_budget ON public.settlements(budget_id);

CREATE TRIGGER trg_settlements_updated_at
    BEFORE UPDATE ON public.settlements
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 13. NOTIFICATIONS (never store sensitive account balances here)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    notification_type TEXT NOT NULL CHECK (notification_type IN ('BUDGET', 'RECURRING', 'GROUP', 'SETTLEMENT', 'SECURITY', 'SYSTEM')),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    reference_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_unread ON public.notifications(user_id, is_read, created_at DESC);

-- ============================================================================
-- ROW LEVEL SECURITY (RLS)
-- ============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.bank_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.budgets ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.budget_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recurring_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.savings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transfers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.group_expenses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.expense_splits ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.settlements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

-- Helper: check if authenticated user can access a budget
CREATE OR REPLACE FUNCTION public.is_budget_member(target_budget_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
SECURITY DEFINER
STABLE
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.budgets b
        WHERE b.id = target_budget_id AND b.owner_id = auth.uid()
    ) OR EXISTS (
        SELECT 1 FROM public.budget_members m
        WHERE m.budget_id = target_budget_id AND m.user_id = auth.uid()
    );
$$;

-- Personal tables: strict owner isolation
CREATE POLICY "profiles_select_own" ON public.profiles FOR SELECT USING (id = auth.uid());
CREATE POLICY "profiles_insert_own" ON public.profiles FOR INSERT WITH CHECK (id = auth.uid());
CREATE POLICY "profiles_update_own" ON public.profiles FOR UPDATE USING (id = auth.uid()) WITH CHECK (id = auth.uid());

CREATE POLICY "bank_accounts_own" ON public.bank_accounts FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());

CREATE POLICY "categories_select" ON public.categories FOR SELECT USING (is_system = TRUE OR user_id = auth.uid());
CREATE POLICY "categories_insert_own" ON public.categories FOR INSERT WITH CHECK (user_id = auth.uid() AND is_system = FALSE);
CREATE POLICY "categories_update_own" ON public.categories FOR UPDATE USING (user_id = auth.uid() AND is_system = FALSE);
CREATE POLICY "categories_delete_own" ON public.categories FOR DELETE USING (user_id = auth.uid() AND is_system = FALSE);

CREATE POLICY "recurring_own" ON public.recurring_transactions FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
CREATE POLICY "transactions_own" ON public.transactions FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
CREATE POLICY "savings_own" ON public.savings FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
CREATE POLICY "transfers_own" ON public.transfers FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
CREATE POLICY "notifications_own" ON public.notifications FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());

-- Group tables: authorized owner or member access
CREATE POLICY "budgets_select_member" ON public.budgets FOR SELECT USING (public.is_budget_member(id));
CREATE POLICY "budgets_insert_owner" ON public.budgets FOR INSERT WITH CHECK (owner_id = auth.uid());
CREATE POLICY "budgets_update_owner" ON public.budgets FOR UPDATE USING (owner_id = auth.uid());
CREATE POLICY "budgets_delete_owner" ON public.budgets FOR DELETE USING (owner_id = auth.uid());

CREATE POLICY "budget_members_select" ON public.budget_members FOR SELECT USING (public.is_budget_member(budget_id));
CREATE POLICY "budget_members_modify" ON public.budget_members FOR ALL
    USING (EXISTS (SELECT 1 FROM public.budgets b WHERE b.id = budget_id AND b.owner_id = auth.uid()))
    WITH CHECK (EXISTS (SELECT 1 FROM public.budgets b WHERE b.id = budget_id AND b.owner_id = auth.uid()));

CREATE POLICY "group_expenses_select" ON public.group_expenses FOR SELECT USING (public.is_budget_member(budget_id));
CREATE POLICY "group_expenses_insert" ON public.group_expenses FOR INSERT WITH CHECK (public.is_budget_member(budget_id) AND created_by = auth.uid());
CREATE POLICY "group_expenses_update" ON public.group_expenses FOR UPDATE USING (created_by = auth.uid());
CREATE POLICY "group_expenses_delete" ON public.group_expenses FOR DELETE USING (created_by = auth.uid());

CREATE POLICY "expense_splits_select" ON public.expense_splits FOR SELECT
    USING (EXISTS (SELECT 1 FROM public.group_expenses ge WHERE ge.id = group_expense_id AND public.is_budget_member(ge.budget_id)));
CREATE POLICY "expense_splits_insert" ON public.expense_splits FOR INSERT
    WITH CHECK (EXISTS (SELECT 1 FROM public.group_expenses ge WHERE ge.id = group_expense_id AND public.is_budget_member(ge.budget_id)));

CREATE POLICY "settlements_select" ON public.settlements FOR SELECT USING (public.is_budget_member(budget_id));
CREATE POLICY "settlements_insert" ON public.settlements FOR INSERT WITH CHECK (public.is_budget_member(budget_id) AND recorded_by = auth.uid());

-- ============================================================================
-- AUTH TRIGGER: Auto-create profile on signup
-- ============================================================================
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
BEGIN
    INSERT INTO public.profiles (id, full_name, email, avatar_url)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data ->> 'full_name', NEW.raw_user_meta_data ->> 'name', split_part(NEW.email, '@', 1)),
        COALESCE(NEW.email, ''),
        NEW.raw_user_meta_data ->> 'avatar_url'
    )
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- ============================================================================
-- ATOMIC RPCs (Prevent race conditions & partial balance updates)
-- ============================================================================

-- 1. Create Expense & decrement bank balance atomically
CREATE OR REPLACE FUNCTION public.create_expense_tx(
    p_bank_account_id UUID,
    p_category_id UUID,
    p_category_name TEXT,
    p_subcategory_name TEXT,
    p_title TEXT,
    p_amount NUMERIC,
    p_tx_date DATE,
    p_notes TEXT,
    p_is_credit_debt BOOLEAN DEFAULT FALSE,
    p_budget_id UUID DEFAULT NULL,
    p_idempotency_key TEXT DEFAULT NULL
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_tx_id UUID;
    v_owner UUID;
BEGIN
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Expense amount must be positive';
    END IF;

    SELECT user_id INTO v_owner FROM public.bank_accounts WHERE id = p_bank_account_id FOR UPDATE;
    IF v_owner IS NULL OR v_owner <> auth.uid() THEN
        RAISE EXCEPTION 'Unauthorized bank account';
    END IF;

    IF p_idempotency_key IS NOT NULL THEN
        SELECT id INTO v_tx_id FROM public.transactions WHERE idempotency_key = p_idempotency_key;
        IF v_tx_id IS NOT NULL THEN
            RETURN v_tx_id;
        END IF;
    END IF;

    INSERT INTO public.transactions (
        user_id, bank_account_id, category_id, category_name, subcategory_name,
        transaction_type, title, amount, notes, tx_date, is_credit_debt, budget_id, idempotency_key
    ) VALUES (
        auth.uid(), p_bank_account_id, p_category_id, p_category_name, p_subcategory_name,
        'EXPENSE', p_title, p_amount, COALESCE(p_notes, ''), p_tx_date, p_is_credit_debt, p_budget_id, p_idempotency_key
    ) RETURNING id INTO v_tx_id;

    UPDATE public.bank_accounts
    SET current_balance = current_balance - p_amount
    WHERE id = p_bank_account_id;

    RETURN v_tx_id;
END;
$$;

-- 2. Create Income & increment bank balance atomically
CREATE OR REPLACE FUNCTION public.create_income_tx(
    p_bank_account_id UUID,
    p_category_id UUID,
    p_category_name TEXT,
    p_counterparty TEXT,
    p_amount NUMERIC,
    p_tx_date DATE,
    p_notes TEXT,
    p_idempotency_key TEXT DEFAULT NULL
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_tx_id UUID;
    v_owner UUID;
BEGIN
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Income amount must be positive';
    END IF;

    SELECT user_id INTO v_owner FROM public.bank_accounts WHERE id = p_bank_account_id FOR UPDATE;
    IF v_owner IS NULL OR v_owner <> auth.uid() THEN
        RAISE EXCEPTION 'Unauthorized bank account';
    END IF;

    INSERT INTO public.transactions (
        user_id, bank_account_id, category_id, category_name, transaction_type,
        title, amount, counterparty, notes, tx_date, idempotency_key
    ) VALUES (
        auth.uid(), p_bank_account_id, p_category_id, p_category_name, 'INCOME',
        COALESCE(NULLIF(p_counterparty, ''), p_category_name), p_amount, p_counterparty,
        COALESCE(p_notes, ''), p_tx_date, p_idempotency_key
    ) RETURNING id INTO v_tx_id;

    UPDATE public.bank_accounts
    SET current_balance = current_balance + p_amount
    WHERE id = p_bank_account_id;

    RETURN v_tx_id;
END;
$$;

-- 3. Transfer between two bank accounts (NOT counted as income or expense)
CREATE OR REPLACE FUNCTION public.create_transfer_tx(
    p_source_account_id UUID,
    p_destination_account_id UUID,
    p_amount NUMERIC,
    p_transfer_date DATE,
    p_notes TEXT,
    p_idempotency_key TEXT DEFAULT NULL
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_transfer_id UUID;
    v_out_tx_id UUID;
    v_in_tx_id UUID;
    v_src_owner UUID;
    v_dst_owner UUID;
BEGIN
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Transfer amount must be positive';
    END IF;
    IF p_source_account_id = p_destination_account_id THEN
        RAISE EXCEPTION 'Source and destination accounts must differ';
    END IF;

    SELECT user_id INTO v_src_owner FROM public.bank_accounts WHERE id = p_source_account_id FOR UPDATE;
    SELECT user_id INTO v_dst_owner FROM public.bank_accounts WHERE id = p_destination_account_id FOR UPDATE;
    IF v_src_owner <> auth.uid() OR v_dst_owner <> auth.uid() THEN
        RAISE EXCEPTION 'Unauthorized bank accounts';
    END IF;

    v_transfer_id := gen_random_uuid();

    INSERT INTO public.transactions (
        user_id, bank_account_id, category_name, transaction_type, title, amount, notes, tx_date, transfer_id
    ) VALUES (
        auth.uid(), p_source_account_id, 'Transfer', 'TRANSFER_OUT', 'Bank Transfer (Out)', p_amount, COALESCE(p_notes, ''), p_transfer_date, v_transfer_id
    ) RETURNING id INTO v_out_tx_id;

    INSERT INTO public.transactions (
        user_id, bank_account_id, category_name, transaction_type, title, amount, notes, tx_date, transfer_id
    ) VALUES (
        auth.uid(), p_destination_account_id, 'Transfer', 'TRANSFER_IN', 'Bank Transfer (In)', p_amount, COALESCE(p_notes, ''), p_transfer_date, v_transfer_id
    ) RETURNING id INTO v_in_tx_id;

    INSERT INTO public.transfers (
        id, user_id, source_account_id, destination_account_id, amount, transfer_date, notes,
        out_transaction_id, in_transaction_id, idempotency_key
    ) VALUES (
        v_transfer_id, auth.uid(), p_source_account_id, p_destination_account_id, p_amount, p_transfer_date,
        COALESCE(p_notes, ''), v_out_tx_id, v_in_tx_id, p_idempotency_key
    );

    UPDATE public.bank_accounts SET current_balance = current_balance - p_amount WHERE id = p_source_account_id;
    UPDATE public.bank_accounts SET current_balance = current_balance + p_amount WHERE id = p_destination_account_id;

    RETURN v_transfer_id;
END;
$$;

-- 4. Confirm Settlement atomically & idempotently
CREATE OR REPLACE FUNCTION public.settle_group_balance_tx(
    p_budget_id UUID,
    p_from_member_id UUID,
    p_to_member_id UUID,
    p_amount NUMERIC,
    p_direction TEXT, -- 'RECEIVE' or 'PAY'
    p_bank_account_id UUID,
    p_notes TEXT,
    p_idempotency_key TEXT
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_settlement_id UUID;
    v_tx_id UUID;
    v_owner UUID;
BEGIN
    IF NOT public.is_budget_member(p_budget_id) THEN
        RAISE EXCEPTION 'Unauthorized budget access';
    END IF;
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Settlement amount must be positive';
    END IF;
    IF p_direction NOT IN ('RECEIVE', 'PAY') THEN
        RAISE EXCEPTION 'Invalid settlement direction';
    END IF;

    -- Idempotency guard prevents duplicate settlement processing
    SELECT id INTO v_settlement_id FROM public.settlements WHERE idempotency_key = p_idempotency_key;
    IF v_settlement_id IS NOT NULL THEN
        RETURN v_settlement_id;
    END IF;

    SELECT user_id INTO v_owner FROM public.bank_accounts WHERE id = p_bank_account_id FOR UPDATE;
    IF v_owner <> auth.uid() THEN
        RAISE EXCEPTION 'Unauthorized bank account';
    END IF;

    v_settlement_id := gen_random_uuid();

    INSERT INTO public.transactions (
        user_id, bank_account_id, category_name, transaction_type, title, amount, notes, tx_date, budget_id, settlement_id
    ) VALUES (
        auth.uid(),
        p_bank_account_id,
        'Settlement',
        CASE WHEN p_direction = 'RECEIVE' THEN 'SETTLEMENT_IN' ELSE 'SETTLEMENT_OUT' END,
        CASE WHEN p_direction = 'RECEIVE' THEN 'Group Settlement Received' ELSE 'Group Settlement Paid' END,
        p_amount,
        COALESCE(p_notes, ''),
        CURRENT_DATE,
        p_budget_id,
        v_settlement_id
    ) RETURNING id INTO v_tx_id;

    INSERT INTO public.settlements (
        id, budget_id, recorded_by, from_member_id, to_member_id, amount, direction,
        bank_account_id, linked_transaction_id, notes, status, idempotency_key
    ) VALUES (
        v_settlement_id, p_budget_id, auth.uid(), p_from_member_id, p_to_member_id, p_amount, p_direction,
        p_bank_account_id, v_tx_id, COALESCE(p_notes, ''), 'CONFIRMED', p_idempotency_key
    );

    IF p_direction = 'RECEIVE' THEN
        UPDATE public.bank_accounts SET current_balance = current_balance + p_amount WHERE id = p_bank_account_id;
    ELSE
        UPDATE public.bank_accounts SET current_balance = current_balance - p_amount WHERE id = p_bank_account_id;
    END IF;

    RETURN v_settlement_id;
END;
$$;

-- ============================================================================
-- STORAGE BUCKETS (Avatars & Budget Covers)
-- ============================================================================
INSERT INTO storage.buckets (id, name, public) VALUES ('avatars', 'avatars', TRUE) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public) VALUES ('budget-covers', 'budget-covers', TRUE) ON CONFLICT (id) DO NOTHING;

CREATE POLICY "avatars_upload_own" ON storage.objects FOR INSERT
    WITH CHECK (bucket_id = 'avatars' AND auth.uid()::text = (storage.foldername(name))[1]);
CREATE POLICY "avatars_update_own" ON storage.objects FOR UPDATE
    USING (bucket_id = 'avatars' AND auth.uid()::text = (storage.foldername(name))[1]);
CREATE POLICY "avatars_read_public" ON storage.objects FOR SELECT
    USING (bucket_id = 'avatars');
