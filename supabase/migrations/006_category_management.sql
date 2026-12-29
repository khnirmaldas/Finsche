-- Category Management & Ordering Support
-- Preserves all historical transactions (transactions store category_name/subcategory_name snapshots).

ALTER TABLE public.categories
    ADD COLUMN IF NOT EXISTS sort_order INTEGER NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_categories_parent_sort
    ON public.categories (type, parent_id, sort_order, name);

-- Ensure Food default ordering (1. Beverages, 2. Mess, 3. Groceries, 4. Outside food)
UPDATE public.categories SET sort_order = 11 WHERE id = 'cat_exp_food_bev';
UPDATE public.categories SET sort_order = 12 WHERE id = 'cat_exp_food_mess';
UPDATE public.categories SET sort_order = 13 WHERE id = 'cat_exp_food_groc';
UPDATE public.categories SET sort_order = 14 WHERE id = 'cat_exp_food_outside';
