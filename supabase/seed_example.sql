-- =============================================================================
-- ZAll — مثال بيانات تجريبية (اختياري، للتطوير فقط)
-- =============================================================================
-- الترتيب الصحيح:
--   1) نفّذ migrations/001_zall_schema.sql أولاً.
--   2) أنشئ مستخدماً من Supabase Dashboard → Authentication → Users → Add user
--      (بريد + كلمة مرور). انسخ الـ UUID الخاص به.
--   3) استبدل الـ UUID التجريبي بالأسفل بالـ UUID الحقيقي ثم نفّذ.
-- (الملف لا يعمل كما هو لأن profiles.id مرتبط بـ auth.users)
-- =============================================================================

-- مثال: بروفايل تجريبي
-- insert into public.profiles (
--     id, username, display_name, bio, whatsapp, phone,
--     location_label, location_url, instagram,
--     show_phone, show_whatsapp, bank_reveal_mode
-- ) values (
--     '<AUTH-USER-UUID>',
--     'demo_user',
--     'مستخدم تجريبي',
--     'هذا بروفايل تجريبي لاختبار صفحة الويب العامة',
--     '201000000000',           -- بدون + أو مسافات: واتساب دولي
--     '+201000000000',
--     'القاهرة، مصر',
--     'https://maps.google.com/?q=Cairo',
--     'demo_user',
--     true, true, 'hidden'
-- );
--
-- -- مثال: بيانات بنكية (ستظهر فقط عبر التوكن المؤقت أو وضع public)
-- insert into public.bank_details (user_id, bank_name, account_holder, account_number, iban)
-- values ('<AUTH-USER-UUID>', 'بنك تجريبي', 'مستخدم تجريبي', '123456789', 'EG0000000000000000000')
-- on conflict (user_id) do update
--   set bank_name = excluded.bank_name,
--       account_holder = excluded.account_holder,
--       account_number = excluded.account_number,
--       iban = excluded.iban;

-- فحص سريع أن الدوال تعمل:
select public.username_available('demo_user');          --> false بعد الإدخال
select * from public.public_profiles where username = 'demo_user';
select public.increment_view_count('demo_user');
