-- ============================================================================
-- Finsche — Supabase Migration 002: Server-Side Recurring Transaction Processor
-- ============================================================================
-- Run this after enabling pg_cron in Supabase Dashboard -> Database -> Extensions.

CREATE OR REPLACE FUNCTION public.process_due_recurring_transactions()
RETURNS INT
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    rec RECORD;
    v_processed INT := 0;
    v_tx_id UUID;
    v_next DATE;
BEGIN
    FOR rec IN
        SELECT *
        FROM public.recurring_transactions
        WHERE status = 'ACTIVE'
          AND next_occurrence <= CURRENT_DATE
          AND (end_date IS NULL OR next_occurrence <= end_date)
        FOR UPDATE SKIP LOCKED
    LOOP
        -- Unique index (recurring_id, tx_date) guarantees zero duplicates
        BEGIN
            INSERT INTO public.transactions (
                user_id, bank_account_id, category_id, category_name, transaction_type,
                title, amount, counterparty, notes, tx_date, recurring_id
            ) VALUES (
                rec.user_id, rec.bank_account_id, rec.category_id, rec.title, rec.transaction_type,
                rec.title, rec.amount, rec.counterparty, COALESCE(rec.notes, 'Recurring auto-entry'),
                rec.next_occurrence, rec.id
            ) RETURNING id INTO v_tx_id;

            IF rec.transaction_type = 'INCOME' THEN
                UPDATE public.bank_accounts SET current_balance = current_balance + rec.amount WHERE id = rec.bank_account_id;
            ELSIF rec.transaction_type = 'EXPENSE' THEN
                UPDATE public.bank_accounts SET current_balance = current_balance - rec.amount WHERE id = rec.bank_account_id;
            ELSIF rec.transaction_type = 'SAVING' THEN
                UPDATE public.bank_accounts SET current_balance = current_balance - rec.amount WHERE id = rec.bank_account_id;
                INSERT INTO public.savings (
                    user_id, bank_account_id, category_id, category_name, amount, saving_date,
                    notes, is_recurring, recurring_id, transaction_id
                ) VALUES (
                    rec.user_id, rec.bank_account_id, rec.category_id, rec.title, rec.amount,
                    rec.next_occurrence, COALESCE(rec.notes, ''), TRUE, rec.id, v_tx_id
                );
            END IF;

            v_processed := v_processed + 1;
        EXCEPTION WHEN unique_violation THEN
            -- Already processed for this occurrence date; safely advance schedule
            NULL;
        END;

        v_next := CASE rec.frequency
            WHEN 'DAILY' THEN rec.next_occurrence + INTERVAL '1 day'
            WHEN 'WEEKLY' THEN rec.next_occurrence + INTERVAL '7 days'
            WHEN 'MONTHLY' THEN rec.next_occurrence + INTERVAL '1 month'
            WHEN 'YEARLY' THEN rec.next_occurrence + INTERVAL '1 year'
            ELSE rec.next_occurrence + (COALESCE(rec.interval_days, 30) || ' days')::INTERVAL
        END;

        UPDATE public.recurring_transactions
        SET last_processed_date = rec.next_occurrence,
            next_occurrence = v_next,
            status = CASE WHEN end_date IS NOT NULL AND v_next > end_date THEN 'STOPPED' ELSE status END
        WHERE id = rec.id;

        INSERT INTO public.notifications (user_id, title, message, notification_type, reference_id)
        VALUES (
            rec.user_id,
            'Recurring entry recorded',
            rec.title || ' was automatically recorded on ' || rec.next_occurrence::TEXT,
            'RECURRING',
            rec.id
        );
    END LOOP;

    RETURN v_processed;
END;
$$;

-- Schedule to run daily at 01:00 UTC (uncomment after enabling pg_cron)
-- SELECT cron.schedule(
--     'finsche-process-recurring',
--     '0 1 * * *',
--     $$SELECT public.process_due_recurring_transactions();$$
-- );
