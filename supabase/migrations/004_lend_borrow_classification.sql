-- Explicit Lend & Borrow classification and optional due date for group_expenses.
-- Non-destructive: existing trip, tour, hotel, food, transport, and shared group
-- expenses default to is_lend_borrow = FALSE and are never inferred as Lend/Borrow.

ALTER TABLE public.group_expenses
    ADD COLUMN IF NOT EXISTS is_lend_borrow BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE public.group_expenses
    ADD COLUMN IF NOT EXISTS due_date DATE;

-- Backfill only explicitly created direct Lent/Borrowed records in the internal Split Expenses budget.
UPDATE public.group_expenses ge
SET is_lend_borrow = TRUE
FROM public.budgets b
WHERE ge.budget_id = b.id
  AND LOWER(b.name) = 'split expenses'
  AND b.budget_type = 'GROUP'
  AND ge.category_name IN ('Lent', 'Borrowed');

CREATE INDEX IF NOT EXISTS idx_group_expenses_lend_borrow
    ON public.group_expenses (created_by, is_lend_borrow, expense_date DESC)
    WHERE is_lend_borrow = TRUE;
