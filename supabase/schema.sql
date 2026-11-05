-- Mandi Online database (v1.001)
-- Paste this whole file into Supabase → SQL Editor → New query → Run. Safe to run again.

-- ---------------------------------------------------------------------------------------
-- Profiles: one row per signed-in user. Phone number is readable only by its owner for now
-- (contact rules for buyers arrive in v1.002).
-- ---------------------------------------------------------------------------------------
create table if not exists public.profiles (
  id            uuid primary key references auth.users(id) on delete cascade,
  name          text not null check (char_length(trim(name)) between 2 and 60),
  phone         text not null check (phone ~ '^[6-9][0-9]{9}$'),
  home_district text,
  created_at    timestamptz not null default now()
);

alter table public.profiles enable row level security;

drop policy if exists "profile: owner reads"   on public.profiles;
drop policy if exists "profile: owner inserts" on public.profiles;
drop policy if exists "profile: owner updates" on public.profiles;
create policy "profile: owner reads"   on public.profiles for select to authenticated using (id = auth.uid());
create policy "profile: owner inserts" on public.profiles for insert to authenticated with check (id = auth.uid());
create policy "profile: owner updates" on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());

revoke all on public.profiles from anon, authenticated;
grant select, insert, update on public.profiles to authenticated;

-- ---------------------------------------------------------------------------------------
-- Listings
-- ---------------------------------------------------------------------------------------
create table if not exists public.listings (
  id            uuid primary key default gen_random_uuid(),
  seller_id     uuid not null default auth.uid() references public.profiles(id) on delete cascade,
  seller_name   text not null default '',
  category_id   text not null,
  crop_id       text not null,
  variety       text not null default '' check (char_length(variety) <= 60),
  quantity      numeric not null check (quantity > 0 and quantity <= 1000000),
  unit          text not null check (unit in ('kg', 'quintal', 'tonne', 'crate', 'piece')),
  price         bigint not null check (price > 0 and price <= 10000000),
  negotiable    boolean not null default true,
  state_code    text not null,
  district_code text not null,
  tehsil_code   text not null,
  lat           double precision not null check (lat between 6 and 38),
  lng           double precision not null check (lng between 68 and 98),
  photos        text[] not null default '{}' check (cardinality(photos) <= 3),
  status        text not null default 'active' check (status in ('active', 'sold', 'removed')),
  created_at    timestamptz not null default now(),
  expires_at    timestamptz not null default now() + interval '30 days'
);

create index if not exists listings_district_idx on public.listings (district_code, status, expires_at);
create index if not exists listings_seller_idx   on public.listings (seller_id);

-- How long a listing stays visible: perishables 5 days, everything else 30 days.
create or replace function public.listing_life(category text) returns interval
language sql immutable as $$
  select case when category in ('vegetables', 'fruits', 'flowers')
              then interval '5 days' else interval '30 days' end
$$;

-- Server fills the trusted fields and applies the spam guard on every new listing.
create or replace function public.listings_before_insert() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := auth.uid();
  active_count int;
  today_count int;
  p text;
begin
  if uid is null then raise exception 'Sign in to post'; end if;

  new.seller_id   := uid;
  new.seller_name := coalesce((select name from public.profiles where id = uid), '');
  new.status      := 'active';
  new.created_at  := now();
  new.expires_at  := now() + public.listing_life(new.category_id);

  if new.seller_name = '' then raise exception 'Complete your profile first'; end if;

  -- Free plan: 2 photos (Seller Premium with 3 photos arrives in v1.004).
  if cardinality(new.photos) > 2 then raise exception 'Too many photos'; end if;
  foreach p in array new.photos loop
    if p not like 'listings/' || uid::text || '/%' then raise exception 'Bad photo'; end if;
  end loop;

  select count(*) into active_count from public.listings
   where seller_id = uid and status = 'active' and expires_at > now();
  if active_count >= 10 then raise exception 'LIMIT_ACTIVE'; end if;

  select count(*) into today_count from public.listings
   where seller_id = uid and created_at > now() - interval '1 day';
  if today_count >= 20 then raise exception 'LIMIT_DAILY'; end if;

  return new;
end $$;

drop trigger if exists listings_before_insert on public.listings;
create trigger listings_before_insert before insert on public.listings
  for each row execute function public.listings_before_insert();

alter table public.listings enable row level security;

drop policy if exists "listing: anyone reads active" on public.listings;
drop policy if exists "listing: owner reads own"     on public.listings;
drop policy if exists "listing: owner inserts"       on public.listings;
drop policy if exists "listing: owner updates"       on public.listings;
drop policy if exists "listing: owner deletes"       on public.listings;
create policy "listing: anyone reads active" on public.listings for select to anon, authenticated
  using (status = 'active' and expires_at > now());
create policy "listing: owner reads own" on public.listings for select to authenticated
  using (seller_id = auth.uid());
create policy "listing: owner inserts" on public.listings for insert to authenticated
  with check (seller_id = auth.uid());
create policy "listing: owner updates" on public.listings for update to authenticated
  using (seller_id = auth.uid()) with check (seller_id = auth.uid());
create policy "listing: owner deletes" on public.listings for delete to authenticated
  using (seller_id = auth.uid());

-- Owners may change only the status column directly (mark sold); renewing goes through renew_listing().
revoke all on public.listings from anon, authenticated;
grant select on public.listings to anon, authenticated;
grant insert, delete on public.listings to authenticated;
grant update (status) on public.listings to authenticated;

-- Renew own listing: visible again for 5 or 30 more days from now.
create or replace function public.renew_listing(p_id uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  update public.listings
     set status = 'active', expires_at = now() + public.listing_life(category_id)
   where id = p_id and seller_id = auth.uid() and status <> 'removed';
end $$;

-- Delete own account: removes login, profile and all listings (photos are removed by the app first).
create or replace function public.delete_my_account() returns void
language plpgsql security definer set search_path = public, auth as $$
begin
  if auth.uid() is null then raise exception 'Not signed in'; end if;
  delete from auth.users where id = auth.uid();
end $$;

revoke all on function public.renew_listing(uuid)    from public, anon;
revoke all on function public.delete_my_account()    from public, anon;
grant execute on function public.renew_listing(uuid) to authenticated;
grant execute on function public.delete_my_account() to authenticated;
