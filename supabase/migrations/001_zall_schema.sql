-- =============================================================================
-- ZAll — NFC Digital Profile | Initial schema (Supabase / PostgreSQL)
-- =============================================================================
-- Design goals:
--   1. The PUBLIC profile page must never read the raw `profiles` table or the
--      `bank_details` table directly. It reads the `public_profiles` VIEW,
--      which nulls-out any field whose privacy toggle is OFF (and any field
--      disabled by the currently-active share mode).
--   2. Bank data lives in its OWN table with owner-only RLS. It is exposed
--      only through two SECURITY DEFINER RPCs:
--        * get_public_bank_details(username) -> only if bank_reveal_mode='public'
--        * get_temp_bank_details(token)      -> only with a valid, unexpired,
--                                               unrevoked temporary-share token
--   3. View counting is done by RPC (security definer) so anonymous visitors
--      can increment a counter without having UPDATE rights on profiles.
-- =============================================================================

create extension if not exists pgcrypto;

-- -----------------------------------------------------------------------------
-- Tables
-- -----------------------------------------------------------------------------

create table if not exists public.profiles (
    id               uuid primary key references auth.users (id) on delete cascade,
    username         text not null unique
                     check (username ~ '^[a-z0-9_]{3,30}$'),
    display_name     text not null default '',
    bio              text not null default '',
    avatar_url       text,
    cover_url        text,
    -- contact / social
    whatsapp         text,           -- stored as digits, international format
    phone            text,
    public_email     text,
    location_label   text,           -- "المنزل — التجمع الخامس" (display text)
    location_url     text,           -- Google Maps link
    instagram        text,
    x_handle         text,
    linkedin         text,
    facebook         text,
    telegram         text,
    website          text,
    -- privacy toggles (enforced by the public_profiles view)
    show_phone       boolean not null default true,
    show_whatsapp    boolean not null default true,
    show_location    boolean not null default true,
    show_socials     boolean not null default true,
    show_gallery     boolean not null default true,
    show_files       boolean not null default true,
    -- how bank data may be revealed: never | temporary link | always public
    bank_reveal_mode text    not null default 'hidden'
                     check (bank_reveal_mode in ('hidden', 'temp_link', 'public')),
    -- which share mode (personal/work/...) is currently broadcast by NFC/QR
    active_mode_slug text    not null default 'personal',
    view_count       bigint  not null default 0,
    created_at       timestamptz not null default now(),
    updated_at       timestamptz not null default now()
);

create table if not exists public.share_modes (
    id             uuid primary key default gen_random_uuid(),
    user_id        uuid not null references public.profiles (id) on delete cascade,
    slug           text not null check (slug ~ '^[a-z0-9_]{2,30}$'),
    title          text not null default '',
    description    text not null default '',
    -- {"phone":true,"whatsapp":true,"location":true,"socials":true,"gallery":true,"files":true}
    visible_fields jsonb not null default '{}'::jsonb,
    is_default     boolean not null default false,
    sort_order     int not null default 0,
    created_at     timestamptz not null default now(),
    unique (user_id, slug)
);

-- Bank / transfer details — SEPARATE table, owner-only RLS, never in the view.
create table if not exists public.bank_details (
    user_id        uuid primary key references public.profiles (id) on delete cascade,
    bank_name      text,
    account_holder text,
    account_number text,
    iban           text,
    swift_code     text,
    notes          text,
    updated_at     timestamptz not null default now()
);

