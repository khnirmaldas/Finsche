-- Collaborative Group Budgets, Shareable Trip Invitations & Role-Based RLS Policies
-- Only the group creator (owner) may edit group details, delete the group, remove participants,
-- or manage/revoke invitation links. Authenticated users explicitly join via a valid token RPC.

CREATE TABLE IF NOT EXISTS public.group_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    budget_id UUID NOT NULL REFERENCES public.budgets(id) ON DELETE CASCADE,
    token TEXT NOT NULL UNIQUE,
    created_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    expires_at TIMESTAMPTZ NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    accepted_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_group_invitations_budget ON public.group_invitations(budget_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_group_invitations_token ON public.group_invitations(token);

-- Ensure duplicate active membership cannot occur for the same authenticated user in a group
CREATE UNIQUE INDEX IF NOT EXISTS idx_budget_members_unique_user
    ON public.budget_members (budget_id, user_id)
    WHERE user_id IS NOT NULL;

ALTER TABLE public.group_invitations ENABLE ROW LEVEL SECURITY;

-- Owner-only invite management
DROP POLICY IF EXISTS "group_invitations_owner_select" ON public.group_invitations;
CREATE POLICY "group_invitations_owner_select"
    ON public.group_invitations FOR SELECT
    USING (
        created_by = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = group_invitations.budget_id AND b.owner_id = auth.uid()
        )
    );

DROP POLICY IF EXISTS "group_invitations_owner_insert" ON public.group_invitations;
CREATE POLICY "group_invitations_owner_insert"
    ON public.group_invitations FOR INSERT
    WITH CHECK (
        created_by = auth.uid()
        AND EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = group_invitations.budget_id AND b.owner_id = auth.uid()
        )
    );

DROP POLICY IF EXISTS "group_invitations_owner_update" ON public.group_invitations;
CREATE POLICY "group_invitations_owner_update"
    ON public.group_invitations FOR UPDATE
    USING (
        EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = group_invitations.budget_id AND b.owner_id = auth.uid()
        )
    );

-- Strengthen budget_members DELETE/UPDATE policies: ONLY group owner can remove participants
-- or change membership roles. Joined participants cannot remove others or elevate privileges.
DROP POLICY IF EXISTS "budget_members_owner_delete" ON public.budget_members;
CREATE POLICY "budget_members_owner_delete"
    ON public.budget_members FOR DELETE
    USING (
        EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = budget_members.budget_id AND b.owner_id = auth.uid()
        )
    );

DROP POLICY IF EXISTS "budget_members_owner_update" ON public.budget_members;
CREATE POLICY "budget_members_owner_update"
    ON public.budget_members FOR UPDATE
    USING (
        EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = budget_members.budget_id AND b.owner_id = auth.uid()
        )
    );

-- Group expenses: participants may add expenses they paid; only group owner or expense creator
-- may edit or delete.
DROP POLICY IF EXISTS "group_expenses_member_insert" ON public.group_expenses;
CREATE POLICY "group_expenses_member_insert"
    ON public.group_expenses FOR INSERT
    WITH CHECK (
        created_by = auth.uid()
        AND (
            EXISTS (
                SELECT 1 FROM public.budgets b
                WHERE b.id = group_expenses.budget_id AND b.owner_id = auth.uid()
            )
            OR EXISTS (
                SELECT 1 FROM public.budget_members bm
                WHERE bm.budget_id = group_expenses.budget_id
                  AND bm.user_id = auth.uid()
                  AND bm.role <> 'REMOVED'
            )
        )
    );

DROP POLICY IF EXISTS "group_expenses_owner_or_creator_update" ON public.group_expenses;
CREATE POLICY "group_expenses_owner_or_creator_update"
    ON public.group_expenses FOR UPDATE
    USING (
        created_by = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = group_expenses.budget_id AND b.owner_id = auth.uid()
        )
    );

DROP POLICY IF EXISTS "group_expenses_owner_or_creator_delete" ON public.group_expenses;
CREATE POLICY "group_expenses_owner_or_creator_delete"
    ON public.group_expenses FOR DELETE
    USING (
        created_by = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.budgets b
            WHERE b.id = group_expenses.budget_id AND b.owner_id = auth.uid()
        )
    );

-- Secure preview lookup by invitation token (never auto-joins!)
CREATE OR REPLACE FUNCTION public.get_group_invitation_preview(p_token TEXT)
RETURNS TABLE (
    budget_id UUID,
    trip_name TEXT,
    trip_description TEXT,
    start_date DATE,
    end_date DATE,
    total_allocated NUMERIC,
    currency_symbol TEXT,
    member_count BIGINT,
    is_expired_or_revoked BOOLEAN,
    is_already_member BOOLEAN
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN QUERY
    SELECT
        b.id,
        b.name,
        COALESCE(b.description, ''),
        b.start_date,
        b.end_date,
        b.total_allocated,
        '₹'::TEXT,
        (SELECT COUNT(*) FROM public.budget_members bm WHERE bm.budget_id = b.id AND bm.role <> 'REMOVED'),
        (gi.is_revoked OR gi.expires_at < NOW()),
        EXISTS (
            SELECT 1 FROM public.budget_members bm
            WHERE bm.budget_id = b.id AND bm.user_id = auth.uid() AND bm.role <> 'REMOVED'
        )
    FROM public.group_invitations gi
    JOIN public.budgets b ON b.id = gi.budget_id
    WHERE gi.token = p_token
    LIMIT 1;
END;
$$;

-- Secure explicit join RPC for authenticated users ONLY
CREATE OR REPLACE FUNCTION public.join_group_trip(p_token TEXT)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_inv public.group_invitations%ROWTYPE;
    v_uid UUID := auth.uid();
    v_name TEXT;
    v_existing_id UUID;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Authentication required to join a group trip';
    END IF;

    SELECT * INTO v_inv
    FROM public.group_invitations
    WHERE token = p_token
    LIMIT 1;

    IF v_inv.id IS NULL THEN
        RAISE EXCEPTION 'Invitation link not found';
    END IF;
    IF v_inv.is_revoked THEN
        RAISE EXCEPTION 'This invitation link has been revoked by the group owner';
    END IF;
    IF v_inv.expires_at < NOW() THEN
        RAISE EXCEPTION 'This invitation link has expired';
    END IF;

    SELECT id INTO v_existing_id
    FROM public.budget_members
    WHERE budget_id = v_inv.budget_id AND user_id = v_uid
    LIMIT 1;

    IF v_existing_id IS NOT NULL THEN
        UPDATE public.budget_members SET role = 'MEMBER' WHERE id = v_existing_id AND role = 'REMOVED';
        RETURN v_inv.budget_id;
    END IF;

    SELECT COALESCE(NULLIF(full_name, ''), email, 'Member') INTO v_name
    FROM public.profiles
    WHERE id = v_uid;

    INSERT INTO public.budget_members (budget_id, user_id, display_name, role, is_external)
    VALUES (v_inv.budget_id, v_uid, COALESCE(v_name, 'Member'), 'MEMBER', FALSE);

    UPDATE public.group_invitations
    SET accepted_count = accepted_count + 1
    WHERE id = v_inv.id;

    RETURN v_inv.budget_id;
END;
$$;
