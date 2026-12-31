-- 005: unified transfers (incoming + outgoing), receipt matching, user finder.
--
-- transfer_receipts evolves into the transfers ledger:
--   profile_id       = RECIPIENT profile (owner of the money)
--   sender_user_id   = ZAll user who sent (null for public-page visitors)
--   recipient_name / recipient_account = what the receipt shows as the
--                      destination (entered by the sender) -> matched by
--                      trigger against the recipient's bank_details.
--   match_status     = 'matched' | 'unmatched' | 'unknown'
--   amount_value     = numeric amount parsed from the free-text amount.
-- find_transfer_recipient() lets a logged-in sender find a ZAll user by
-- account number / IBAN / phone / WhatsApp / username / name.

-- ------------------------------------------------------------ columns
alter table public.transfer_receipts
    add column if not exists sender_user_id   uuid references public.profiles (id) on delete set null,
    add column if not exists recipient_name   text,
    add column if not exists recipient_account text,
    add column if not exists match_status     text not null default 'unknown',
    add column if not exists amount_value     numeric;

create index if not exists transfer_receipts_sender_idx
    on public.transfer_receipts (sender_user_id, created_at desc);

update public.transfer_receipts
   set amount_value = nullif(regexp_replace(amount, '[^0-9.]', '', 'g'), '')::numeric
 where amount_value is null;

-- ------------------------------------------------------------ digit normalizer
create or replace function public.digits_norm(v text)
returns text language sql immutable as $$
    select case
        when regexp_replace(coalesce(v, ''), '[^0-9]', '', 'g') like '249%'
            then substring(regexp_replace(coalesce(v, ''), '[^0-9]', '', 'g') from 4)
        else regexp_replace(coalesce(v, ''), '[^0-9]', '', 'g')
    end;
$$;

-- ------------------------------------------------------------ matching trigger
create or replace function public.compute_transfer_match()
returns trigger language plpgsql security definer set search_path = public as $$
declare
    b_account text;
    b_iban    text;
    b_holder  text;
    p_phone   text;
    p_wa      text;
    entered   text;
    entered_name text;
    candidates text[];
begin
    NEW.amount_value := nullif(regexp_replace(coalesce(NEW.amount, ''), '[^0-9.]', '', 'g'), '')::numeric;
    NEW.match_status := 'unknown';

    select account_number, iban, account_holder
      into b_account, b_iban, b_holder
      from public.bank_details where user_id = NEW.profile_id;

    select phone, whatsapp into p_phone, p_wa
      from public.profiles where id = NEW.profile_id;

    entered := public.digits_norm(NEW.recipient_account);
    entered_name := lower(trim(coalesce(NEW.recipient_name, '')));

    candidates := array_remove(array[
        public.digits_norm(b_account),
        public.digits_norm(b_iban),
        public.digits_norm(p_phone),
        public.digits_norm(p_wa)
    ], '');

    if entered <> '' and coalesce(array_length(candidates, 1), 0) > 0 then
        if entered = any (candidates) then
            NEW.match_status := 'matched';
        else
            NEW.match_status := 'unmatched';
        end if;
    elsif entered_name <> '' and b_holder is not null then
        if entered_name = lower(trim(b_holder)) then
            NEW.match_status := 'matched';
        else
            NEW.match_status := 'unmatched';
        end if;
    end if;

    return NEW;
end $$;

drop trigger if exists transfer_match_before_insert on public.transfer_receipts;
create trigger transfer_match_before_insert
    before insert on public.transfer_receipts
    for each row execute function public.compute_transfer_match();

-- ------------------------------------------------------------ recipient finder
create or replace function public.find_transfer_recipient(p_query text)
returns table (
    profile_id   uuid,
    username     text,
    display_name text,
    avatar_url   text,
    bank_kind    text,
    bank_provider text,
    matched_on   text
)
language sql security definer stable set search_path = public as $$
    with q as (
        select lower(trim(p_query)) as raw, public.digits_norm(p_query) as digits
    )
    select p.id, p.username, p.display_name, p.avatar_url, b.kind, b.provider,
        case
            when q.digits <> '' and public.digits_norm(b.account_number) = q.digits then 'رقم حساب'
            when q.digits <> '' and public.digits_norm(b.iban) = q.digits then 'IBAN'
            when q.digits <> '' and public.digits_norm(p.phone) = q.digits then 'هاتف'
            when q.digits <> '' and public.digits_norm(p.whatsapp) = q.digits then 'واتساب'
            when p.username = q.raw then 'اسم مستخدم'
            else 'اسم'
        end as matched_on
    from public.profiles p
    left join public.bank_details b on b.user_id = p.id
    cross join q
    where p.id <> auth.uid()
      and (
            (q.digits <> '' and (
                public.digits_norm(b.account_number) = q.digits
                or public.digits_norm(b.iban) = q.digits
                or public.digits_norm(p.phone) = q.digits
                or public.digits_norm(p.whatsapp) = q.digits))
            or p.username = q.raw
            or (length(q.raw) >= 2 and p.display_name ilike '%' || q.raw || '%')
          )
    limit 6;
$$;

grant execute on function public.find_transfer_recipient(text) to authenticated;

-- ------------------------------------------------------------ RLS: user-to-user sends
drop policy "anon can submit transfer receipts" on public.transfer_receipts;

create policy "anyone can submit transfer receipts"
    on public.transfer_receipts for insert to anon, authenticated
    with check (
        receipt_url like '%/object/public/receipts/%'
        and (sender_user_id is null or sender_user_id = auth.uid())
    );

create policy "sender reads own sent transfers"
    on public.transfer_receipts for select to authenticated
    using (sender_user_id = auth.uid());

create policy "sender deletes own sent transfers"
    on public.transfer_receipts for delete to authenticated
    using (sender_user_id = auth.uid());
