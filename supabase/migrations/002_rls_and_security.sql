-- 002_rls_and_security.sql
-- Zero-trust Row Level Security policies and server-authoritative currency RPCs.

create or replace function public.is_owner_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid()
      and role = 'OWNER_ADMIN'
  );
$$;

-- Enable RLS across all tables
alter table public.profiles enable row level security;
alter table public.novels enable row level security;
alter table public.chapters enable row level security;
alter table public.user_reading_progress enable row level security;
alter table public.user_bookmarks enable row level security;
alter table public.user_wallets enable row level security;
alter table public.currency_transactions enable row level security;
alter table public.user_chapter_unlocks enable row level security;
alter table public.shop_products enable row level security;
alter table public.user_inventory enable row level security;
alter table public.friend_invitations enable row level security;
alter table public.friendships enable row level security;
alter table public.app_settings enable row level security;
alter table public.admin_audit_logs enable row level security;

-- PROFILES
create policy "profiles_select_own_or_admin"
  on public.profiles for select
  using (auth.uid() = id or public.is_owner_admin());

create policy "profiles_update_own"
  on public.profiles for update
  using (auth.uid() = id)
  with check (auth.uid() = id);

-- NOVELS (Public guest + authenticated browse of PUBLISHED novels; admin write)
create policy "novels_select_published_or_admin"
  on public.novels for select
  using (publication_status = 'PUBLISHED' or public.is_owner_admin());

create policy "novels_admin_all"
  on public.novels for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

-- CHAPTERS (Public guest + authenticated browse of PUBLISHED chapters; admin write)
-- NOTE: Paid chapters use private bucket 'chapter-pdfs-paid' and short-lived server signed URLs,
-- so knowing a chapter row does not allow downloading paid PDF files.
create policy "chapters_select_published_or_admin"
  on public.chapters for select
  using (
    (publication_status = 'PUBLISHED' and exists (
      select 1 from public.novels n
      where n.id = chapters.novel_id and n.publication_status = 'PUBLISHED'
    ))
    or public.is_owner_admin()
  );

create policy "chapters_admin_all"
  on public.chapters for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

-- USER READING PROGRESS (Strictly owner)
create policy "reading_progress_owner_all"
  on public.user_reading_progress for all
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

-- USER BOOKMARKS (Strictly owner)
create policy "bookmarks_owner_all"
  on public.user_bookmarks for all
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

-- USER WALLETS (Read-only for owner; mutations ONLY via server/SECURITY DEFINER RPCs)
create policy "wallets_select_own_or_admin"
  on public.user_wallets for select
  using (auth.uid() = user_id or public.is_owner_admin());

-- CURRENCY TRANSACTIONS (Read-only for owner; mutations ONLY via server/SECURITY DEFINER RPCs)
create policy "transactions_select_own_or_admin"
  on public.currency_transactions for select
  using (auth.uid() = user_id or public.is_owner_admin());

-- USER CHAPTER UNLOCKS (Read-only for owner)
create policy "unlocks_select_own_or_admin"
  on public.user_chapter_unlocks for select
  using (auth.uid() = user_id or public.is_owner_admin());

-- SHOP PRODUCTS
create policy "shop_select_active_or_admin"
  on public.shop_products for select
  using (is_active = true or public.is_owner_admin());

create policy "shop_admin_all"
  on public.shop_products for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

-- USER INVENTORY
create policy "inventory_select_own"
  on public.user_inventory for select
  using (auth.uid() = user_id);

-- FRIEND INVITATIONS & FRIENDSHIPS (No public user discovery)
create policy "invitations_select_own"
  on public.friend_invitations for select
  using (auth.uid() = inviter_user_id or auth.uid() = accepted_by_user_id);

create policy "friendships_select_own"
  on public.friendships for select
  using (auth.uid() = user_a or auth.uid() = user_b);

-- APP SETTINGS & AUDIT LOGS
create policy "app_settings_public_read"
  on public.app_settings for select
  using (true);

create policy "app_settings_admin_write"
  on public.app_settings for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

create policy "audit_logs_admin_only"
  on public.admin_audit_logs for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

-- Server-authoritative RPC: Unlock Paid Chapter with Diamonds
create or replace function public.unlock_paid_chapter(p_chapter_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_chapter public.chapters%rowtype;
  v_wallet public.user_wallets%rowtype;
begin
  if v_uid is null then
    raise exception 'Authentication required';
  end if;

  select * into v_chapter from public.chapters
  where id = p_chapter_id and publication_status = 'PUBLISHED';

  if not found then
    raise exception 'Chapter not found';
  end if;

  if v_chapter.access_type = 'FREE' then
    return jsonb_build_object('status', 'already_free');
  elsif v_chapter.access_type = 'LOCKED' then
    raise exception 'Chapter is locked by administrator';
  end if;

  if exists (
    select 1 from public.user_chapter_unlocks
    where user_id = v_uid and chapter_id = p_chapter_id
  ) then
    return jsonb_build_object('status', 'already_unlocked');
  end if;

  select * into v_wallet from public.user_wallets
  where user_id = v_uid for update;

  if v_wallet.diamonds_balance < v_chapter.diamond_price then
    raise exception 'Insufficient Diamonds balance';
  end if;

  update public.user_wallets
  set diamonds_balance = diamonds_balance - v_chapter.diamond_price,
      updated_at = now()
  where user_id = v_uid;

  insert into public.user_chapter_unlocks (user_id, novel_id, chapter_id, diamonds_spent)
  values (v_uid, v_chapter.novel_id, v_chapter.id, v_chapter.diamond_price);

  insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
  values (v_uid, 'DIAMONDS', 'CHAPTER_UNLOCK', -v_chapter.diamond_price, 'Unlocked chapter ' || v_chapter.chapter_number, v_chapter.id::text);

  return jsonb_build_object('status', 'unlocked', 'diamonds_spent', v_chapter.diamond_price);
end;
$$;
