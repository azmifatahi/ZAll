-- 004: fix visitor transfer-receipt inserts failing with
-- 401 "permission denied for table profiles".
--
-- Root cause: the 003 INSERT policy contained
--   exists (select 1 from public.profiles p where p.id = profile_id)
-- but the anon role intentionally has no SELECT privilege on
-- public.profiles (public reads go through the public_profiles view), so
-- policy evaluation itself failed for every anonymous submission.
--
-- Fix: drop the subquery. The profile_id foreign key still guarantees a
-- real profile, and the receipt_url pattern check prevents junk rows.

drop policy "anon can submit transfer receipts" on public.transfer_receipts;

create policy "anon can submit transfer receipts"
    on public.transfer_receipts for insert to anon, authenticated
    with check (receipt_url like '%/object/public/receipts/%');
