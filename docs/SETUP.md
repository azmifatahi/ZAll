# ZAll — التشغيل والبناء والاختبار ونشر الصفحة العامة

## نظرة معمارية (30 ثانية)
```
[شريحة NFC / HCE] ── يحمل URL فقط ──▶ https://DOMAIN/u/{username}
                                            │
[تطبيق Android] ── Supabase REST/Auth/Storage ──▶ [PostgreSQL + RLS + Storage]
[صفحة ويب React] ── Supabase REST (anon + RLS) ──▶   public_profiles VIEW
                                            └──▶ RPCs (bank temp / counters)
```
الشريحة لا تحمل صوراً ولا بيانات بنكية (سعة NTAG215 ‏~504B) — تحمل الرابط فقط،
والرابط يفتح الصفحة العامة في متصفح أي هاتف، حتى لو لم يكن لديه التطبيق.

---

## 1) Supabase (مرة واحدة)
1. أنشئ مشروعاً مجانياً في [supabase.com](https://supabase.com) وانسخ:
   `Project URL` و `anon public key` (Settings → API).
2. نفّذ [السكربت كاملاً](../supabase/migrations/001_zall_schema.sql):
   Supabase Dashboard → SQL Editor → الصق → Run.
   (أو عبر CLI: `supabase link --project-ref <REF>` ثم `supabase db push`)
3. للتطوير السريع أطفئ تأكيد البريد مؤقتاً:
   Authentication → Providers → Email → «Confirm email» = OFF
   (فعّله قبل الإنتاج الحقيقي إن أردت).
4. خذ قيمتين ستضعهما في التطبيق والويب:
   `SUPABASE_URL=https://<project>.supabase.co` و `SUPABASE_ANON_KEY=<anon key>`.

> **حالة هذا الريبو:** المشروع `ZAll` أُنشئ فعليًا (ref `bvvtucpzwoifggcbjrmp`،
> URL ‏`https://bvvtucpzwoifggcbjrmp.supabase.co`) وطُبّق مخطط
> `001_zall_schema.sql` كاملًا (بعنوان migrations ‏`001a..001e`)، مع:
> تأكيد البريد التلقائي مفعّل للتجربة، وروابط التوجيه المسموحة مضبوطة
> (GitHub Pages + ‏`zall://auth-callback`)، ومستخدم تجريبي
> `demo@zall.app` ببروفايل `demo_user`. القيم العامة (URL + المفتاح
> المنشور publishable) مدمجة افتراضيًا في بناء التطبيق وويب الإنتاج.

### تفعيل زر «الاستمرار مع Google» (خطوة واحدة منك)
التطبيق والويب يستخدمان تدفق OAuth عبر المتصفح (PKCE)، فلا حاجة لأي
Google Android Client أو بصمة SHA-1. المطلوب فقط عميل Web واحد يُلصق
في داشبورد Supabase (لا ترسل السرّ لأي محادثة):
1. [Google Cloud Console](https://console.cloud.google.com/apis/credentials)
   ← **Create Credentials ← OAuth client ID ← Web application**.
   في **Authorized redirect URIs** أضف:
   `https://bvvtucpzwoifggcbjrmp.supabase.co/auth/v1/callback`
2. Supabase Dashboard لمشروع **ZAll** ← **Authentication ← Providers ← Google**
   ← فعّل، والصق **Client ID** و**Client Secret** ← **Save**.
من تلك اللحظة يعمل الزر في التطبيق والويب مباشرة. (للإنتاج لاحقًا:
أطفئ «تأكيد تلقائي» للبريد من نفس الشاشة إن أردت تحقق الإيميل.)

## 2) تطبيق Android
المتطلبات: Android Studio (Hedgehog أو أحدث) + JDK 17. المشروع في [`../android`](../android).

```bash
cd android
# ملف الإعدادات — لِن يُرفع على Git (موجود في .gitignore)
cat > local.properties <<EOF
sdk.dir=/path/to/Android/Sdk
SUPABASE_URL=https://<project>.supabase.co
SUPABASE_ANON_KEY=<anon key>
PUBLIC_BASE_URL=https://YOUR_DOMAIN.example
EOF
```
> ملاحظة: الريبو لا يحتوي `gradle-wrapper.jar` (لا يمكن توليده بلا JDK في بيئة
> الإنشاء). عند فتح المشروع أول مرة في Android Studio سيقترح إنشاء الـ Wrapper
> تلقائياً، أو نفّذ (إن كان لديك Gradle): `gradle wrapper --gradle-version 8.9`.
> الـ CI في GitHub Actions يقوم بهذه الخطوة تلقائياً قبل البناء.

```bash
./gradlew assembleDebug            # APK تجريبي: app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug             # تثبيت مباشرة على هاتف موصول (USB debugging)
./gradlew testDebugUnitTest        # اختبارات الوحدة (روابط wa.me / tel-)
```
إعدادات البناء تقرأ `SUPABASE_URL`/`SUPABASE_ANON_KEY`/`PUBLIC_BASE_URL` من
`local.properties` ثم من متغيرات البيئة (`System.getenv`) ثم placeholders —
الـ CI يمررها كـ Secrets.

### اختبار NFC على جهاز حقيقي (قائمة فحص)
لا يوجد محاكي يدعم NFC حقيقياً — الاختبار على هاتفين أندرويد فعليين:
1. **كتابة شريحة**: افتح التطبيق ← تبويب «NFC و QR» ← «اكتب على شريحة NFC»
   ← قرّب ظهر الهاتف من ملصق NTAG215. يجب ظهور «تمت الكتابة والتحقق بنجاح».
   التطبيق يعيد قراءة الشريحة بعد الكتابة ويقارن المحتوى قبل إعلان النجاح.
2. **قراءة شريحة**: «اقرأ شريحة» ثم قرّب أي شريحة NDEF — يعرض الرابط المستخرج.
3. **فتح باللمس (Tag)**: ألصق الشريحة، ثم المسها بهاتف آخر (مع أو بدون التطبيق):
   يفتح المتصفح على `https://DOMAIN/u/{username}` تلقائياً لأن السجل من نوع URI.
4. **HCE هاتف-لهاتف**: فعّل وضع «شارك بالحافة» على الهاتف الأول (الشاشة مفتوحة،
   NFC مفعّل)، وقرّب الهاتفين. يستجيب الطرف الآخر عبر قارئ NFC
   (Service من نوع HostApduService بـ AID ‏`D2760000850101` = تطبيق NDEF T4T).
   ملاحظة واقعية: بثّ HCE الذي يفتح رابطاً على هاتف آخر **دون فتح أي تطبيق على
   الطرف الآخر** يعتمد على مكدّس NFC في ذلك الهاتف؛ المسار المضمون دائماً هو
   الشريحة المادية وQR — لذلك التطبيق يعرض QR كبيراً دائماً كبديل فوري.
5. **iOS حقيقة تقنية**: iOS يمنع بثّ NFC هاتف-لهاتف (Host Card Emulation)
   لتطبيقات الطرف الثالث. ما يدعمه iPhone هو **قراءة** شريحة NDEF خارجية
   (CoreNFC) وفتح الـ URI في Safari — لهذا الملصقات المادية تعمل مع iPhone،
   وبديل HCE على iOS هو QR Code (موجود في التطبيق وعلى الصفحة العامة).

## 3) الصفحة العامة + نموذج التعبئة (Web)
المشروع في [`../web`](../web) — React + Vite + TypeScript.

```bash
cd web
cp .env.example .env     # ضع SUPABASE_URL و SUPABASE_ANON_KEY و PUBLIC_BASE_URL
npm install
npm run dev              # http://localhost:5173  ( / — /u/{username} — /edit )
npm run build            # إخراج ثابت في dist/ جاهز لأي استضافة
```
المسارات: `/` هبوط ودعوة لإنشاء رابط، `/u/{username}` البروفايل العام،
`/edit` نموذج تعبئة البيانات على الويب (نفس بيانات التطبيق — تسجيل دخول
بالبريد ثم املأ كل الحقول والصور والملفات والبانك والتوجلات).
> «رابط يعبّي فيه المستخدم بياناته» = صفحة `/edit` هذه. يمكن مشاركتها كما هي.

### أين ننشرها؟ GitHub Pages أم Cloudflare بدومينك الشخصي؟
نفس مجلد `dist/` يعمل على الاثنين، والاختيار يحدد فقط عنوان الرابط النهائي:

| | GitHub Pages | Cloudflare Pages (مُوصى به مع دومين شخصي) |
|---|---|---|
| العنوان | `https://<user>.github.io/ZAll/u/azmi` | `https://zall.<your-domain>/u/azmi` |
| خطوات | Workflow ‏`.github/workflows/web-pages.yml` مجهّز: Settings → Pages → Source = GitHub Actions. ضع Secrets: `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY` | Pages → Connect to Git → اختر الريبو. Build: `npm run build`، Output: `dist`. أضف نفس الـ env vars ثم Domain جديد: `zall.yourdomain.com` |
| إعادة كتابة `/u/...` | سكربت `web/scripts/make-404.mjs` يولّد `404.html` نسخة من الـ SPA بعد البناء (حيلة GitHub Pages المعروفة) | ملف `public/_redirects` الموجود في المشروع: `/* /index.html 200` |
| `PUBLIC_BASE_URL` | `https://<user>.github.io/ZAll` (لاحظ بادئة الريبو) | `https://zall.<your-domain>` |
| تكلفة | مجاني | مجاني (خطة Pages) + دومينك موجود أصلاً |

**قراري المقترح** بعد ما ترسله: ابدأ على Cloudflare بدومين فرعي
`zall.<domain>` لأن روابط NFC/QR يجب أن تكون قصيرة وثابتة — تغيير الدومين
لاحقاً يعني إعادة برمجة كل الشرائح المطبوعة. لو أردت أن أجهّز هذا لك أرسل لي
الدومين (واسم النطاق الفرعي المفضل) وسأضبط `PUBLIC_BASE_URL` والوثائق عليه.

## 4) CI (GitHub Actions)
- `.github/workflows/web-pages.yml` — بناء ونشر `web/` إلى GitHub Pages.
- `.github/workflows/android-ci.yml` — توليد الـ wrapper + `assembleDebug`.
فعّل الـ workflows من تبويب Actions بعد أول Push. أسرار المستودع المطلوبة:
`VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY` (للويب) و`SUPABASE_URL`,
`SUPABASE_ANON_KEY`, `PUBLIC_BASE_URL` (للأندرويد) — أو اكتفِ بملفات محلية للتطوير.

## 5) اختبار الأمان السريع (قبل مشاركة أي رابط)
من Terminal (بعد تنفيذ السكربت):
```bash
# يجب أن يرجع 401/403 أو قائمة فارغة عند استخدام anon key على الجداول الخام:
curl "$SUPABASE_URL/rest/v1/profiles?select=*" -H "apikey: $SUPABASE_ANON_KEY"
curl "$SUPABASE_URL/rest/v1/bank_details?select=*"  -H "apikey: $SUPABASE_ANON_KEY"
# العام المسموح فقط:
curl "$SUPABASE_URL/rest/v1/public_profiles?username=eq.<user>" -H "apikey: $SUPABASE_ANON_KEY"
```

## 6) مركز «التحويلات» (Migration 005 + Edge Function)

- **القسم والتبويب**: تبويب «التحويلات» في شريط التطبيق السفلي + صفحة ويب `/transfers` — يعرض الوارد والصادر منفصلين.
- **الجرد وكشف الحساب**: إجماليات ونسب مئوية لفترة قابلة للاختيار (اليوم/الأسبوع/الشهر/نطاق مخصص)، مع طباعة كشف حساب من الويب ومشاركته من التطبيق.
- **الشاشة الرئيسية**: قسم «التحويلات» يعرض آخر ٥ عمليات.
- **المطابقة التلقائية**: عند رفع إشعار التحويل يُفحص تلقائياً اسم المستلم ورقم حسابه/IBAN/هاتفه مقابل بيانات المستلم المضبوطة (`match_status`: matched/unmatched/unknown) — عدم المطابقة يُظهر تنبيه «قد يكون احتيال/هكر» للمستلم داخل التطبيق وفي رسالة الواتساب التلقائية.
- **البحث عن مستلم**: دالة `find_transfer_recipient` (مصادَقون فقط) تبحث بالاسم/اسم المستخدم/رقم الحساب/IBAN/الهاتف/واتساب وتقترح المستخدم المقابل تلقائياً.
- **إشعار الهاتف**: قناة محلية `zall_transfers` عند زيادة عدّاد الوارد غير المقروء (مع طلب إذن POST_NOTIFICATIONS على Android 13+). الإشعار عن بُعد أثناء إغلاق التطبيق يتطلب إعداد FCM لاحقاً.
- **واتساب تلقائي**: الـ Edge Function ‏`transfer-notify` منشورة وتُستدعى تلقائياً بعد كل تحويل — المُرسل لا يرسل أي واتساب يدوياً. للإرسال الفعلي أضف أسرار المشروع:
  - `WHATSAPP_ACCESS_TOKEN` — توكن Meta WhatsApp Cloud API
  - `WHATSAPP_PHONE_NUMBER_ID` — رقم المُرسل على Meta
  بدونها ترجع الدالة `whatsapp: "not_configured"` ويظل التوصيل داخل التطبيق فورياً مع الشارة.

## 7) شعارات البنوك والمحافظ

قوائم البنوك/المحافظ تعرض شعار المؤسسة الحقيقي (من نطاقها الرسمي) مع بديل مونوغرام ملون عند غياب الشعار. أُضيفت المحافظ الناشئة المرخصة من بنك السودان المركزي: بيدي (زين)، صاح (سوداني)، سودان باي، برافو، زخر، نيل باي، قروشي، مشرق، أمن بلس، مصرفك، سودابايت، ريتا باي — بالإضافة إلى المحافظ القائمة (بنكك، فوري، أوكاش، ساهل، ماي كاشي، كاشي موبايل، MTN MoMo، تطبيقات البنوك).

## 8) واتساب التلقائي: القالب مطلوب للإرسال الاستباقي

رسائل WhatsApp النصية الحرة تعمل فقط داخل نافذة 24 ساعة من آخر رسالة من المستلم
لرقمك التجاري. إشعار «تحويل جديد» رسالة استباقية، لذا ترسل الدالة
`transfer-notify` نصياً أولاً، وعند رفض Meta (عادة خطأ 131047) تسقط تلقائياً
إلى **قالب Template** معتمد. خطوة واحدة مطلوبة منك في Meta Business:

1. WhatsApp ← **Message templates** ← Create template:
   - الاسم: `new_transfer_alert` — التصنيف: **Utility** — اللغة: **Arabic**
   - النص:
     ```
     مرحباً {{1}}، وصلك إشعار تحويل جديد في ZAll بمبلغ {{2}} من {{3}}. حالة البيانات: {{4}}. افتح التطبيق — قسم «التحويلات» — لعرض صورة الإشعار وتأكيده.
     ```
   - أمثلة القيم: `{{1}}=أحمد` ،`{{2}}=150,000` ،`{{3}}=محمد` ،`{{4}}=مطابقة لبيانات حسابك`
2. انتظر حالة **Approved** (دقائق عادة). اسم القالب الافتراضي في الكود هو
   `new_transfer_alert` واللغة `ar` — لتغييرهما أضف السرّين
   `WHATSAPP_TEMPLATE_NAME` و`WHATSAPP_TEMPLATE_LANG` (مثل `en_US`).
3. نقاط مهمة:
   - **التوكن المؤقت** من صفحة API Setup ينتهي بعد 24 ساعة — للتشغيل الدائم
     أنشئ System User Token دائم وحدّث سر `WHATSAPP_ACCESS_TOKEN`.
   - مع أرقام Meta التجريبية، كل رقم مستلم يجب إضافته في Dashboard ←
     WhatsApp ← API Setup (خطوة 3) وإلا تُرفض الرسائل بصمت.
   - اختبار سريع: راسل رقمك التجاري مرة من هاتفك لفتح نافذة الـ 24 ساعة،
     ثم جرّب رفع إشعار — النصي سيمر فوراً حتى قبل اعتماد القالب.
   - استجابة الدالة تُرجع `whatsapp: sent_text | sent_template | send_failed`
     مع مقتطف خطأ Meta (`text_error`/`template_error`) للتشخيص.

## 9) إشعارات الهاتف عند إغلاق التطبيق

- داخل التطبيق: إشعار فوري عند زيادة عدّاد الوارد.
- خارج التطبيق: `TransferPollWorker` (WorkManager كل ~15 دقيقة) يفحص
  التحويلات الواردة وينشر إشعاراً في شريط الهاتف مع العدّاد عند الزيادة.
  يعمل حتى بعد إغلاق التطبيق من الأخيرة (غير Force Stop) بشرط وجود شبكة.
- الدفع الفوري الحقيقي أثناء قتل التطبيق يحتاج **FCM**: أنشئ مشروع Firebase،
  ضع `google-services.json` في `android/app/` وأخبرني لأضيف إعداد FCM
  (المعمارية جاهزة: الدالة + Worker يعملان كبديل فوري حتى ذلك الحين).
