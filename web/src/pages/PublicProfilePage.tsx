import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from 'react';
import QRCode from 'qrcode';
import type {
  GalleryItem,
  PublicBankDetails,
  PublicProfile,
  UserFile,
} from '../types';
import {
  getFiles,
  getGallery,
  getPublicBank,
  getPublicProfile,
  getTempBank,
  incrementView,
  profileUrl,
  publicBaseUrl,
} from '../supabaseApi';
import {
  AtSignIcon, BankIcon, CardIcon, CheckIcon, CodeIcon, CopyIcon, DownloadIcon,
  EditIcon, FacebookIcon, FileIcon, GlobeIcon, ImageIcon, InstagramIcon,
  LinkedInIcon, MailIcon, MapPinIcon, NfcIcon, PhoneIcon, QrIcon, ShareIcon,
  TelegramIcon, UserIcon, WhatsAppIcon, XIcon,
} from '../icons';

function whatsappUrl(raw: string): string {
  const digits = raw.replace(/[^\d]/g, '').replace(/^00/, '');
  return `https://wa.me/${digits}`;
}

function socialUrl(kind: string, handle: string): string {
  const v = handle.trim();
  if (/^https?:\/\//i.test(v)) return v;
  const u = v.replace(/^@/, '');
  switch (kind) {
    case 'instagram': return `https://instagram.com/${u}`;
    case 'x': return `https://x.com/${u}`;
    case 'linkedin': return `https://linkedin.com/in/${u}`;
    case 'facebook': return `https://facebook.com/${u}`;
    case 'telegram': return `https://t.me/${u}`;
    default: return v;
  }
}

function formatSize(bytes: number | null): string {
  if (!bytes) return '';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function CopyableValue({ value }: { value: string }) {
  const [done, setDone] = useState(false);
  return (
    <span className="bank-val">
      <span>{value}</span>
      <button
        type="button"
        className={`copy-btn${done ? ' done' : ''}`}
        aria-label="نسخ"
        title="نسخ القيمة"
        onClick={() => {
          void navigator.clipboard?.writeText(value).then(() => {
            setDone(true);
            setTimeout(() => setDone(false), 1600);
          }).catch(() => undefined);
        }}
      >
        {done ? <CheckIcon size={16} /> : <CopyIcon size={16} />}
      </button>
    </span>
  );
}

function fileKindClass(name: string): string {
  const ext = (name.split('.').pop() || '').toLowerCase();
  if (ext === 'pdf') return 'pdf';
  if (['jpg', 'jpeg', 'png', 'gif', 'webp', 'heic', 'heif', 'avif', 'svg'].includes(ext)) return 'img';
  if (['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'rtf', 'odt', 'ods', 'csv'].includes(ext)) return 'doc';
  return 'gen';
}

const rise = (d: string) => ({ '--d': d }) as CSSProperties ;

export default function PublicProfilePage({ username }: { username: string }) {
  const [profile, setProfile] = useState<PublicProfile | null>(null);
  const [gallery, setGallery] = useState<GalleryItem[]>([]);
  const [files, setFiles] = useState<UserFile[]>([]);
  const [bank, setBank] = useState<PublicBankDetails | null>(null);
  const [bankViaTemp, setBankViaTemp] = useState(false);
  const [qrDataUrl, setQrDataUrl] = useState('');
  const [notFound, setNotFound] = useState(false);
  const counted = useRef(false);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const p = await getPublicProfile(username);
        if (cancelled) return;
        if (!p) {
          setNotFound(true);
          return;
        }
        setProfile(p);

        // Count exactly one view per mount (StrictMode double-invoke safe).
        if (!counted.current) {
          counted.current = true;
          void incrementView(username);
        }

        const [g, f] = await Promise.all([
          getGallery(p.id).catch(() => [] as GalleryItem[]),
          getFiles(p.id).catch(() => [] as UserFile[]),
        ]);
        if (!cancelled) {
          setGallery(g);
          setFiles(f);
        }

        // Bank reveal paths — server decides; UI just renders what RPC allows.
        const token = new URLSearchParams(window.location.search).get('t');
        if (token) {
          const tb = await getTempBank(token).catch(() => null);
          if (!cancelled && tb) {
            setBank(tb);
            setBankViaTemp(true);
          }
        } else if (p.bank_reveal_mode === 'public') {
          const pb = await getPublicBank(username).catch(() => null);
          if (!cancelled && pb) setBank(pb);
        }

        // QR of the clean public URL (never includes the temp token).
        const qr = await QRCode.toDataURL(profileUrl(username), {
          width: 360,
          margin: 1,
        }).catch(() => '');
        if (!cancelled) setQrDataUrl(qr);
      } catch {
        if (!cancelled) setNotFound(true);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [username]);

  if (notFound) {
    return (
      <div className="wrap">
        <div className="error-box">
          <div className="err-ic"><NfcIcon size={46} /></div>
          <h2>لم نجد هذا البروفايل</h2>
          <p>
            الرابط <span className="dir-ltr">/u/{username}</span> غير موجود أو
            تمت إزالته. تأكد من كتابة اسم المستخدم كما هو في الرابط.
          </p>
          <a className="btn" href={`${publicBaseUrl}/`}>
            ZAll — الصفحة الرئيسية
          </a>
        </div>
      </div>
    );
  }

  if (!profile) {
    return (
      <div className="wrap">
        <div className="center-note">
          <div className="spinner" />
          جارٍ تحميل البروفايل…
        </div>
      </div>
    );
  }

  const socials: { label: string; url: string; icon: ReactNode }[] = [];
  if (profile.instagram) socials.push({ label: 'Instagram', url: socialUrl('instagram', profile.instagram), icon: <InstagramIcon size={26} /> });
  if (profile.x_handle) socials.push({ label: 'X', url: socialUrl('x', profile.x_handle), icon: <XIcon size={19} /> });
  if (profile.linkedin) socials.push({ label: 'LinkedIn', url: socialUrl('linkedin', profile.linkedin), icon: <LinkedInIcon size={26} /> });
  if (profile.facebook) socials.push({ label: 'Facebook', url: socialUrl('facebook', profile.facebook), icon: <FacebookIcon size={26} /> });
  if (profile.telegram) socials.push({ label: 'Telegram', url: socialUrl('telegram', profile.telegram), icon: <TelegramIcon size={26} /> });
  if (profile.website) socials.push({ label: 'الموقع', url: socialUrl('site', profile.website), icon: <GlobeIcon size={21} /> });
  if (profile.public_email) socials.push({ label: 'البريد', url: `mailto:${profile.public_email}`, icon: <MailIcon size={21} /> });

  return (
    <div className="wrap profile-card">
      <div
        className={`cover pop${profile.cover_url ? ' has-image' : ''}`}
        style={profile.cover_url ? { backgroundImage: `url(${profile.cover_url})` } : undefined}
      />
      <div className="avatar-ring pop" style={rise('90ms')}>
        {profile.avatar_url ? (
          <img className="avatar" src={profile.avatar_url} alt={profile.display_name} />
        ) : (
          <div className="avatar">
            {(profile.display_name || '?').trim().charAt(0) || '?'}
          </div>
        )}
      </div>

      <div className="profile-head rise" style={rise('170ms')}>
        <h1>{profile.display_name || profile.username}</h1>
        <div className="username">
          <AtSignIcon size={17} />
          {profile.username}
        </div>
        {profile.bio && <p className="bio">{profile.bio}</p>}
      </div>

      {(profile.whatsapp || profile.phone || profile.location_url || profile.location_label) && (
        <section className="section rise" style={rise('230ms')}>
          <h2 className="sec-title"><span className="sec-ic"><ShareIcon size={20} /></span>تواصل معي</h2>
          <div className="action-grid">
            {profile.whatsapp && (
              <a className="action-btn whatsapp" href={whatsappUrl(profile.whatsapp)} target="_blank" rel="noreferrer">
                <span className="ab-main"><WhatsAppIcon size={24} />واتساب</span>
                <span className="ab-sub">{profile.whatsapp}</span>
              </a>
            )}
            {profile.phone && (
              <a className="action-btn phone" href={`tel:${profile.phone.replace(/\s/g, '')}`}>
                <span className="ab-main"><PhoneIcon size={22} />اتصال</span>
                <span className="ab-sub">{profile.phone}</span>
              </a>
            )}
            {profile.location_url ? (
              <a className="action-btn maps" href={profile.location_url} target="_blank" rel="noreferrer">
                <span className="ab-main"><MapPinIcon size={22} />الموقع على الخريطة</span>
                {profile.location_label && <span className="ab-sub">{profile.location_label}</span>}
              </a>
            ) : profile.location_label ? (
              <span className="action-btn maps">
                <span className="ab-main"><MapPinIcon size={22} />العنوان</span>
                <span className="ab-sub">{profile.location_label}</span>
              </span>
            ) : null}
            {profile.public_email && (
              <a className="action-btn mail" href={`mailto:${profile.public_email}`}>
                <span className="ab-main"><MailIcon size={22} />بريد إلكتروني</span>
                <span className="ab-sub">{profile.public_email}</span>
              </a>
            )}
          </div>
        </section>
      )}

      {socials.length > 0 && (
        <section className="section rise" style={rise('300ms')}>
          <h2 className="sec-title"><span className="sec-ic"><AtSignIcon size={20} /></span>حساباتي</h2>
          <div className="social-row">
            {socials.map((s) => (
              <a key={s.label} className="social-chip" href={s.url} target="_blank" rel="noreferrer">
                <span className="soc-dot">{s.icon}</span>
                {s.label}
              </a>
            ))}
          </div>
        </section>
      )}

      {gallery.length > 0 && (
        <section className="section rise" style={rise('370ms')}>
          <h2 className="sec-title"><span className="sec-ic teal"><ImageIcon size={20} /></span>معرض الصور</h2>
          <div className="gallery-grid">
            {gallery.map((g, i) => (
              <a key={g.id} className="rise" style={rise(`${Math.min(i * 70, 420)}ms`)} href={g.image_url} target="_blank" rel="noreferrer">
                <img src={g.image_url} alt={g.caption || 'صورة'} loading="lazy" />
              </a>
            ))}
          </div>
        </section>
      )}

      {files.length > 0 && (
        <section className="section rise" style={rise('430ms')}>
          <h2 className="sec-title"><span className="sec-ic"><FileIcon size={20} /></span>الملفات</h2>
          {files.map((f) => (
            <div className="file-row" key={f.id}>
              <div className="file-main">
                <span className={`file-ic ${fileKindClass(f.file_name)}`}><FileIcon size={22} /></span>
                <div>
                  <div className="fname">{f.file_name}</div>
                  <div className="fsize">{formatSize(f.size_bytes)}</div>
                </div>
              </div>
              <a className="btn" href={f.file_url} target="_blank" rel="noreferrer">
                <DownloadIcon size={18} />فتح / تحميل
              </a>
            </div>
          ))}
        </section>
      )}

      {bank && (
        <section className="section rise" style={rise('490ms')}>
          <h2 className="sec-title"><span className="sec-ic amber"><BankIcon size={20} /></span>بيانات التحويل البنكي</h2>
          {bankViaTemp && (
            <div className="notice" style={{ marginTop: 0, marginBottom: 12 }}>
              هذه البيانات ظهرت لك عبر رابط مؤقت شاركه صاحب البروفايل معك.
              صلاحية الرابط محدودة.
            </div>
          )}
          <table className="bank-table">
            <tbody>
              {bank.bank_name && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><BankIcon size={18} /></span>البنك</span></td><td>{bank.bank_name}</td></tr>}
              {bank.account_holder && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><UserIcon size={18} /></span>اسم الحساب</span></td><td>{bank.account_holder}</td></tr>}
              {bank.account_number && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><CardIcon size={18} /></span>رقم الحساب</span></td><td><CopyableValue value={bank.account_number} /></td></tr>}
              {bank.iban && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><CodeIcon size={18} /></span>IBAN</span></td><td><CopyableValue value={bank.iban} /></td></tr>}
              {bank.swift_code && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><CodeIcon size={18} /></span>SWIFT / BIC</span></td><td><CopyableValue value={bank.swift_code} /></td></tr>}
              {bank.notes && <tr className="bank-row"><td><span className="bank-label"><span className="b-ic"><EditIcon size={18} /></span>ملاحظات</span></td><td>{bank.notes}</td></tr>}
            </tbody>
          </table>
        </section>
      )}

      {qrDataUrl && (
        <section className="section qr-box rise" style={rise('550ms')}>
          <h2 className="sec-title" style={{ justifyContent: 'center' }}><span className="sec-ic"><QrIcon size={20} /></span>امسح للمشاركة السريعة</h2>
          <div className="qr-img-wrap"><img className="qr-img" src={qrDataUrl} alt="QR Code لهذا البروفايل" /></div>
          <div className="url">{profileUrl(profile.username)}</div>
          <div className="qr-actions">
            <button type="button" className="btn" onClick={() => void navigator.clipboard?.writeText(profileUrl(profile.username)).catch(() => undefined)}>
              <CopyIcon size={18} />نسخ الرابط
            </button>
            <button type="button" className="btn secondary" onClick={() => {
              const url = profileUrl(profile.username);
              if (navigator.share) {
                void navigator.share({ title: profile.display_name || profile.username, url }).catch(() => undefined);
              } else {
                void navigator.clipboard?.writeText(url).catch(() => undefined);
              }
            }}>
              <ShareIcon size={18} />مشاركة
            </button>
          </div>
          <p style={{ color: 'var(--ink-soft)' }}>
            على iPhone: NFC هاتف-لهاتف غير متاح، لكن QR هذا يعمل دائماً.
          </p>
        </section>
      )}

      <p className="center-note" style={{ paddingTop: 8 }}>
        ZAll — بروفايل رقمي بـ NFC
      </p>
    </div>
  );
}
