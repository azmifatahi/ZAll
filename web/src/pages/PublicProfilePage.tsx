import { useEffect, useRef, useState } from 'react';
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
    return <div className="wrap"><p className="center-note">جارٍ تحميل البروفايل…</p></div>;
  }

  const socials: { label: string; url: string }[] = [];
  if (profile.instagram) socials.push({ label: 'Instagram', url: socialUrl('instagram', profile.instagram) });
  if (profile.x_handle) socials.push({ label: 'X', url: socialUrl('x', profile.x_handle) });
  if (profile.linkedin) socials.push({ label: 'LinkedIn', url: socialUrl('linkedin', profile.linkedin) });
  if (profile.facebook) socials.push({ label: 'Facebook', url: socialUrl('facebook', profile.facebook) });
  if (profile.telegram) socials.push({ label: 'Telegram', url: socialUrl('telegram', profile.telegram) });
  if (profile.website) socials.push({ label: 'الموقع', url: socialUrl('site', profile.website) });
  if (profile.public_email) socials.push({ label: 'البريد', url: `mailto:${profile.public_email}` });

  return (
    <div className="wrap profile-card">
      <div
        className="cover"
        style={profile.cover_url ? { backgroundImage: `url(${profile.cover_url})` } : undefined}
      />
      {profile.avatar_url ? (
        <img className="avatar" src={profile.avatar_url} alt={profile.display_name} />
      ) : (
        <div className="avatar" style={{ display: 'grid', placeItems: 'center', fontSize: '2.4rem', fontWeight: 800, color: '#64748b' }}>
          {(profile.display_name || '?').trim().charAt(0) || '?'}
        </div>
      )}

      <div className="profile-head">
        <h1>{profile.display_name || profile.username}</h1>
        <div className="username">@{profile.username}</div>
        {profile.bio && <p className="bio">{profile.bio}</p>}
      </div>

      {(profile.whatsapp || profile.phone || profile.location_url || profile.location_label) && (
        <section className="section">
          <h2>تواصل معي</h2>
          <div className="action-grid">
            {profile.whatsapp && (
              <a className="action-btn whatsapp" href={whatsappUrl(profile.whatsapp)} target="_blank" rel="noreferrer">
                واتساب
              </a>
            )}
            {profile.phone && (
              <a className="action-btn phone" href={`tel:${profile.phone.replace(/\s/g, '')}`}>
                اتصال
              </a>
            )}
            {profile.location_url ? (
              <a className="action-btn maps" href={profile.location_url} target="_blank" rel="noreferrer">
                الموقع على الخريطة
              </a>
            ) : profile.location_label ? (
              <span className="action-btn maps">{profile.location_label}</span>
            ) : null}
            {profile.public_email && (
              <a className="action-btn mail" href={`mailto:${profile.public_email}`}>
                بريد إلكتروني
              </a>
            )}
          </div>
          {profile.location_label && profile.location_url && (
            <p style={{ color: '#475569', margin: '10px 0 0' }}>{profile.location_label}</p>
          )}
        </section>
      )}

      {socials.length > 0 && (
        <section className="section">
          <h2>حساباتي</h2>
          <div className="social-row">
            {socials.map((s) => (
              <a key={s.label} className="social-chip" href={s.url} target="_blank" rel="noreferrer">
                {s.label}
              </a>
            ))}
          </div>
        </section>
      )}

      {gallery.length > 0 && (
        <section className="section">
          <h2>معرض الصور</h2>
          <div className="gallery-grid">
            {gallery.map((g) => (
              <a key={g.id} href={g.image_url} target="_blank" rel="noreferrer">
                <img src={g.image_url} alt={g.caption || 'صورة'} loading="lazy" />
              </a>
            ))}
          </div>
        </section>
      )}

      {files.length > 0 && (
        <section className="section">
          <h2>الملفات</h2>
          {files.map((f) => (
            <div className="file-row" key={f.id}>
              <div>
                <div className="fname">{f.file_name}</div>
                <div className="fsize">{formatSize(f.size_bytes)}</div>
              </div>
              <a className="btn" href={f.file_url} target="_blank" rel="noreferrer">
                فتح / تحميل
              </a>
            </div>
          ))}
        </section>
      )}

      {bank && (
        <section className="section">
          <h2>بيانات التحويل البنكي</h2>
          {bankViaTemp && (
            <div className="notice" style={{ marginTop: 0, marginBottom: 12 }}>
              هذه البيانات ظهرت لك عبر رابط مؤقت شاركه صاحب البروفايل معك.
              صلاحية الرابط محدودة.
            </div>
          )}
          <table className="bank-table">
            <tbody>
              {bank.bank_name && <tr><td>البنك</td><td>{bank.bank_name}</td></tr>}
              {bank.account_holder && <tr><td>اسم الحساب</td><td>{bank.account_holder}</td></tr>}
              {bank.account_number && <tr><td>رقم الحساب</td><td>{bank.account_number}</td></tr>}
              {bank.iban && <tr><td>IBAN</td><td>{bank.iban}</td></tr>}
              {bank.swift_code && <tr><td>SWIFT</td><td>{bank.swift_code}</td></tr>}
              {bank.notes && <tr><td>ملاحظات</td><td>{bank.notes}</td></tr>}
            </tbody>
          </table>
        </section>
      )}

      {qrDataUrl && (
        <section className="section qr-box">
          <h2>امسح للمشاركة السريعة</h2>
          <img src={qrDataUrl} alt="QR Code لهذا البروفايل" />
          <div className="url">{profileUrl(profile.username)}</div>
          <p style={{ color: '#475569' }}>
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
