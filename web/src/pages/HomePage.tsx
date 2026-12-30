import { publicBaseUrl } from '../supabaseApi';

export default function HomePage() {
  const withBase = (p: string) => `${publicBaseUrl}${p.startsWith('/') ? p : `/${p}`}`;

  return (
    <div className="wrap">
      <header className="topbar">
        <span className="brand">ZAll</span>
        <span>
          <a href={withBase('/edit')}>تعديل البروفايل</a>
        </span>
      </header>

      <section className="hero">
        <span className="logo-badge">ZAll — NFC</span>
        <h1>بروفايلك الرقمي… في لمسة واحدة</h1>
        <p className="lead">
          اكتب رابط بروفايلك على ملصق NFC أو اعرضه كـ QR. أي شخص يلمس الهاتف
          أو يمسح الكود تُفتح صفحته العامة فوراً في المتصفح — حتى لو لم يكن
          لديه التطبيق. الصور والملفات والحساب البنكي تُخزَّن بأمان في السحابة،
          والشريحة نفسها تحمل الرابط فقط.
        </p>
        <div className="cta-row">
          <a className="btn" href={withBase('/edit')}>
            أنشئ رابطك وعبّئ بياناتك
          </a>
          <a className="btn secondary" href={withBase('/u/demo_user')}>
            جرّب مثالاً حياً
          </a>
        </div>
      </section>

      <section className="steps">
        <div className="step">
          <div className="num">1</div>
          <strong>عبّئ بياناتك</strong>
          <p>من التطبيق أو من صفحة الويب: الاسم، الصور، السوشيال، واتساب، الموقع، والملفات — مع مفاتيح خصوصية لكل حقل.</p>
        </div>
        <div className="step">
          <div className="num">2</div>
          <strong>برمج الشريحة أو شارك QR</strong>
          <p>اكتب رابطك على ملصق NTAG، أو فعّل البث (HCE) هاتف-لهاتف على أندرويد، أو اعرض QR.</p>
        </div>
        <div className="step">
          <div className="num">3</div>
          <strong>الطرف الآخر يرى بروفايلك</strong>
          <p>تُفتح <span className="dir-ltr">/u/username</span> في متصفحه مباشرة. بيانات البنك لا تظهر إلا بإعدادك: مخفية، أو برابط مؤقت، أو عامة.</p>
        </div>
      </section>

      <div className="notice">
        ملاحظة لـ iPhone: بثّ NFC هاتف-لهاتف على iOS غير متاح لتطبيقات الطرف
        الثالث، لكن قراءة ملصقات NFC تعمل وQR يعمل دائماً — لهذا ستجد زر QR
        داخل كل بروفايل.
      </div>
    </div>
  );
}
