import type { CSSProperties } from 'react';
import { publicBaseUrl } from '../supabaseApi';
import {
  EyeIcon,
  FileIcon,
  MapPinIcon,
  NfcIcon,
  PhoneIcon,
  QrIcon,
  ReceiptIcon,
  ShareIcon,
  SparklesIcon,
  WhatsAppIcon,
} from '../icons';
import { PROVIDERS } from '../providers';

const rise = (d: string) => ({ '--d': d }) as CSSProperties;

export default function HomePage() {
  const withBase = (p: string) => `${publicBaseUrl}${p.startsWith('/') ? p : `/${p}`}`;

  return (
    <div className="wrap">
      <header className="topbar rise">
        <span className="brand">
          <span className="brand-mark"><NfcIcon size={21} /></span>
          ZAll
        </span>
        <span>
          <a href={withBase('/edit')}>تعديل البروفايل</a>
        </span>
      </header>

      <section className="hero">
        <div className="hero-chips" aria-hidden="true">
          <span className="float-chip c1"><NfcIcon size={28} /></span>
          <span className="float-chip c2"><QrIcon size={28} /></span>
          <span className="float-chip c3"><ShareIcon size={24} /></span>
        </div>
        <span className="logo-badge pop">
          <SparklesIcon size={19} />
          ZAll — NFC
        </span>
        <h1 className="rise" style={rise('80ms')}>
          بروفايلك الرقمي…
          <br />
          <span className="grad-text">في لمسة واحدة</span>
        </h1>
        <p className="lead rise" style={rise('180ms')}>
          اكتب رابط بروفايلك على ملصق NFC أو اعرضه كـ QR. أي شخص يلمس الهاتف
          أو يمسح الكود تُفتح صفحته العامة فوراً في المتصفح — حتى لو لم يكن
          لديه التطبيق. الصور والملفات والحساب البنكي تُخزَّن بأمان في السحابة،
          والشريحة نفسها تحمل الرابط فقط.
        </p>
        <div className="cta-row rise" style={rise('280ms')}>
          <a className="btn" href={withBase('/edit')}>
            <NfcIcon size={20} />
            أنشئ رابطك وعبّئ بياناتك
          </a>
          <a className="btn secondary" href={withBase('/u/demo_user')}>
            <EyeIcon size={20} />
            جرّب مثالاً حياً
          </a>
        </div>
        <div className="cta-row rise" style={rise('360ms')} aria-hidden="true">
          <span className="social-chip"><span className="soc-dot"><WhatsAppIcon size={24} /></span>واتساب</span>
          <span className="social-chip"><span className="soc-dot"><PhoneIcon size={20} /></span>اتصال</span>
          <span className="social-chip"><span className="soc-dot"><MapPinIcon size={20} /></span>الموقع</span>
          <span className="social-chip"><span className="soc-dot" style={{ color: '#d97706' }}><ReceiptIcon size={20} /></span>إشعارات تحويل</span>
          <span className="social-chip"><span className="soc-dot" style={{ color: 'var(--accent)' }}><FileIcon size={20} /></span>ملفات</span>
        </div>
      </section>

      <div className="marquee-title rise" style={rise('400ms')}>
        كل البنوك السودانية والمحافظ الإلكترونية جاهزة في بروفايلك
      </div>
      <div className="marquee-wrap rise" style={rise('460ms')} aria-hidden="true">
        <div className="marquee-track">
          {[...PROVIDERS, ...PROVIDERS].map((p, i) => (
            <span key={i} className="mq-item">
              <span className="mono-tile" style={{ '--tone': p.color } as CSSProperties}>{p.initials}</span>
              {p.nameAr}
            </span>
          ))}
        </div>
      </div>

      <section className="steps">
        <div className="step s1 rise" style={rise('120ms')}>
          <div className="step-ic"><SparklesIcon size={24} /></div>
          <strong>عبّئ بياناتك</strong>
          <p>من التطبيق أو من صفحة الويب: الاسم، الصور، السوشيال، واتساب، الموقع، والملفات — مع مفاتيح خصوصية لكل حقل.</p>
        </div>
        <div className="step s2 rise" style={rise('220ms')}>
          <div className="step-ic"><NfcIcon size={24} /></div>
          <strong>برمج الشريحة أو شارك QR</strong>
          <p>اكتب رابطك على ملصق NTAG، أو فعّل البث (HCE) هاتف-لهاتف على أندرويد، أو اعرض QR.</p>
        </div>
        <div className="step s3 rise" style={rise('320ms')}>
          <div className="step-ic"><EyeIcon size={24} /></div>
          <strong>الطرف الآخر يرى بروفايلك</strong>
          <p>تُفتح <span className="dir-ltr">/u/username</span> في متصفحه مباشرة. بيانات البنك لا تظهر إلا بإعدادك: مخفية، أو برابط مؤقت، أو عامة.</p>
        </div>
      </section>

      <div className="notice rise" style={rise('420ms')}>
        ملاحظة لـ iPhone: بثّ NFC هاتف-لهاتف على iOS غير متاح لتطبيقات الطرف
        الثالث، لكن قراءة ملصقات NFC تعمل وQR يعمل دائماً — لهذا ستجد زر QR
        داخل كل بروفايل.
      </div>
    </div>
  );
}
