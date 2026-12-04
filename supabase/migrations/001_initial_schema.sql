-- 001_initial_schema.sql
-- Initial PostgreSQL schema for imgntionadvnturs (Supabase)
-- Separates Coins & Diamonds, protects trusted wallet balances, and prepares Admin Dashboard tables.

create extension if not exists "pgcrypto";

-- Enumerations
do $$ begin
  create type public.app_role as enum ('USER', 'OWNER_ADMIN');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.publication_status as enum ('DRAFT', 'PUBLISHED', 'ARCHIVED');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.novel_status as enum ('ONGOING', 'COMPLETED');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.chapter_access_type as enum ('FREE', 'PAID', 'LOCKED');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.currency_type as enum ('COINS', 'DIAMONDS');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.product_type as enum ('PERMANENT', 'CONSUMABLE', 'TIME_LIMITED');
exception when duplicate_object then null; end $$;

-- 1. Profiles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  avatar_url text,
  public_user_id text not null unique default ('USR-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 8))),
  role public.app_role not null default 'USER',
  account_settings jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Novels
create table if not exists public.novels (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  title_ar text,
  title_en text,
  title_fr text,
  description text not null default '',
  description_ar text,
  description_en text,
  description_fr text,
  cover_image_path text,
  author text not null,
  genre text not null default 'General',
  novel_status public.novel_status not null default 'ONGOING',
  publication_status public.publication_status not null default 'DRAFT',
  is_featured boolean not null default false,
  is_recommended boolean not null default false,
  rating numeric(3,2) not null default 0.00,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3. Chapters
create table if not exists public.chapters (
  id uuid primary key default gen_random_uuid(),
  novel_id uuid not null references public.novels(id) on delete cascade,
  chapter_title text not null,
  chapter_title_ar text,
  chapter_title_en text,
  chapter_title_fr text,
  chapter_number integer not null check (chapter_number > 0),
  pdf_storage_path text,
  access_type public.chapter_access_type not null default 'FREE',
  diamond_price integer not null default 0 check (diamond_price >= 0),
  page_count integer not null default 1 check (page_count > 0),
  publication_status public.publication_status not null default 'DRAFT',
  created_at timestamptz not null default now(),
  unique (novel_id, chapter_number)
);

-- 4. User Reading Progress
create table if not exists public.user_reading_progress (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  novel_id uuid not null references public.novels(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  last_read_page integer not null default 1 check (last_read_page >= 1),
  reading_progress numeric(5,4) not null default 0.0000 check (reading_progress >= 0 and reading_progress <= 1),
  last_updated timestamptz not null default now(),
  unique (user_id, novel_id, chapter_id)
);

-- 5. User Bookmarks
create table if not exists public.user_bookmarks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  novel_id uuid not null references public.novels(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  page_number integer not null default 1 check (page_number >= 1),
  created_at timestamptz not null default now(),
  unique (user_id, novel_id, chapter_id)
);

-- 6. User Wallets (Server-authoritative: Coins & Diamonds strictly separated)
create table if not exists public.user_wallets (
  user_id uuid primary key references auth.users(id) on delete cascade,
  coins_balance bigint not null default 0 check (coins_balance >= 0),
  diamonds_balance bigint not null default 0 check (diamonds_balance >= 0),
  updated_at timestamptz not null default now()
);

-- 7. Currency Transactions Ledger
create table if not exists public.currency_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  currency_type public.currency_type not null,
  transaction_type text not null,
  amount bigint not null,
  description text not null default '',
  reference_id text,
  created_at timestamptz not null default now()
);

-- 8. Paid Chapter Unlocks (Server-verified entitlement table)
create table if not exists public.user_chapter_unlocks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  novel_id uuid not null references public.novels(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  diamonds_spent integer not null check (diamonds_spent >= 0),
  unlocked_at timestamptz not null default now(),
  unique (user_id, chapter_id)
);

-- 9. Admin Dashboard Foundation Tables (Shop, Inventory, Invitations, Settings, Audit Logs)
create table if not exists public.shop_products (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique,
  name_ar text not null,
  name_en text not null,
  name_fr text not null,
  description_ar text not null default '',
  description_en text not null default '',
  description_fr text not null default '',
  category_name text not null,
  product_type public.product_type not null,
  coin_price integer not null default 0 check (coin_price >= 0),
  original_coin_price integer,
  is_bundle boolean not null default false,
  is_free boolean not null default false,
  limited_quantity_remaining integer,
  duration_minutes_on_activate integer,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.user_inventory (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  product_id uuid not null references public.shop_products(id) on delete cascade,
  quantity integer not null default 1 check (quantity >= 0),
  is_equipped boolean not null default false,
  is_activated boolean not null default false,
  activated_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz not null default now(),
  unique (user_id, product_id)
);

create table if not exists public.friend_invitations (
  id uuid primary key default gen_random_uuid(),
  inviter_user_id uuid not null references auth.users(id) on delete cascade,
  invite_code text not null unique,
  accepted_by_user_id uuid references auth.users(id) on delete set null,
  reward_granted boolean not null default false,
  created_at timestamptz not null default now(),
  accepted_at timestamptz
);

create table if not exists public.friendships (
  id uuid primary key default gen_random_uuid(),
  user_a uuid not null references auth.users(id) on delete cascade,
  user_b uuid not null references auth.users(id) on delete cascade,
  source_invitation_id uuid references public.friend_invitations(id) on delete set null,
  created_at timestamptz not null default now(),
  unique (user_a, user_b),
  check (user_a <> user_b)
);

create table if not exists public.app_settings (
  key text primary key,
  value jsonb not null,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create table if not exists public.admin_audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_user_id uuid not null references auth.users(id) on delete restrict,
  action text not null,
  target_table text not null,
  target_id text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

-- Indexes
create index if not exists idx_novels_pub_status on public.novels(publication_status, updated_at desc);
create index if not exists idx_chapters_novel_num on public.chapters(novel_id, chapter_number);
create index if not exists idx_progress_user on public.user_reading_progress(user_id, last_updated desc);
create index if not exists idx_bookmarks_user on public.user_bookmarks(user_id, created_at desc);
create index if not exists idx_tx_user_date on public.currency_transactions(user_id, created_at desc);

-- Triggers for updated_at & automatic user provisioning
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

drop trigger if exists trg_novels_updated_at on public.novels;
create trigger trg_novels_updated_at
  before update on public.novels
  for each row execute function public.set_updated_at();

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, display_name)
  values (new.id, coalesce(new.raw_user_meta_data->>'display_name', 'Reader'))
  on conflict (id) do nothing;

  insert into public.user_wallets (user_id, coins_balance, diamonds_balance)
  values (new.id, 0, 0)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

create or replace function public.prevent_self_role_escalation()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.role is distinct from old.role then
    if current_setting('role', true) <> 'service_role' then
      raise exception 'Role changes require server-side administrative privileges.';
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_prevent_role_escalation on public.profiles;
create trigger trg_prevent_role_escalation
  before update on public.profiles
  for each row execute function public.prevent_self_role_escalation();
