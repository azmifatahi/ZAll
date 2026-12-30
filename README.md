# ZAll — بروفايل رقمي بـ NFC

شارك بروفايلك وملفاتك وبيانات التحويل بلمسة هاتف واحدة. الشريحة/الـ HCE تحمل
**رابطاً فقط** (`https://DOMAIN/u/{username}`) يفتح صفحتك العامة في متصفح أي
هاتف — حتى لو لم يكن عند الطرف الآخر التطبيق. الصور والملفات والبنك تُخزَّن في
السحابة (Supabase) محمية بـ Postgres RLS، ولا تُكتب أبداً على الشريحة نفسها
(سعة NTAG215 ‏~504 بايت).

## مكونات المشروع

| مجلد | ماذا فيه |
|---|---|
| [`android/`](android) | تطبيق Kotlin + Jetpack Compose (MVVM، عربي RTL، وضع ليلي/نهاري): تسجيل دخول، محرر بروفايل مع مفاتيح خصوصية، أوضاع مشاركة (شخصي/عمل/…)، رفع صور وملفات، كتابة/قراءة شرائح NDEF، بث HCE هاتف-لهاتف، توليد QR، إحصائيات زيارات. |
| [`web/`](web) | الصفحة العامة (React/Vite) على مسار `/u/{username}` + نموذج تعبئة البيانات على الويب `/edit` (نفس الحقول والرفع والتوجلات — يصلح رابطاً لمن لا يريد تثبيت التطبيق). تُنشر على GitHub Pages أو Cloudflare بمفاتيح بيئة. |
| [`supabase/`](supabase/migrations/001_zall_schema.sql) | مخطط قاعدة البيانات كاملاً: الجداول، `public_profiles` View (يحجب الحقول المطفأة)، جدول بنك منفصل بـ RLS مالك-فقط، RPCs للتوكن المؤقت وعداد الزيارات، وبوكيتات التخزين وسياساتها. |

## كيف تعمل المشاركة؟

1. **ملصق مادي (الأضمن)**: اكتب الرابط على NTAG — يقرأه أي أندرويد أو iPhone
   ويفتح المتصفح تلقائياً.
2. **هاتف-لهاتف HCE (أندرويد فقط)**: خدمة `ProfileHostService` تحاكي شريحة
   NDEF Type-4 (AID ‏`D2760000850101`) عند التلامس.
3. **QR Code (البديل الدائم)**: داخل التطبيق وعلى الصفحة العامة.
   **حقيقة iOS**: iOS يمنع بثّ NFC هاتف-لهاتف من تطبيقات الطرف الثالث،
   فالملصق المادي وQR هما المسار — موثّق داخل التطبيق نفسه.

خصوصية البنك بثلاثة أوضاع يختارها المالك: **مخفي دائماً** (الافتراضي) ·
**برابط مؤقت** (توكن خادم-مُنشأ صالح 10 دقائق) · **عام**.

## التشغيل السريع

```bash
# 1) Supabase: أنشئ مشروعاً ثم نفّذ supabase/migrations/001_zall_schema.sql
#    في SQL Editor. (التفاصيل: docs/SETUP.md)

# 2) تطبيق أندرويد (Android Studio + JDK 17)
cd android
# local.properties: SUPABASE_URL, SUPABASE_ANON_KEY, PUBLIC_BASE_URL
./gradlew assembleDebug    # أو افتح المشروع في Android Studio

# 3) صفحة الويب
cd ../web
cp .env.example .env       # نفس القيم الثلاث
npm install && npm run dev # /u/{username} يعمل كما في الإنتاج
```

النشر: نفس مخرجات `web/dist` تصلح لـ **GitHub Pages** (Workflow مجهّز في
`.github/workflows/web-pages.yml` مع توليد `404.html` تلقائياً) أو
**Cloudflare Pages + دومين شخصي** (`public/_redirects` موجود؛
`PUBLIC_BASE_URL=https://zall.<domain>`). المقارنة والخطوات خطوة-بخطوة في
[`docs/SETUP.md`](docs/SETUP.md) — الروابط المطبوعة على الشرائح يجب أن تبقى
على دومين ثابت، لذا يُفضَّل تثبيت الدومين قبل البرمجة الجماعية.

## الوثائق
- [`docs/SETUP.md`](docs/SETUP.md) — بناء/تشغيل/اختبار NFC على جهاز حقيقي + خطوات النشر على GitHub Pages مقابل Cloudflare.
- [`docs/SECURITY.md`](docs/SECURITY.md) — نموذج التهديدات، ما تم تنفيذه فعلاً في RLS/RPCs، والمفاضلات الصريحة (مثل بوكيت الملفات العام بالرابط المباشر ومسار ترقيته إلى روابط موقّعة).
- [`supabase/seed_example.sql`](supabase/seed_example.sql) — مثال بيانات تجريبية اختيارية.

## هيكل سريع للمصدر
```
android/app/src/main/java/com/zall/app/
├── MainActivity.kt            # تنقّل سفلي + Foreground Dispatch للـ NFC
├── viewmodel/AppViewModel.kt  # حالة التطبيق والعمليات (MVVM)
├── data/                      # DTOs + عميل Supabase (Auth/REST/Storage) + الجلسة
├── nfc/                       # كتابة/قراءة NDEF + خدمة HCE (ProfileHostService)
├── ui/screens/                # Auth/Home/Editor/Media/NfcTools/More
└── util/                      # ZallUrls (wa.me/tel) + توليد QR
web/src/                       # صفحات: Home / PublicProfile (/u/..) / EditProfile (/edit)
supabase/migrations/           # 001: schema + RLS + RPCs + views + storage
```
