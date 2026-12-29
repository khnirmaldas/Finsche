-- ============================================================================
-- Finsche — Migration 003: Personal & Group/Event Budget Management
-- Non-destructive extension of existing budgets, budget_members, group_expenses
-- ============================================================================

ALTER TABLE public.budgets
    ADD COLUMN IF NOT EXISTS period TEXT NOT NULL DEFAULT 'MONTHLY'
        CHECK (period IN ('MONTHLY', 'WEEKLY', 'CUSTOM')),
    ADD COLUMN IF NOT EXISTS repeat_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS personal_allocated NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (personal_allocated >= 0),
    ADD COLUMN IF NOT EXISTS currency_symbol TEXT NOT NULL DEFAULT '₹',
    ADD COLUMN IF NOT EXISTS event_category TEXT NOT NULL DEFAULT '';

ALTER TABLE public.budget_members
    ADD COLUMN IF NOT EXISTS planned_budget NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (planned_budget >= 0);

ALTER TABLE public.group_expenses
    ADD COLUMN IF NOT EXISTS expense_scope TEXT NOT NULL DEFAULT 'GROUP'
        CHECK (expense_scope IN ('GROUP', 'PERSONAL'));

CREATE INDEX IF NOT EXISTS idx_budgets_owner_archived
    ON public.budgets(owner_id, is_archived, budget_type);

CREATE INDEX IF NOT EXISTS idx_group_expenses_scope
    ON public.group_expenses(budget_id, expense_scope);

-- Ensure personal event expenses are strictly viewable by the owner or authorized group members
-- (Existing RLS policy group_expenses_select already scopes by is_budget_member(budget_id),
-- and we refine visibility for PERSONAL event expenses to owner/creator or current user.)
DROP POLICY IF EXISTS "group_expenses_select" ON public.group_expenses;
CREATE POLICY "group_expenses_select" ON public.group_expenses
    FOR SELECT
    USING (
        public.is_budget_member(budget_id)
        AND (expense_scope = 'GROUP' OR created_by = auth.uid())
    );
