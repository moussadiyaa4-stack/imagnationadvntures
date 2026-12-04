-- 004_complete_backend_and_admin.sql
-- Non-destructive migration completing all tables, RLS policies, grants, settings,
-- and server-authoritative SECURITY DEFINER RPCs for mobile app + Owner Admin Dashboard.

-- 1. Extend existing tables safely without destroying existing data
alter table public.profiles
  add column if not exists is_suspended boolean not null default false,
  add column if not exists last_active_at timestamptz not null default now();

alter table public.shop_products
  add column if not exists image_url text,
  add column if not exists discount_percent integer not null default 0 check (discount_percent >= 0 and discount_percent <= 95),
  add column if not exists offer_ends_at timestamptz,
  add column if not exists sort_order integer not null default 0;

-- 2. Missing domain tables for Phase 2 & 3
create table if not exists public.diamond_packages (
  id uuid primary key default gen_random_uuid(),
  title_ar text not null,
  title_en text not null,
  title_fr text not null,
  diamonds_amount integer not null check (diamonds_amount > 0),
  bonus_diamonds integer not null default 0 check (bonus_diamonds >= 0),
  price_display text not null default '',
  store_sku text,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.achievements (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  title_ar text not null,
  title_en text not null,
  title_fr text not null,
  description_ar text not null default '',
  description_en text not null default '',
  description_fr text not null default '',
  reward_coins integer not null default 0 check (reward_coins >= 0),
  target_metric text not null default 'CHAPTERS_READ',
  target_value integer not null default 1 check (target_value > 0),
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.user_achievements (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  achievement_id uuid not null references public.achievements(id) on delete cascade,
  progress_value integer not null default 0 check (progress_value >= 0),
  unlocked_at timestamptz,
  reward_claimed_at timestamptz,
  unique (user_id, achievement_id)
);

create table if not exists public.daily_login_claims (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  claim_date date not null default current_date,
  coins_awarded integer not null check (coins_awarded >= 0),
  created_at timestamptz not null default now(),
  unique (user_id, claim_date)
);

create table if not exists public.reading_reward_claims (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  novel_id uuid not null references public.novels(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  coins_awarded integer not null check (coins_awarded >= 0),
  created_at timestamptz not null default now(),
  unique (user_id, chapter_id)
);

create table if not exists public.mini_game_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  game_key text not null,
  score integer not null default 0,
  coins_awarded integer not null default 0 check (coins_awarded >= 0),
  played_date date not null default current_date,
  created_at timestamptz not null default now()
);

-- 3. Helpful Indexes
create index if not exists idx_profiles_role_suspended on public.profiles(role, is_suspended);
create index if not exists idx_audit_logs_created on public.admin_audit_logs(created_at desc);
create index if not exists idx_invitations_inviter on public.friend_invitations(inviter_user_id, created_at desc);
create index if not exists idx_friendships_pair on public.friendships(user_a, user_b);
create index if not exists idx_shop_active_order on public.shop_products(is_active, sort_order, created_at desc);
create index if not exists idx_user_achievements_user on public.user_achievements(user_id);

-- 4. Enable RLS on new tables
alter table public.diamond_packages enable row level security;
alter table public.achievements enable row level security;
alter table public.user_achievements enable row level security;
alter table public.daily_login_claims enable row level security;
alter table public.reading_reward_claims enable row level security;
alter table public.mini_game_sessions enable row level security;

-- 5. Policies (drop if exists then recreate idempotently)
drop policy if exists "diamond_packages_select_active_or_admin" on public.diamond_packages;
create policy "diamond_packages_select_active_or_admin"
  on public.diamond_packages for select
  using (is_active = true or public.is_owner_admin());

drop policy if exists "diamond_packages_admin_all" on public.diamond_packages;
create policy "diamond_packages_admin_all"
  on public.diamond_packages for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

drop policy if exists "achievements_select_active_or_admin" on public.achievements;
create policy "achievements_select_active_or_admin"
  on public.achievements for select
  using (is_active = true or public.is_owner_admin());

drop policy if exists "achievements_admin_all" on public.achievements;
create policy "achievements_admin_all"
  on public.achievements for all
  using (public.is_owner_admin())
  with check (public.is_owner_admin());

drop policy if exists "user_achievements_select_own_or_admin" on public.user_achievements;
create policy "user_achievements_select_own_or_admin"
  on public.user_achievements for select
  using (auth.uid() = user_id or public.is_owner_admin());

drop policy if exists "daily_login_claims_select_own_or_admin" on public.daily_login_claims;
create policy "daily_login_claims_select_own_or_admin"
  on public.daily_login_claims for select
  using (auth.uid() = user_id or public.is_owner_admin());

drop policy if exists "reading_reward_claims_select_own_or_admin" on public.reading_reward_claims;
create policy "reading_reward_claims_select_own_or_admin"
  on public.reading_reward_claims for select
  using (auth.uid() = user_id or public.is_owner_admin());

drop policy if exists "mini_game_sessions_select_own_or_admin" on public.mini_game_sessions;
create policy "mini_game_sessions_select_own_or_admin"
  on public.mini_game_sessions for select
  using (auth.uid() = user_id or public.is_owner_admin());

drop policy if exists "invitations_select_own_or_admin" on public.friend_invitations;
create policy "invitations_select_own_or_admin"
  on public.friend_invitations for select
  using (auth.uid() = inviter_user_id or auth.uid() = accepted_by_user_id or public.is_owner_admin());

drop policy if exists "friendships_select_own_or_admin" on public.friendships;
create policy "friendships_select_own_or_admin"
  on public.friendships for select
  using (auth.uid() = user_a or auth.uid() = user_b or public.is_owner_admin());

drop policy if exists "inventory_select_own_or_admin" on public.user_inventory;
create policy "inventory_select_own_or_admin"
  on public.user_inventory for select
  using (auth.uid() = user_id or public.is_owner_admin());

-- 6. Explicit Schema & Table Grants (Fixes 401/42501 PostgREST permission errors)
grant usage on schema public to anon, authenticated;

grant select on public.novels to anon, authenticated;
grant select on public.chapters to anon, authenticated;
grant select on public.shop_products to anon, authenticated;
grant select on public.diamond_packages to anon, authenticated;
grant select on public.achievements to anon, authenticated;
grant select on public.app_settings to anon, authenticated;

grant insert, update, delete on public.novels to authenticated;
grant insert, update, delete on public.chapters to authenticated;
grant insert, update, delete on public.shop_products to authenticated;
grant insert, update, delete on public.diamond_packages to authenticated;
grant insert, update, delete on public.achievements to authenticated;
grant insert, update, delete on public.app_settings to authenticated;
grant select, insert on public.admin_audit_logs to authenticated;

grant select, update on public.profiles to authenticated;
grant select, insert, update, delete on public.user_reading_progress to authenticated;
grant select, insert, update, delete on public.user_bookmarks to authenticated;
grant select on public.user_wallets to authenticated;
grant select on public.currency_transactions to authenticated;
grant select on public.user_chapter_unlocks to authenticated;
grant select on public.user_inventory to authenticated;
grant select on public.friend_invitations to authenticated;
grant select on public.friendships to authenticated;
grant select on public.user_achievements to authenticated;
grant select on public.daily_login_claims to authenticated;
grant select on public.reading_reward_claims to authenticated;
grant select on public.mini_game_sessions to authenticated;

-- 7. Seed default app_settings safely (without touching existing settings)
insert into public.app_settings (key, value) values
  ('shop_enabled', '{"enabled": true}'::jsonb),
  ('whatsapp_invites_enabled', '{"enabled": true}'::jsonb),
  ('daily_login_rewards_enabled', '{"enabled": true}'::jsonb),
  ('reading_rewards_enabled', '{"enabled": true}'::jsonb),
  ('achievements_enabled', '{"enabled": true}'::jsonb),
  ('mini_games_enabled', '{"enabled": true}'::jsonb),
  ('daily_login_reward_coins', '{"amount": 40}'::jsonb),
  ('reading_reward_coins', '{"amount": 15}'::jsonb),
  ('invite_reward_coins', '{"amount": 50}'::jsonb),
  ('mini_game_daily_cap_coins', '{"amount": 100}'::jsonb)
on conflict (key) do nothing;

-- 8. Helper: Check active user is not suspended
create or replace function public.assert_active_user()
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_suspended boolean;
begin
  if v_uid is null then
    raise exception 'Authentication required';
  end if;

  select is_suspended into v_suspended from public.profiles where id = v_uid;
  if coalesce(v_suspended, false) then
    raise exception 'Account is suspended by administrator';
  end if;

  update public.profiles set last_active_at = now() where id = v_uid;
  return v_uid;
end;
$$;

-- Helper: read boolean/integer setting safely
create or replace function public.get_setting_bool(p_key text, p_default boolean)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select coalesce(
    (select (value->>'enabled')::boolean from public.app_settings where key = p_key),
    p_default
  );
$$;

create or replace function public.get_setting_int(p_key text, p_default integer)
returns integer
language sql
stable
security definer
set search_path = public
as $$
  select coalesce(
    (select (value->>'amount')::integer from public.app_settings where key = p_key),
    p_default
  );
$$;

-- Update unlock_paid_chapter to also verify account is not suspended
create or replace function public.unlock_paid_chapter(p_chapter_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_chapter public.chapters%rowtype;
  v_wallet public.user_wallets%rowtype;
begin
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

  if coalesce(v_wallet.diamonds_balance, 0) < v_chapter.diamond_price then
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

-- 9. Shop & Inventory Server-Authoritative RPCs
create or replace function public.purchase_shop_product(p_product_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_product public.shop_products%rowtype;
  v_wallet public.user_wallets%rowtype;
  v_price integer;
begin
  if not public.get_setting_bool('shop_enabled', true) then
    raise exception 'Shop is currently disabled by administrator';
  end if;

  select * into v_product from public.shop_products
  where id = p_product_id and is_active = true for update;

  if not found then
    raise exception 'Shop product not found or inactive';
  end if;

  if v_product.offer_ends_at is not null and v_product.offer_ends_at < now() then
    raise exception 'Limited offer has expired';
  end if;

  if v_product.limited_quantity_remaining is not null and v_product.limited_quantity_remaining <= 0 then
    raise exception 'Product is sold out';
  end if;

  if v_product.product_type = 'PERMANENT' and exists (
    select 1 from public.user_inventory where user_id = v_uid and product_id = p_product_id
  ) then
    raise exception 'Permanent item already owned';
  end if;

  v_price := case when v_product.is_free then 0 else greatest(0, v_product.coin_price) end;

  select * into v_wallet from public.user_wallets where user_id = v_uid for update;
  if coalesce(v_wallet.coins_balance, 0) < v_price then
    raise exception 'Insufficient Coins balance';
  end if;

  if v_price > 0 then
    update public.user_wallets
    set coins_balance = coins_balance - v_price,
        updated_at = now()
    where user_id = v_uid;

    insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
    values (v_uid, 'COINS', 'SHOP_PURCHASE', -v_price, 'Purchased ' || v_product.name_en, v_product.id::text);
  end if;

  if v_product.limited_quantity_remaining is not null then
    update public.shop_products
    set limited_quantity_remaining = limited_quantity_remaining - 1
    where id = v_product.id;
  end if;

  insert into public.user_inventory (user_id, product_id, quantity)
  values (v_uid, v_product.id, 1)
  on conflict (user_id, product_id) do update
    set quantity = public.user_inventory.quantity + 1;

  return jsonb_build_object('status', 'purchased', 'coins_spent', v_price);
end;
$$;

create or replace function public.activate_inventory_item(p_inventory_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_inv public.user_inventory%rowtype;
  v_prod public.shop_products%rowtype;
  v_exp timestamptz;
begin
  select * into v_inv from public.user_inventory
  where id = p_inventory_id and user_id = v_uid for update;
  if not found then
    raise exception 'Inventory item not found';
  end if;

  select * into v_prod from public.shop_products where id = v_inv.product_id;
  if v_prod.product_type <> 'TIME_LIMITED' then
    raise exception 'Only time-limited items can be activated';
  end if;

  if v_inv.is_activated then
    return jsonb_build_object('status', 'already_activated', 'expires_at', v_inv.expires_at);
  end if;

  v_exp := now() + make_interval(mins => greatest(1, coalesce(v_prod.duration_minutes_on_activate, 60)));

  update public.user_inventory
  set is_activated = true,
      activated_at = now(),
      expires_at = v_exp
  where id = v_inv.id;

  return jsonb_build_object('status', 'activated', 'expires_at', v_exp);
end;
$$;

create or replace function public.consume_inventory_item(p_inventory_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_inv public.user_inventory%rowtype;
begin
  select * into v_inv from public.user_inventory
  where id = p_inventory_id and user_id = v_uid for update;
  if not found or v_inv.quantity <= 0 then
    raise exception 'Inventory item unavailable';
  end if;

  if v_inv.quantity = 1 then
    delete from public.user_inventory where id = v_inv.id;
  else
    update public.user_inventory set quantity = quantity - 1 where id = v_inv.id;
  end if;

  return jsonb_build_object('status', 'consumed');
end;
$$;

create or replace function public.toggle_equip_inventory_item(p_inventory_id uuid, p_equip boolean)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
begin
  update public.user_inventory
  set is_equipped = p_equip
  where id = p_inventory_id and user_id = v_uid;

  if not found then
    raise exception 'Inventory item not found';
  end if;
  return jsonb_build_object('status', 'updated', 'is_equipped', p_equip);
end;
$$;

-- 10. Rewards, Invitations, and Coins-Only Friend Gifting RPCs
create or replace function public.claim_daily_login_reward()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_coins integer;
begin
  if not public.get_setting_bool('daily_login_rewards_enabled', true) then
    raise exception 'Daily login rewards are disabled';
  end if;

  if exists (
    select 1 from public.daily_login_claims where user_id = v_uid and claim_date = current_date
  ) then
    raise exception 'Daily login reward already claimed today';
  end if;

  v_coins := greatest(0, public.get_setting_int('daily_login_reward_coins', 40));

  insert into public.daily_login_claims (user_id, claim_date, coins_awarded)
  values (v_uid, current_date, v_coins);

  update public.user_wallets
  set coins_balance = coins_balance + v_coins, updated_at = now()
  where user_id = v_uid;

  insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description)
  values (v_uid, 'COINS', 'DAILY_LOGIN', v_coins, 'Daily login reward');

  return jsonb_build_object('status', 'claimed', 'coins_awarded', v_coins);
end;
$$;

create or replace function public.claim_reading_reward(p_novel_id uuid, p_chapter_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_coins integer;
begin
  if not public.get_setting_bool('reading_rewards_enabled', true) then
    raise exception 'Reading rewards are disabled';
  end if;

  if exists (
    select 1 from public.reading_reward_claims where user_id = v_uid and chapter_id = p_chapter_id
  ) then
    return jsonb_build_object('status', 'already_claimed', 'coins_awarded', 0);
  end if;

  v_coins := greatest(0, public.get_setting_int('reading_reward_coins', 15));

  insert into public.reading_reward_claims (user_id, novel_id, chapter_id, coins_awarded)
  values (v_uid, p_novel_id, p_chapter_id, v_coins);

  update public.user_wallets
  set coins_balance = coins_balance + v_coins, updated_at = now()
  where user_id = v_uid;

  insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
  values (v_uid, 'COINS', 'READING_REWARD', v_coins, 'Chapter reading reward', p_chapter_id::text);

  return jsonb_build_object('status', 'claimed', 'coins_awarded', v_coins);
end;
$$;

create or replace function public.create_whatsapp_invite()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_code text;
begin
  if not public.get_setting_bool('whatsapp_invites_enabled', true) then
    raise exception 'Friend invitations are disabled';
  end if;

  v_code := 'QLM-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 10));
  insert into public.friend_invitations (inviter_user_id, invite_code)
  values (v_uid, v_code);

  return jsonb_build_object('invite_code', v_code);
end;
$$;

create or replace function public.accept_whatsapp_invite(p_invite_code text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_inv public.friend_invitations%rowtype;
  v_a uuid;
  v_b uuid;
  v_reward integer;
begin
  if not public.get_setting_bool('whatsapp_invites_enabled', true) then
    raise exception 'Friend invitations are disabled';
  end if;

  select * into v_inv from public.friend_invitations
  where invite_code = trim(p_invite_code) for update;

  if not found then
    raise exception 'Invitation code not found';
  end if;
  if v_inv.inviter_user_id = v_uid then
    raise exception 'Cannot accept your own invitation';
  end if;
  if v_inv.accepted_by_user_id is not null then
    raise exception 'Invitation already used';
  end if;

  v_a := least(v_uid, v_inv.inviter_user_id);
  v_b := greatest(v_uid, v_inv.inviter_user_id);

  if exists (select 1 from public.friendships where user_a = v_a and user_b = v_b) then
    raise exception 'Already friends with this user';
  end if;

  v_reward := greatest(0, public.get_setting_int('invite_reward_coins', 50));

  update public.friend_invitations
  set accepted_by_user_id = v_uid,
      accepted_at = now(),
      reward_granted = true
  where id = v_inv.id;

  insert into public.friendships (user_a, user_b, source_invitation_id)
  values (v_a, v_b, v_inv.id);

  if v_reward > 0 then
    update public.user_wallets
    set coins_balance = coins_balance + v_reward, updated_at = now()
    where user_id = v_inv.inviter_user_id;

    insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
    values (v_inv.inviter_user_id, 'COINS', 'INVITE_REWARD', v_reward, 'WhatsApp friend invite accepted', v_inv.id::text);
  end if;

  return jsonb_build_object('status', 'accepted', 'inviter_reward_coins', v_reward);
end;
$$;

-- Strictly COINS ONLY! Diamonds cannot be transferred between users.
create or replace function public.transfer_coins_to_friend(p_friend_user_id uuid, p_amount bigint)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := public.assert_active_user();
  v_a uuid;
  v_b uuid;
  v_wallet public.user_wallets%rowtype;
begin
  if p_amount <= 0 then
    raise exception 'Gift amount must be positive';
  end if;
  if p_friend_user_id = v_uid then
    raise exception 'Cannot gift coins to yourself';
  end if;

  v_a := least(v_uid, p_friend_user_id);
  v_b := greatest(v_uid, p_friend_user_id);

  if not exists (select 1 from public.friendships where user_a = v_a and user_b = v_b) then
    raise exception 'Coins can only be gifted to verified invited friends';
  end if;

  select * into v_wallet from public.user_wallets where user_id = v_uid for update;
  if coalesce(v_wallet.coins_balance, 0) < p_amount then
    raise exception 'Insufficient Coins balance';
  end if;

  update public.user_wallets set coins_balance = coins_balance - p_amount, updated_at = now() where user_id = v_uid;
  update public.user_wallets set coins_balance = coins_balance + p_amount, updated_at = now() where user_id = p_friend_user_id;

  insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
  values
    (v_uid, 'COINS', 'FRIEND_GIFT_SENT', -p_amount, 'Coins gifted to friend', p_friend_user_id::text),
    (p_friend_user_id, 'COINS', 'FRIEND_GIFT_RECEIVED', p_amount, 'Coins gift received from friend', v_uid::text);

  return jsonb_build_object('status', 'gifted', 'amount', p_amount);
end;
$$;

-- 11. Owner Admin Dashboard RPCs (Strict OWNER_ADMIN RBAC + Mandatory Audit Logging)
create or replace function public.admin_get_dashboard_stats()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
begin
  if not public.is_owner_admin() then
    raise exception 'OWNER_ADMIN access required';
  end if;

  return jsonb_build_object(
    'total_users', (select count(*) from public.profiles),
    'active_users_7d', (select count(*) from public.profiles where last_active_at >= now() - interval '7 days' and not is_suspended),
    'suspended_users', (select count(*) from public.profiles where is_suspended),
    'total_novels', (select count(*) from public.novels),
    'published_novels', (select count(*) from public.novels where publication_status = 'PUBLISHED'),
    'total_chapters', (select count(*) from public.chapters),
    'paid_chapters', (select count(*) from public.chapters where access_type = 'PAID'),
    'total_coins_circulation', coalesce((select sum(coins_balance) from public.user_wallets), 0),
    'total_diamonds_circulation', coalesce((select sum(diamonds_balance) from public.user_wallets), 0),
    'active_shop_products', (select count(*) from public.shop_products where is_active),
    'total_friendships', (select count(*) from public.friendships)
  );
end;
$$;

create or replace function public.admin_adjust_wallet(
  p_target_user_id uuid,
  p_currency public.currency_type,
  p_amount bigint,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_actor uuid := auth.uid();
  v_wallet public.user_wallets%rowtype;
  v_new_balance bigint;
begin
  if not public.is_owner_admin() then
    raise exception 'OWNER_ADMIN access required';
  end if;
  if p_amount = 0 then
    raise exception 'Adjustment amount cannot be zero';
  end if;

  insert into public.user_wallets (user_id, coins_balance, diamonds_balance)
  values (p_target_user_id, 0, 0)
  on conflict (user_id) do nothing;

  select * into v_wallet from public.user_wallets where user_id = p_target_user_id for update;

  if p_currency = 'COINS' then
    v_new_balance := v_wallet.coins_balance + p_amount;
    if v_new_balance < 0 then
      raise exception 'Coins balance cannot go below zero';
    end if;
    update public.user_wallets set coins_balance = v_new_balance, updated_at = now() where user_id = p_target_user_id;
  else
    v_new_balance := v_wallet.diamonds_balance + p_amount;
    if v_new_balance < 0 then
      raise exception 'Diamonds balance cannot go below zero';
    end if;
    update public.user_wallets set diamonds_balance = v_new_balance, updated_at = now() where user_id = p_target_user_id;
  end if;

  insert into public.currency_transactions (user_id, currency_type, transaction_type, amount, description, reference_id)
  values (
    p_target_user_id,
    p_currency,
    case when p_amount > 0 then 'ADMIN_GRANT' else 'ADMIN_DEDUCT' end,
    p_amount,
    coalesce(nullif(trim(p_reason), ''), 'Manual adjustment by Owner Admin'),
    v_actor::text
  );

  insert into public.admin_audit_logs (actor_user_id, action, target_table, target_id, metadata)
  values (
    v_actor,
    case when p_amount > 0 then 'WALLET_GRANT' else 'WALLET_DEDUCT' end,
    'user_wallets',
    p_target_user_id::text,
    jsonb_build_object('currency', p_currency, 'amount', p_amount, 'new_balance', v_new_balance, 'reason', p_reason)
  );

  return jsonb_build_object('status', 'updated', 'currency', p_currency, 'new_balance', v_new_balance);
end;
$$;

create or replace function public.admin_set_user_suspension(
  p_target_user_id uuid,
  p_suspended boolean,
  p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_actor uuid := auth.uid();
begin
  if not public.is_owner_admin() then
    raise exception 'OWNER_ADMIN access required';
  end if;
  if p_target_user_id = v_actor then
    raise exception 'Admin cannot suspend their own account';
  end if;

  update public.profiles
  set is_suspended = p_suspended, updated_at = now()
  where id = p_target_user_id;

  if not found then
    raise exception 'Target user profile not found';
  end if;

  insert into public.admin_audit_logs (actor_user_id, action, target_table, target_id, metadata)
  values (
    v_actor,
    case when p_suspended then 'USER_SUSPENDED' else 'USER_REACTIVATED' end,
    'profiles',
    p_target_user_id::text,
    jsonb_build_object('is_suspended', p_suspended, 'reason', coalesce(p_reason, ''))
  );

  return jsonb_build_object('status', 'ok', 'is_suspended', p_suspended);
end;
$$;

create or replace function public.admin_log_action(
  p_action text,
  p_target_table text,
  p_target_id text default null,
  p_metadata jsonb default '{}'::jsonb
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  v_actor uuid := auth.uid();
  v_log_id uuid;
begin
  if not public.is_owner_admin() then
    raise exception 'OWNER_ADMIN access required';
  end if;

  insert into public.admin_audit_logs (actor_user_id, action, target_table, target_id, metadata)
  values (v_actor, p_action, p_target_table, p_target_id, coalesce(p_metadata, '{}'::jsonb))
  returning id into v_log_id;

  return v_log_id;
end;
$$;

grant execute on function public.unlock_paid_chapter(uuid) to authenticated;
grant execute on function public.purchase_shop_product(uuid) to authenticated;
grant execute on function public.activate_inventory_item(uuid) to authenticated;
grant execute on function public.consume_inventory_item(uuid) to authenticated;
grant execute on function public.toggle_equip_inventory_item(uuid, boolean) to authenticated;
grant execute on function public.claim_daily_login_reward() to authenticated;
grant execute on function public.claim_reading_reward(uuid, uuid) to authenticated;
grant execute on function public.create_whatsapp_invite() to authenticated;
grant execute on function public.accept_whatsapp_invite(text) to authenticated;
grant execute on function public.transfer_coins_to_friend(uuid, bigint) to authenticated;
grant execute on function public.admin_get_dashboard_stats() to authenticated;
grant execute on function public.admin_adjust_wallet(uuid, public.currency_type, bigint, text) to authenticated;
grant execute on function public.admin_set_user_suspension(uuid, boolean, text) to authenticated;
grant execute on function public.admin_log_action(text, text, text, jsonb) to authenticated;
