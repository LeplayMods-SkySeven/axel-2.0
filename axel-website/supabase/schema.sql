-- =====================================================================
-- AXEL 2.0.0 — Supabase Backend Schema (Auth + Postgres + Storage + Realtime)
-- Run this entire file once in Supabase Dashboard -> SQL Editor -> New query
-- =====================================================================

create extension if not exists pgcrypto;

-- 1) Profiles table (linked 1:1 with auth.users)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text not null check (char_length(username) between 3 and 24),
  email text,
  role text not null default 'player' check (role in ('player', 'admin')),
  skin_url text default '',
  cape_url text default '',
  slim_skin boolean not null default false,
  created_at timestamptz not null default now()
);

create unique index if not exists profiles_username_lower_idx
  on public.profiles (lower(username));

-- 2) Applications table
create table if not exists public.applications (
  id uuid primary key default gen_random_uuid(),
  code text not null default ('APP-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 5))),
  user_id uuid not null unique references public.profiles(id) on delete cascade,
  username text not null,
  age text default 'не указан',
  contact text not null,
  plan text not null,
  about text not null,
  status text not null default 'pending' check (status in ('pending', 'approved', 'rejected')),
  reviewed_by uuid references public.profiles(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3) Live chat messages per application
create table if not exists public.application_messages (
  id uuid primary key default gen_random_uuid(),
  application_id uuid not null references public.applications(id) on delete cascade,
  sender_id uuid references public.profiles(id) on delete set null,
  sender_name text not null,
  sender_role text not null check (sender_role in ('player', 'admin', 'system', 'rejected')),
  body text not null check (char_length(body) between 1 and 1500),
  created_at timestamptz not null default now()
);

create index if not exists app_messages_app_id_idx
  on public.application_messages (application_id, created_at);

-- 4) Tech support tickets
create table if not exists public.support_tickets (
  id uuid primary key default gen_random_uuid(),
  code text not null default ('AX-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 5))),
  user_id uuid references public.profiles(id) on delete set null,
  nick text not null,
  contact text not null,
  topic text not null,
  message text not null,
  status text not null default 'open' check (status in ('open', 'done')),
  admin_reply text default '',
  replied_at timestamptz,
  created_at timestamptz not null default now()
);

-- 5) Clans showcase (bonus for future live clans page)
create table if not exists public.clans (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  tag text default '',
  leader_name text not null,
  description text default '',
  members_count int not null default 1,
  balance_coins int not null default 0,
  created_at timestamptz not null default now()
);

insert into public.clans (name, tag, leader_name, description, members_count, balance_coins)
values (
  'Хмельные вершины',
  'XMEL',
  'Leplay',
  'Горный городок в ущелье с сакурой, часовой башней и главным казино MineVegas.',
  4,
  15000
) on conflict (name) do nothing;

-- =====================================================================
-- Helper functions & triggers
-- =====================================================================

create or replace function public.is_admin()
returns boolean
language sql
security definer
stable
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'admin'
  );
$$;

-- Prevent players from self-promoting to admin
create or replace function public.protect_profile_role()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.role is distinct from old.role and not public.is_admin() then
    new.role := old.role;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_protect_profile_role on public.profiles;
create trigger trg_protect_profile_role
  before update on public.profiles
  for each row execute function public.protect_profile_role();

-- Auto-create profile row on signup
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  desired_name text;
begin
  desired_name := coalesce(
    nullif(trim(new.raw_user_meta_data->>'username'), ''),
    split_part(new.email, '@', 1)
  );
  insert into public.profiles (id, username, email, role)
  values (new.id, substr(desired_name, 1, 24), new.email, 'player')
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Keep updated_at fresh on applications
create or replace function public.touch_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_applications_touch on public.applications;
create trigger trg_applications_touch
  before update on public.applications
  for each row execute function public.touch_updated_at();

-- =====================================================================
-- Row Level Security (RLS)
-- =====================================================================

alter table public.profiles enable row level security;
alter table public.applications enable row level security;
alter table public.application_messages enable row level security;
alter table public.support_tickets enable row level security;
alter table public.clans enable row level security;

-- Profiles: own read/update, admin read all, public read basic username/skin/cape?
-- Here own + admin can read full profile (keeps email private!).
drop policy if exists "profiles_select_own_or_admin" on public.profiles;
create policy "profiles_select_own_or_admin"
  on public.profiles for select
  using (id = auth.uid() or public.is_admin());

