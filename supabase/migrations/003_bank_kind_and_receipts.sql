-- 003: bank vs wallet providers + transfer-receipt notifications.
--
-- 1) bank_details gains `kind` ('bank' | 'wallet') and `provider`
--    (catalog name chosen in the app/web dropdown, e.g. 'بنك الخرطوم'
--    or 'ماي كاشي'). bank_name keeps storing the display name.
-- 2) The two bank-reveal RPCs also return kind/provider.
-- 3) public_profiles gains has_bank_details so the public page can show
--    the "send a transfer receipt" form whenever the owner configured
--    payment details (without leaking them when reveal mode is hidden).
-- 4) transfer_receipts: visitors submit sender name + amount + receipt
--    image; only the owner can read/update/delete their rows.
-- 5) Storage bucket `receipts` (public, 10 MB, images + PDF) for the
--    receipt screenshots. Paths are <profile_id>/<uuid>.<ext>; rows in
--    transfer_receipts are the only way the app lists them.

-- ---------------------------------------------------------- bank kind/provider
alter table public.bank_details
    add column if not exists kind     text not null default 'bank',
    add column if not exists provider text;

update public.bank_details set kind = 'bank' where kind is null;

-- ---------------------------------------------------------- RPCs return kind/provider
-- (return-type change requires DROP first)
drop function if exists public.get_public_bank_details(text);
drop function if exists public.get_temp_bank_details(text);

create or replace function public.get_public_bank_details(p_username text)
returns table (
    bank_name      text,
    account_holder text,
    account_number text,
    iban           text,
    swift_code     text,
    notes          text,
    kind           text,
    provider       text
)
language sql
security definer
stable
set search_path = public
as $$
    select b.bank_name, b.account_holder, b.account_number, b.iban, b.swift_code, b.notes, b.kind, b.provider
    from public.profiles p
    join public.bank_details b on b.user_id = p.id
    where p.username = p_username
      and p.bank_reveal_mode = 'public';
$$;

create or replace function public.get_temp_bank_details(p_token text)
returns table (
    bank_name      text,
    account_holder text,
    account_number text,
    iban           text,
    swift_code     text,
    notes          text,
    kind           text,
    provider       text
)
language sql
security definer
stable
set search_path = public
as $$
    select b.bank_name, b.account_holder, b.account_number, b.iban, b.swift_code, b.notes, b.kind, b.provider
    from public.temp_shares t
    join public.profiles p    on p.id = t.user_id
    join public.bank_details b on b.user_id = t.user_id
    where t.token = p_token
      and t.revoked_at is null
      and t.expires_at > now()
      and p.bank_reveal_mode = 'temp_link';
$$;

-- ---------------------------------------------------------- public view: has_bank_details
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
    exists (select 1 from public.bank_details b where b.user_id = p.id) as has_bank_details,
    p.bank_reveal_mode,
    p.active_mode_slug,
    p.view_count,
    p.updated_at
from public.profiles p
left join public.share_modes m
  on m.user_id = p.id and m.slug = p.active_mode_slug;

grant select on public.public_profiles to anon, authenticated;

-- ---------------------------------------------------------- transfer receipts
create table if not exists public.transfer_receipts (
    id          uuid primary key default gen_random_uuid(),
    profile_id  uuid not null references public.profiles (id) on delete cascade,
    sender_name text not null,
    amount      text not null,
    note        text,
    receipt_url text not null,
    seen        boolean not null default false,
    created_at  timestamptz not null default now()
);

create index if not exists transfer_receipts_profile_idx
    on public.transfer_receipts (profile_id, created_at desc);

alter table public.transfer_receipts enable row level security;

-- Anyone (the visitor page is public) may submit a receipt; the
-- receipt_url must point into our public receipts bucket. NOTE: do NOT
-- add an EXISTS subquery against public.profiles here — the anon role has
-- no SELECT privilege on that table (only on the public_profiles view),
-- which made every visitor insert fail with 401 permission denied.
-- The profile_id FK still guarantees the profile exists. (Fixed by 004.)
create policy "anon can submit transfer receipts"
    on public.transfer_receipts for insert to anon, authenticated
    with check (receipt_url like '%/object/public/receipts/%');

create policy "owner reads own transfers"
    on public.transfer_receipts for select to authenticated
    using (profile_id = auth.uid());

create policy "owner updates own transfers"
    on public.transfer_receipts for update to authenticated
    using (profile_id = auth.uid())
    with check (profile_id = auth.uid());

create policy "owner deletes own transfers"
    on public.transfer_receipts for delete to authenticated
    using (profile_id = auth.uid());

-- ---------------------------------------------------------- receipts bucket
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'receipts', 'receipts', true, 10485760,
    array['image/jpeg','image/png','image/webp','image/gif','image/heic','image/heif','application/pdf']
)
on conflict (id) do update
    set public = excluded.public,
        file_size_limit = excluded.file_size_limit,
        allowed_mime_types = excluded.allowed_mime_types;

create policy "anyone can upload receipts"
    on storage.objects for insert to anon, authenticated
    with check (bucket_id = 'receipts');

create policy "receipts are readable"
    on storage.objects for select to public
    using (bucket_id = 'receipts');

create policy "owner deletes own receipts"
    on storage.objects for delete to authenticated
    using (
        bucket_id = 'receipts'
        and (storage.foldername(name))[1] = auth.uid()::text
    );