create table if not exists public.gallery_items (
    id         uuid primary key default gen_random_uuid(),
    user_id    uuid not null references public.profiles (id) on delete cascade,
    image_url  text not null,
    caption    text not null default '',
    sort_order int  not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists public.user_files (
    id         uuid primary key default gen_random_uuid(),
    user_id    uuid not null references public.profiles (id) on delete cascade,
    file_name  text not null,
    file_url   text not null,
    file_type  text,
    size_bytes bigint,
    created_at timestamptz not null default now()
);

-- Temporary, expiring share tokens for bank details (and future private data).
create table if not exists public.temp_shares (
    id         uuid primary key default gen_random_uuid(),
    user_id    uuid not null references public.profiles (id) on delete cascade,
    token      text not null unique default gen_random_uuid()::text,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    created_at timestamptz not null default now()
);

-- Minimal analytics: one row per public page view (written by RPC only).
create table if not exists public.view_events (
    id         bigserial primary key,
    user_id    uuid references public.profiles (id) on delete cascade,
    username   text,
    referrer   text,
    viewed_at  timestamptz not null default now()
);

create index if not exists idx_share_modes_user    on public.share_modes (user_id, sort_order);
create index if not exists idx_gallery_user        on public.gallery_items (user_id, sort_order);
create index if not exists idx_files_user          on public.user_files (user_id, created_at desc);
create index if not exists idx_temp_shares_user    on public.temp_shares (user_id);
create index if not exists idx_view_events_user    on public.view_events (user_id, viewed_at desc);

-- -----------------------------------------------------------------------------
-- updated_at trigger
-- -----------------------------------------------------------------------------

create or replace function public.touch_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists trg_profiles_touch on public.profiles;
create trigger trg_profiles_touch
    before update on public.profiles
    for each row execute function public.touch_updated_at();

drop trigger if exists trg_bank_touch on public.bank_details;
create trigger trg_bank_touch
    before update on public.bank_details
    for each row execute function public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- Default share modes: every new profile gets "personal" + "work"
-- -----------------------------------------------------------------------------

create or replace function public.create_default_modes()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.share_modes (user_id, slug, title, description, visible_fields, sort_order, is_default)
    values
        (new.id, 'personal', 'شخصي', 'كل شيء ظاهر',
         '{"phone":true,"whatsapp":true,"location":true,"socials":true,"gallery":true,"files":true}'::jsonb, 1, true),
        (new.id, 'work', 'عمل', 'بيانات العمل فقط — بدون واتساب شخصي ومعرض',
         '{"phone":true,"whatsapp":false,"location":true,"socials":true,"gallery":false,"files":true}'::jsonb, 2, false)
    on conflict (user_id, slug) do nothing;
    return new;
end;
$$;

drop trigger if exists trg_profiles_default_modes on public.profiles;
create trigger trg_profiles_default_modes
    after insert on public.profiles
    for each row execute function public.create_default_modes();

-- -----------------------------------------------------------------------------
-- Helper functions (used inside RLS policies so anon can only see what is ON)
-- -----------------------------------------------------------------------------

create or replace function public.is_gallery_visible(p_user uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
    select coalesce(
        (select p.show_gallery
           and coalesce((m.visible_fields ->> 'gallery')::boolean, true)
         from public.profiles p
         left join public.share_modes m
           on m.user_id = p.id and m.slug = p.active_mode_slug
         where p.id = p_user),
        false);
$$;

create or replace function public.is_files_visible(p_user uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
    select coalesce(
        (select p.show_files
           and coalesce((m.visible_fields ->> 'files')::boolean, true)
         from public.profiles p
         left join public.share_modes m
           on m.user_id = p.id and m.slug = p.active_mode_slug
         where p.id = p_user),
        false);
$$;

-- -----------------------------------------------------------------------------
-- RPCs
-- -----------------------------------------------------------------------------

-- Anonymous-safe username availability check (avoids exposing profiles table).
create or replace function public.username_available(p_username text)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
    select not exists (select 1 from public.profiles where username = p_username);
$$;

-- Increment the public view counter + log a minimal event. Called by the
-- public web page (anon role) — hence SECURITY DEFINER.
create or replace function public.increment_view_count(p_username text, p_referrer text default null)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user uuid;
begin
    select id into v_user from public.profiles where username = p_username;
    if v_user is null then
        return;
    end if;
    update public.profiles set view_count = view_count + 1 where id = v_user;
    insert into public.view_events (user_id, username, referrer)
    values (v_user, p_username, p_referrer);
end;
$$;

-- Bank details are revealed publicly ONLY if the owner explicitly chose
-- bank_reveal_mode = 'public'.
create or replace function public.get_public_bank_details(p_username text)
returns table (
    bank_name      text,
    account_holder text,
    account_number text,
    iban           text,
    swift_code     text,
    notes          text
)
language sql
security definer
stable
set search_path = public
as $$
    select b.bank_name, b.account_holder, b.account_number, b.iban, b.swift_code, b.notes
    from public.profiles p
    join public.bank_details b on b.user_id = p.id
    where p.username = p_username
      and p.bank_reveal_mode = 'public';
$$;

-- Bank details via a temporary token: token must exist, be unexpired and
-- unrevoked, and the owner must allow the temp-link reveal mode.
create or replace function public.get_temp_bank_details(p_token text)
returns table (
    bank_name      text,
    account_holder text,
    account_number text,
    iban           text,
    swift_code     text,
    notes          text
)
language sql
security definer
stable
set search_path = public
as $$
    select b.bank_name, b.account_holder, b.account_number, b.iban, b.swift_code, b.notes
    from public.temp_shares t
    join public.profiles p    on p.id = t.user_id
    join public.bank_details b on b.user_id = t.user_id
    where t.token = p_token
      and t.revoked_at is null
      and t.expires_at > now()
      and p.bank_reveal_mode = 'temp_link';
$$;

-- Authenticated owner creates a temp share token (valid 1..1440 minutes).
create or replace function public.create_temp_share(p_minutes int default 10)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid   uuid := auth.uid();
    v_token text;
begin
    if v_uid is null then
        raise exception 'not authenticated';
    end if;
    if p_minutes is null or p_minutes < 1 or p_minutes > 1440 then
        raise exception 'p_minutes must be between 1 and 1440';
    end if;
    insert into public.temp_shares (user_id, expires_at)
    values (v_uid, now() + make_interval(mins => p_minutes))
    returning token into v_token;
    return v_token;
end;
$$;

-- -----------------------------------------------------------------------------
-- Public view — the ONLY thing the anonymous public page reads from profiles.
-- Fields are NULLed out when the global toggle OR the active share mode hides
-- them. Bank columns are intentionally absent.
-- (View runs as its owner `postgres`, i.e. it bypasses the owner-only RLS on
--  the base table — do NOT add security_invoker.)
-- -----------------------------------------------------------------------------

create or replace view public.public_profiles as
select
    p.id,
    p.username,
    p.display_name,
    p.bio,
    p.avatar_url,
    p.cover_url,
    case when p.show_whatsapp and coalesce((m.visible_fields ->> 'whatsapp')::boolean, true)
         then p.whatsapp end as whatsapp,
    case when p.show_phone and coalesce((m.visible_fields ->> 'phone')::boolean, true)
         then p.phone end as phone,
    case when p.show_location and coalesce((m.visible_fields ->> 'location')::boolean, true)
         then p.location_label end as location_label,
    case when p.show_location and coalesce((m.visible_fields ->> 'location')::boolean, true)
         then p.location_url end as location_url,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.public_email end as public_email,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.instagram end as instagram,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.x_handle end as x_handle,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.linkedin end as linkedin,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.facebook end as facebook,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.telegram end as telegram,
    case when p.show_socials and coalesce((m.visible_fields ->> 'socials')::boolean, true)
         then p.website end as website,
    p.show_gallery,
    p.show_files,
    p.bank_reveal_mode,
    p.active_mode_slug,
    p.view_count,
    p.updated_at
from public.profiles p
left join public.share_modes m
  on m.user_id = p.id and m.slug = p.active_mode_slug;

-- -----------------------------------------------------------------------------
-- Row Level Security
-- -----------------------------------------------------------------------------

alter table public.profiles      enable row level security;
alter table public.share_modes   enable row level security;
alter table public.bank_details  enable row level security;
alter table public.gallery_items enable row level security;
alter table public.user_files    enable row level security;
alter table public.temp_shares   enable row level security;
alter table public.view_events   enable row level security;

-- profiles: owner full access; the public reads ONLY through the view above.
drop policy if exists "profiles: owner select" on public.profiles;
create policy "profiles: owner select" on public.profiles
    for select to authenticated using (id = auth.uid());
drop policy if exists "profiles: owner insert" on public.profiles;
create policy "profiles: owner insert" on public.profiles
    for insert to authenticated with check (id = auth.uid());
drop policy if exists "profiles: owner update" on public.profiles;
create policy "profiles: owner update" on public.profiles
    for update to authenticated using (id = auth.uid()) with check (id = auth.uid());
drop policy if exists "profiles: owner delete" on public.profiles;
create policy "profiles: owner delete" on public.profiles
    for delete to authenticated using (id = auth.uid());

-- share_modes: owner manages own modes. (Public page doesn't need them.)
drop policy if exists "share_modes: owner all" on public.share_modes;
create policy "share_modes: owner all" on public.share_modes
    for all to authenticated
    using (user_id = auth.uid()) with check (user_id = auth.uid());

-- bank_details: OWNER ONLY. No anon/authenticated-other policy at all.
drop policy if exists "bank_details: owner all" on public.bank_details;
create policy "bank_details: owner all" on public.bank_details
    for all to authenticated
    using (user_id = auth.uid()) with check (user_id = auth.uid());

-- gallery_items: owner manages; public can list only if gallery is visible.
drop policy if exists "gallery_items: owner insert" on public.gallery_items;
create policy "gallery_items: owner insert" on public.gallery_items
    for insert to authenticated with check (user_id = auth.uid());
drop policy if exists "gallery_items: owner update" on public.gallery_items;
create policy "gallery_items: owner update" on public.gallery_items
    for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
drop policy if exists "gallery_items: owner delete" on public.gallery_items;
create policy "gallery_items: owner delete" on public.gallery_items
    for delete to authenticated using (user_id = auth.uid());
drop policy if exists "gallery_items: owner select" on public.gallery_items;
create policy "gallery_items: owner select" on public.gallery_items
    for select to authenticated using (user_id = auth.uid());
drop policy if exists "gallery_items: public select if visible" on public.gallery_items;
create policy "gallery_items: public select if visible" on public.gallery_items
    for select to anon, authenticated
    using (public.is_gallery_visible(user_id));

-- user_files: same pattern as gallery.
drop policy if exists "user_files: owner insert" on public.user_files;
create policy "user_files: owner insert" on public.user_files
    for insert to authenticated with check (user_id = auth.uid());
drop policy if exists "user_files: owner update" on public.user_files;
create policy "user_files: owner update" on public.user_files
    for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
drop policy if exists "user_files: owner delete" on public.user_files;
create policy "user_files: owner delete" on public.user_files
    for delete to authenticated using (user_id = auth.uid());
drop policy if exists "user_files: owner select" on public.user_files;
create policy "user_files: owner select" on public.user_files
    for select to authenticated using (user_id = auth.uid());
drop policy if exists "user_files: public select if visible" on public.user_files;
create policy "user_files: public select if visible" on public.user_files
    for select to anon, authenticated
    using (public.is_files_visible(user_id));

-- temp_shares: owner only (creation normally goes through the RPC).
drop policy if exists "temp_shares: owner all" on public.temp_shares;
create policy "temp_shares: owner all" on public.temp_shares
    for all to authenticated
    using (user_id = auth.uid()) with check (user_id = auth.uid());

-- view_events: owner can read own stats; writes happen via definer RPC only.
drop policy if exists "view_events: owner select" on public.view_events;
create policy "view_events: owner select" on public.view_events
    for select to authenticated using (user_id = auth.uid());

-- -----------------------------------------------------------------------------
-- Grants (RLS still applies on top of these)
-- -----------------------------------------------------------------------------

revoke all on public.profiles      from anon, authenticated;
revoke all on public.bank_details  from anon, authenticated;
revoke all on public.temp_shares   from anon, authenticated;
revoke all on public.view_events   from anon, authenticated;
revoke all on public.public_profiles from anon, authenticated;

grant select, insert, update, delete on public.profiles      to authenticated;
grant select, insert, update, delete on public.share_modes   to authenticated;
grant select, insert, update, delete on public.bank_details  to authenticated;
grant select, insert, update, delete on public.temp_shares   to authenticated;
grant select, insert, update, delete on public.gallery_items to authenticated;
grant select, insert, update, delete on public.user_files    to authenticated;
grant select on public.gallery_items to anon;
grant select on public.user_files    to anon;
grant select on public.view_events   to authenticated;
grant select on public.public_profiles to anon, authenticated;

revoke all on function public.create_temp_share(int)        from public;
revoke all on function public.increment_view_count(text, text) from public;
revoke all on function public.get_temp_bank_details(text)   from public;
revoke all on function public.get_public_bank_details(text) from public;
revoke all on function public.username_available(text)      from public;

grant execute on function public.create_temp_share(int)        to authenticated;
grant execute on function public.increment_view_count(text, text) to anon, authenticated;
grant execute on function public.get_temp_bank_details(text)   to anon, authenticated;
grant execute on function public.get_public_bank_details(text) to anon, authenticated;
grant execute on function public.username_available(text)      to anon, authenticated;

-- -----------------------------------------------------------------------------
-- Storage buckets + policies
--   avatars / gallery : public buckets (profile pictures are public by design)
--   files             : public bucket BUT object paths are
--                       {user_id}/{uuid}-{filename} (unguessable). The row in
--                       user_files is what the public page lists, gated by
--                       is_files_visible(). To harden further, flip this bucket
--                       to private and serve time-limited signed URLs from a
--                       trusted backend — see docs/SECURITY.md.
--   Uploads are restricted to the owner's own folder: {auth.uid()}/...
-- -----------------------------------------------------------------------------

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
    ('avatars', 'avatars', true,  5242880,
     array['image/jpeg', 'image/png', 'image/webp']),
    ('gallery', 'gallery', true, 10485760,
     array['image/jpeg', 'image/png', 'image/webp', 'image/gif']),
    ('files',   'files',   true, 26214400,
     array['application/pdf', 'application/msword',
           'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
           'application/vnd.ms-excel',
           'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
           'text/plain'])
on conflict (id) do nothing;

drop policy if exists "storage: public read avatars"  on storage.objects;
drop policy if exists "storage: public read gallery"  on storage.objects;
drop policy if exists "storage: public read files"    on storage.objects;
drop policy if exists "storage: owner write avatars"  on storage.objects;
drop policy if exists "storage: owner write gallery"  on storage.objects;
drop policy if exists "storage: owner write files"    on storage.objects;

create policy "storage: public read avatars" on storage.objects
    for select using (bucket_id = 'avatars');
create policy "storage: public read gallery" on storage.objects
    for select using (bucket_id = 'gallery');
create policy "storage: public read files" on storage.objects
    for select using (bucket_id = 'files');

create policy "storage: owner write avatars" on storage.objects
    for all to authenticated
    using  (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text)
    with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "storage: owner write gallery" on storage.objects
    for all to authenticated
    using  (bucket_id = 'gallery' and (storage.foldername(name))[1] = auth.uid()::text)
    with check (bucket_id = 'gallery' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "storage: owner write files" on storage.objects
    for all to authenticated
    using  (bucket_id = 'files' and (storage.foldername(name))[1] = auth.uid()::text)
    with check (bucket_id = 'files' and (storage.foldername(name))[1] = auth.uid()::text);