drop policy if exists "profiles_update_own_or_admin" on public.profiles;
create policy "profiles_update_own_or_admin"
  on public.profiles for update
  using (id = auth.uid() or public.is_admin())
  with check (id = auth.uid() or public.is_admin());

-- Applications: players create/view own; admins view/update/delete all
drop policy if exists "apps_select_own_or_admin" on public.applications;
create policy "apps_select_own_or_admin"
  on public.applications for select
  using (user_id = auth.uid() or public.is_admin());

drop policy if exists "apps_insert_own" on public.applications;
create policy "apps_insert_own"
  on public.applications for insert
  with check (user_id = auth.uid() and status = 'pending');

drop policy if exists "apps_update_admin" on public.applications;
create policy "apps_update_admin"
  on public.applications for update
  using (public.is_admin())
  with check (public.is_admin());

drop policy if exists "apps_delete_admin" on public.applications;
create policy "apps_delete_admin"
  on public.applications for delete
  using (public.is_admin());

-- Application messages: visible to application owner and admins
drop policy if exists "msgs_select_owner_or_admin" on public.application_messages;
create policy "msgs_select_owner_or_admin"
  on public.application_messages for select
  using (
    public.is_admin() or exists (
      select 1 from public.applications a
      where a.id = application_id and a.user_id = auth.uid()
    )
  );

drop policy if exists "msgs_insert_player_or_admin" on public.application_messages;
create policy "msgs_insert_player_or_admin"
  on public.application_messages for insert
  with check (
    (public.is_admin() and sender_role in ('admin', 'system', 'rejected'))
    or (
      sender_role = 'player'
      and sender_id = auth.uid()
      and exists (
        select 1 from public.applications a
        where a.id = application_id and a.user_id = auth.uid()
      )
    )
  );

-- Support tickets: anyone can create, owner/admin can read, admin can update/delete
drop policy if exists "tickets_insert_any" on public.support_tickets;
create policy "tickets_insert_any"
  on public.support_tickets for insert
  with check (true);

drop policy if exists "tickets_select_own_or_admin" on public.support_tickets;
create policy "tickets_select_own_or_admin"
  on public.support_tickets for select
  using (public.is_admin() or (user_id is not null and user_id = auth.uid()));

drop policy if exists "tickets_update_admin" on public.support_tickets;
create policy "tickets_update_admin"
  on public.support_tickets for update
  using (public.is_admin());

drop policy if exists "tickets_delete_admin" on public.support_tickets;
create policy "tickets_delete_admin"
  on public.support_tickets for delete
  using (public.is_admin());

-- Clans: public read, admin write
drop policy if exists "clans_select_all" on public.clans;
create policy "clans_select_all" on public.clans for select using (true);
drop policy if exists "clans_write_admin" on public.clans;
create policy "clans_write_admin" on public.clans for all using (public.is_admin());

-- =====================================================================
-- Storage bucket for Skins & Capes
-- =====================================================================

insert into storage.buckets (id, name, public)
values ('cosmetics', 'cosmetics', true)
on conflict (id) do nothing;

drop policy if exists "cosmetics_public_read" on storage.objects;
create policy "cosmetics_public_read"
  on storage.objects for select
  using (bucket_id = 'cosmetics');

drop policy if exists "cosmetics_user_upload" on storage.objects;
create policy "cosmetics_user_upload"
  on storage.objects for insert
  with check (
    bucket_id = 'cosmetics'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "cosmetics_user_update" on storage.objects;
create policy "cosmetics_user_update"
  on storage.objects for update
  using (
    bucket_id = 'cosmetics'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "cosmetics_user_delete" on storage.objects;
create policy "cosmetics_user_delete"
  on storage.objects for delete
  using (
    bucket_id = 'cosmetics'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- =====================================================================
-- Realtime publications (live chat + live approvals across computers!)
-- =====================================================================

do $$
begin
  alter publication supabase_realtime add table public.applications;
exception when duplicate_object then null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.application_messages;
exception when duplicate_object then null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.support_tickets;
exception when duplicate_object then null;
end $$;

-- =====================================================================
-- AFTER you register your own account on the website, run this line once
-- in SQL Editor to make yourself Admin:
--
--   update public.profiles set role = 'admin' where lower(email) = 'leonelvasilev@gmail.com';
-- =====================================================================
