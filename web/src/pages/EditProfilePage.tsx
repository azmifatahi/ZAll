import { useEffect, useState, type CSSProperties } from 'react';
import QRCode from 'qrcode';
import type { BankDetails, Profile, Session, ShareMode, TransferReceipt } from '../types';
import {
  addFileRecord,
  addGalleryItem,
  buildGoogleSignInUrl,
  createTempShare,
  exchangePkceCode,
  getMyBank,
  getMyModes,
  getMyProfile,
  loadSession,
  profileUrl,
  publicBaseUrl,
  saveSession,
  signIn,
  signUp,
  uploadToStorage,
  upsertBank,
  upsertModes,
  upsertProfile,
  usernameAvailable,
  getMyTransfers,
  markTransferSeen,
  deleteMyTransfer,
} from '../supabaseApi';
import {
  AtSignIcon, BankIcon, BriefcaseIcon, CardIcon, CheckIcon, CodeIcon, EditIcon,
  EyeIcon, FacebookIcon, FileIcon, GlobeIcon, ImageIcon, InstagramIcon, LinkIcon,
  LinkedInIcon, LockIcon, MailIcon, MapPinIcon, PhoneIcon, QrIcon, ShareIcon,
  ReceiptIcon, TelegramIcon, UserIcon, WalletIcon, WhatsAppIcon, XIcon,
} from '../icons';
import {
  CUSTOM_PROVIDER_ID,
  findProvider,
  providerDisplay,
  providersOfKind,
  type ProviderKind,
} from '../providers';
import ProviderTile from '../ProviderTile';

/**
 * "Web profile builder" — the data-entry link.
 * This page IS the filled-form link: share /edit with any user and they can
 * create an account and fill everything (profile, bank, privacy toggles,
 * modes, photos, files) without installing the Android app.
 */

const emptyProfile = (userId: string): Profile => ({
  id: userId,
  username: '',
  display_name: '',
  bio: '',
  avatar_url: null,
  cover_url: null,
  whatsapp: null,
  phone: null,
  public_email: null,
  location_label: null,
  location_url: null,
  instagram: null,
  x_handle: null,
  linkedin: null,
  facebook: null,
  telegram: null,
  website: null,
  show_phone: true,
  show_whatsapp: true,
  show_location: true,
  show_socials: true,
  show_gallery: true,
  show_files: true,
  bank_reveal_mode: 'hidden',
  active_mode_slug: 'personal',
  view_count: 0,
});

const emptyBank = (userId: string): BankDetails => ({
  user_id: userId,
  kind: 'bank',
  provider: null,
  bank_name: null,
  account_holder: null,
  account_number: null,
  iban: null,
  swift_code: null,
  notes: null,
});

const nullIfEmpty = (v: string): string | null => (v.trim() ? v.trim() : null);

function Toggle({
  label,
  desc,
  checked,
  onChange,
}: {
  label: string;
  desc?: string;
  checked: boolean;
  onChange: (v: boolean) => void;
}) {
  return (
    <div className="toggle-row">
      <div>
        <div className="t-label"><span className="lbl-ic"><EyeIcon size={18} /></span>{label}</div>
        {desc && <div className="t-desc">{desc}</div>}
      </div>
      <label className="switch">
        <input type="checkbox" checked={checked} onChange={(e) => onChange(e.target.checked)} />
        <span className="slider" />
      </label>
    </div>
  );
}

export default function EditProfilePage() {
  const [session, setSession] = useState<Session | null>(null);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [authBusy, setAuthBusy] = useState(false);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [bank, setBank] = useState<BankDetails | null>(null);
  const [bankKind, setBankKind] = useState<ProviderKind>('bank');
  const [providerId, setProviderId] = useState<string>(CUSTOM_PROVIDER_ID);
  const [customProvider, setCustomProvider] = useState('');
  const [transfers, setTransfers] = useState<TransferReceipt[]>([]);
  const [modes, setModes] = useState<ShareMode[]>([]);
  const [qr, setQr] = useState('');
  const [tempLink, setTempLink] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  // ---- auth ---------------------------------------------------------------
  useEffect(() => {
    // Return from Google OAuth (PKCE): /edit?code=...
    const params = new URLSearchParams(window.location.search);
    const code = params.get('code');
    const verifier = sessionStorage.getItem('zall_oauth_verifier');
    if (code && verifier) {
      sessionStorage.removeItem('zall_oauth_verifier');
      window.history.replaceState({}, '', window.location.pathname);
      void exchangePkceCode(code, verifier)
        .then((s) => enter(s))
        .catch((e) => setErr(`فشل إكمال تسجيل الدخول بجوجل: ${(e as Error).message}`));
      return;
    }
    const s = loadSession();
    if (s) void enter(s);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function enter(s: Session) {
    setSession(s);
    setErr('');
    try {
      const [p, b, m] = await Promise.all([getMyProfile(s), getMyBank(s), getMyModes(s)]);
      setProfile(p ?? emptyProfile(s.user_id));
      const bk = b ?? emptyBank(s.user_id);
      setBank(bk);
      const initialKind: ProviderKind = bk.kind === 'wallet' ? 'wallet' : 'bank';
      setBankKind(initialKind);
      const foundProvider = findProvider(initialKind, bk.provider || bk.bank_name);
      if (foundProvider) {
        setProviderId(foundProvider.id);
        setCustomProvider('');
      } else if (bk.provider || bk.bank_name) {
        setProviderId(CUSTOM_PROVIDER_ID);
        setCustomProvider(bk.provider || bk.bank_name || '');
      }
      void getMyTransfers(s).then(setTransfers).catch(() => undefined);
      setModes(m);
      if (p?.username) {
        const q = await QRCode.toDataURL(profileUrl(p.username), { width: 320, margin: 1 }).catch(() => '');
        setQr(q);
      }
    } catch (e) {
      setErr(`تعذر تحميل بياناتك: ${(e as Error).message}`);
    }
  }

  async function doAuth(mode: 'in' | 'up') {
    setAuthBusy(true);
    setErr('');
    setMsg('');
    try {
      const s = mode === 'in' ? await signIn(email, password) : await signUp(email, password);
      await enter(s);
    } catch (e) {
      setErr((e as Error).message);
    } finally {
      setAuthBusy(false);
    }
  }

  function logout() {
    saveSession(null);
    setSession(null);
    setProfile(null);
    setBank(null);
    setTransfers([]);
  }

  // ---- helpers -------------------------------------------------------------
  const set = (patch: Partial<Profile>) =>
    setProfile((p) => (p ? { ...p, ...patch } : p));
  const setBankField = (patch: Partial<BankDetails>) =>
    setBank((b) => (b ? { ...b, ...patch } : b));
  const kindProviders = providersOfKind(bankKind);
  const selectedProvider = kindProviders.find((p) => p.id === providerId);
  const providerName = providerId === CUSTOM_PROVIDER_ID ? customProvider.trim() : (selectedProvider?.nameAr ?? '');
  const providerPreview = providerDisplay(bankKind, providerName || undefined);

  function switchKind(k: ProviderKind) {
    setBankKind(k);
    setProviderId(CUSTOM_PROVIDER_ID);
    setCustomProvider('');
    if (k === 'wallet') setBankField({ iban: null, swift_code: null });
  }

  async function refreshTransfers() {
    if (!session) return;
    const rows = await getMyTransfers(session).catch(() => []);
    setTransfers(rows);
  }

  async function actOnTransfer(t: TransferReceipt, act: 'seen' | 'delete') {
    if (!session) return;
    try {
      if (act === 'seen') {
        await markTransferSeen(session, t.id);
        setTransfers((rows) => rows.map((r) => (r.id === t.id ? { ...r, seen: true } : r)));
      } else {
        await deleteMyTransfer(session, t.id);
        setTransfers((rows) => rows.filter((r) => r.id !== t.id));
      }
    } catch {
      // keep the list as-is on error
    }
  }


  async function checkUsername() {
    if (!profile?.username) return;
    setErr('');
    try {
      const ok = await usernameAvailable(profile.username);
      setMsg(
        ok
          ? `اسم المستخدم «${profile.username}» متاح.`
          : `اسم المستخدم «${profile.username}» محجوز لشخص آخر.`,
      );
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  async function uploadPhoto(kind: 'avatar_url' | 'cover_url', file: File | undefined) {
    if (!session || !file) return;
    try {
      const url = await uploadToStorage(session, 'avatars', file);
      set({ [kind]: url });
      setMsg('تم رفع الصورة — احفظ التعديلات لتثبيتها.');
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  async function uploadGallery(file: File | undefined) {
    if (!session || !file) return;
    try {
      const url = await uploadToStorage(session, 'gallery', file);
      await addGalleryItem(session, url);
      setMsg('أُضيفت الصورة إلى المعرض.');
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  async function uploadFile(file: File | undefined) {
    if (!session || !file) return;
    try {
      const url = await uploadToStorage(session, 'files', file);
      await addFileRecord(session, file.name, url, file.type, file.size);
      setMsg('تم رفع الملف.');
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  async function saveAll() {
    if (!session || !profile || !bank) return;
    setBusy(true);
    setErr('');
    setMsg('');
    try {
      const cleaned: Profile = {
        ...profile,
        whatsapp: nullIfEmpty(profile.whatsapp ?? ''),
        phone: nullIfEmpty(profile.phone ?? ''),
        public_email: nullIfEmpty(profile.public_email ?? ''),
        location_label: nullIfEmpty(profile.location_label ?? ''),
        location_url: nullIfEmpty(profile.location_url ?? ''),
        instagram: nullIfEmpty(profile.instagram ?? ''),
        x_handle: nullIfEmpty(profile.x_handle ?? ''),
        linkedin: nullIfEmpty(profile.linkedin ?? ''),
        facebook: nullIfEmpty(profile.facebook ?? ''),
        telegram: nullIfEmpty(profile.telegram ?? ''),
        website: nullIfEmpty(profile.website ?? ''),
      };
      await upsertProfile(session, cleaned);
      await upsertBank(session, {
        ...bank,
        kind: bankKind,
        provider: nullIfEmpty(providerName),
        bank_name: nullIfEmpty(providerName),
        account_holder: nullIfEmpty(bank.account_holder ?? ''),
        account_number: nullIfEmpty(bank.account_number ?? ''),
        iban: bankKind === 'wallet' ? null : nullIfEmpty(bank.iban ?? ''),
        swift_code: bankKind === 'wallet' ? null : nullIfEmpty(bank.swift_code ?? ''),
        notes: nullIfEmpty(bank.notes ?? ''),
      });
      if (modes.length) await upsertModes(session, modes);
      const q = await QRCode.toDataURL(profileUrl(cleaned.username), { width: 320, margin: 1 }).catch(() => '');
      setQr(q);
      setMsg('تم الحفظ بنجاح. رابطك: ' + profileUrl(cleaned.username));
    } catch (e) {
      setErr((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function makeTempLink() {
    if (!session) return;
    try {
      const token = await createTempShare(session, 10);
      const clean = profileUrl(profile?.username ?? '');
      setTempLink(`${clean}?t=${token}`);
      setMsg('تم إنشاء رابط مؤقت صالح 10 دقائق لعرض البيانات البنكية.');
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  // ---- render ---------------------------------------------------------------
  if (!session) {
    return (
      <div className="wrap">
        <header className="topbar">
          <span className="brand">ZAll</span>
          <a href={`${publicBaseUrl}/`}>الرئيسية</a>
        </header>
        <div className="form-card">
          <h2 className="sec-title"><span className="sec-ic"><LockIcon size={20} /></span>أنشئ حسابك أو سجل الدخول</h2>
          <p style={{ color: '#475569', lineHeight: 1.8 }}>
            هذه صفحة تعبئة بيانات البروفايل على الويب. بعد الدخول ستختار اسم
            المستخدم (يظهر في رابط NFC/QR) وتملأ كل الحقول.
          </p>
          <button
            type="button"
            className="btn"
            style={{ width: '100%', background: '#fff', color: '#1f2937', border: '2px solid #e5e7eb', marginBottom: 12 }}
            onClick={() => {
              setErr('');
              void buildGoogleSignInUrl()
                .then((url) => {
                  window.location.href = url;
                })
                .catch((e) => setErr((e as Error).message));
            }}
          >
            <span style={{ color: '#4285F4', fontWeight: 800 }}>G</span> الاستمرار مع Google
          </button>
          <p style={{ textAlign: 'center', color: '#64748b', margin: '0 0 14px' }}>أو تابع بالبريد الإلكتروني</p>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><MailIcon size={18} /></span>البريد الإلكتروني</label>
            <input type="email" dir="ltr" value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><LockIcon size={18} /></span>كلمة المرور</label>
            <input type="password" dir="ltr" value={password} onChange={(e) => setPassword(e.target.value)} />
          </div>
          {err && <div className="error-box">{err}</div>}
          <div className="cta-row" style={{ justifyContent: 'flex-start' }}>
            <button className="btn" disabled={authBusy || !email || !password} onClick={() => void doAuth('in')}>
              تسجيل الدخول
            </button>
            <button className="btn secondary" disabled={authBusy || !email || !password} onClick={() => void doAuth('up')}>
              إنشاء حساب جديد
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (!profile || !bank) {
    return (
      <div className="wrap">
        <p className="center-note">جارٍ تحميل بياناتك…</p>
        {err && <div className="error-box">{err}</div>}
      </div>
    );
  }

  return (
    <div className="wrap">
      <header className="topbar">
        <span className="brand">ZAll — تعديل البروفايل</span>
        <span>
          <a href={profile.username ? profileUrl(profile.username) : `${publicBaseUrl}/`} target="_blank" rel="noreferrer">
            معاينة عامة
          </a>{' '}
          · <a href="#" onClick={(e) => { e.preventDefault(); logout(); }}>خروج</a>
        </span>
      </header>

      {err && <div className="error-box">{err}</div>}
      {msg && <div className="ok-box">{msg}</div>}
      {tempLink && (
        <div className="ok-box">
          رابط البنك المؤقت:{' '}
          <a href={tempLink} target="_blank" rel="noreferrer" className="dir-ltr">{tempLink}</a>
        </div>
      )}

      {/* Identity */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><UserIcon size={20} /></span>البيانات الأساسية</h2>
        <div className="field">
          <label className="lbl-row"><span className="lbl-ic"><AtSignIcon size={18} /></span>اسم المستخدم <span className="hint">(أحرف إنجليزية صغيرة وأرقام و _ — min 3)</span></label>
          <input type="text" dir="ltr" value={profile.username} onChange={(e) => set({ username: e.target.value.toLowerCase() })} placeholder="e.g. azmi" />
          <button className="btn secondary" type="button" onClick={() => void checkUsername()} style={{ marginTop: 8, padding: '8px 18px' }}>
            تحقق من التوفر
          </button>
        </div>
        <div className="two-col">
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><UserIcon size={18} /></span>الاسم الظاهر</label>
            <input type="text" value={profile.display_name} onChange={(e) => set({ display_name: e.target.value })} />
          </div>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><MailIcon size={18} /></span>البريد العام (اختياري)</label>
            <input type="email" dir="ltr" value={profile.public_email ?? ''} onChange={(e) => set({ public_email: e.target.value })} />
          </div>
        </div>
        <div className="field">
          <label className="lbl-row"><span className="lbl-ic"><EditIcon size={18} /></span>النبذة</label>
          <textarea value={profile.bio} onChange={(e) => set({ bio: e.target.value })} />
        </div>
        <div className="two-col">
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><ImageIcon size={18} /></span>الصورة الشخصية</label>
            <input type="file" accept="image/*" onChange={(e) => void uploadPhoto('avatar_url', e.target.files?.[0])} />
          </div>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><ImageIcon size={18} /></span>صورة الغلاف</label>
            <input type="file" accept="image/*" onChange={(e) => void uploadPhoto('cover_url', e.target.files?.[0])} />
          </div>
        </div>
      </div>

      {/* Contact & socials */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><ShareIcon size={20} /></span>التواصل والسوشيال</h2>
        <div className="two-col">
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><WhatsAppIcon size={18} /></span>واتساب <span className="hint">(بصيغة دولية — سيظهر زر wa.me)</span></label>
            <input type="tel" dir="ltr" value={profile.whatsapp ?? ''} onChange={(e) => set({ whatsapp: e.target.value })} placeholder="2010xxxxxxxx" />
          </div>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><PhoneIcon size={18} /></span>رقم الهاتف</label>
            <input type="tel" dir="ltr" value={profile.phone ?? ''} onChange={(e) => set({ phone: e.target.value })} />
          </div>
        </div>
        <div className="two-col">
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><MapPinIcon size={18} /></span>العنوان (نص للعرض)</label>
            <input type="text" value={profile.location_label ?? ''} onChange={(e) => set({ location_label: e.target.value })} placeholder="المنزل — التجمع الخامس" />
          </div>
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic"><GlobeIcon size={18} /></span>رابط Google Maps</label>
            <input type="text" dir="ltr" value={profile.location_url ?? ''} onChange={(e) => set({ location_url: e.target.value })} />
          </div>
        </div>
        <div className="two-col">
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><InstagramIcon size={18} /></span>Instagram</label><input type="text" dir="ltr" value={profile.instagram ?? ''} onChange={(e) => set({ instagram: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><XIcon size={18} /></span>X (Twitter)</label><input type="text" dir="ltr" value={profile.x_handle ?? ''} onChange={(e) => set({ x_handle: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><LinkedInIcon size={18} /></span>LinkedIn</label><input type="text" dir="ltr" value={profile.linkedin ?? ''} onChange={(e) => set({ linkedin: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><FacebookIcon size={18} /></span>Facebook</label><input type="text" dir="ltr" value={profile.facebook ?? ''} onChange={(e) => set({ facebook: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><TelegramIcon size={18} /></span>Telegram</label><input type="text" dir="ltr" value={profile.telegram ?? ''} onChange={(e) => set({ telegram: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><GlobeIcon size={18} /></span>الموقع الشخصي</label><input type="text" dir="ltr" value={profile.website ?? ''} onChange={(e) => set({ website: e.target.value })} /></div>
        </div>
      </div>

      {/* Privacy toggles */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><EyeIcon size={20} /></span>مفاتيح الخصوصية</h2>
        <p style={{ color: '#475569', lineHeight: 1.8, marginTop: 0 }}>
          الحقول المطفأة لا تُرسل أصلاً للصفحة العامة (تُحجب على الخادم)،
          حتى لو حاول أحد قراءة قاعدة البيانات.
        </p>
        <Toggle label="رقم الهاتف" checked={profile.show_phone} onChange={(v) => set({ show_phone: v })} />
        <Toggle label="واتساب" checked={profile.show_whatsapp} onChange={(v) => set({ show_whatsapp: v })} />
        <Toggle label="الموقع" desc="النص والرابط معاً" checked={profile.show_location} onChange={(v) => set({ show_location: v })} />
        <Toggle label="حسابات السوشيال والبريد العام" checked={profile.show_socials} onChange={(v) => set({ show_socials: v })} />
        <Toggle label="معرض الصور" checked={profile.show_gallery} onChange={(v) => set({ show_gallery: v })} />
        <Toggle label="الملفات" checked={profile.show_files} onChange={(v) => set({ show_files: v })} />
      </div>

      {/* Bank */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><BankIcon size={20} /></span>الحساب البنكي / المحفظة والتحويل</h2>
        <div className="notice">
          هذه البيانات محفوظة في جدول منفصل مقيد بحسابك فقط — الصفحة العامة
          لا تستطيع قراءتها نهائياً إلا بالوضع الذي تختاره بالأسفل.
        </div>
        <div className="seg-tabs" style={{ marginTop: 14 }}>
          <button type="button" className={`seg-tab${bankKind === 'bank' ? ' active' : ''}`} onClick={() => switchKind('bank')}>
            <BankIcon size={19} />بنوك
          </button>
          <button type="button" className={`seg-tab${bankKind === 'wallet' ? ' active' : ''}`} onClick={() => switchKind('wallet')}>
            <WalletIcon size={19} />حلول مصرفية / تطبيقات
          </button>
        </div>
        <div className="field">
          <label className="lbl-row"><span className="lbl-ic">{bankKind === 'wallet' ? <WalletIcon size={18} /> : <BankIcon size={18} />}</span>{bankKind === 'wallet' ? 'اختر المحفظة / التطبيق' : 'اختر البنك'}</label>
          <div className="provider-row">
            <ProviderTile initials={providerPreview.initials} color={providerPreview.color} domain={providerPreview.domain} size={56} name={providerPreview.label} />
            <select value={providerId} onChange={(e) => setProviderId(e.target.value)}>
              <option value={CUSTOM_PROVIDER_ID}>{bankKind === 'wallet' ? 'أخرى — اكتب الاسم يدوياً' : 'بنك آخر — اكتب الاسم يدوياً'}</option>
              {kindProviders.map((p) => (
                <option key={p.id} value={p.id}>{p.nameAr} — {p.nameEn}</option>
              ))}
            </select>
          </div>
        </div>
        {providerId === CUSTOM_PROVIDER_ID && (
          <div className="field">
            <label className="lbl-row"><span className="lbl-ic">{bankKind === 'wallet' ? <WalletIcon size={18} /> : <BankIcon size={18} />}</span>{bankKind === 'wallet' ? 'اسم المحفظة / التطبيق' : 'اسم البنك'}</label>
            <input type="text" value={customProvider} onChange={(e) => setCustomProvider(e.target.value)} placeholder={bankKind === 'wallet' ? 'مثال: محفظتي الخاصة' : 'مثال: بنك آخر'} />
          </div>
        )}
        <div className="two-col">
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><UserIcon size={18} /></span>{bankKind === 'wallet' ? 'اسم صاحب المحفظة' : 'اسم صاحب الحساب'}</label><input type="text" value={bank.account_holder ?? ''} onChange={(e) => setBankField({ account_holder: e.target.value })} /></div>
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><CardIcon size={18} /></span>{bankKind === 'wallet' ? 'رقم المحفظة / الهاتف المرتبط' : 'رقم الحساب'}</label><input type="text" dir="ltr" value={bank.account_number ?? ''} onChange={(e) => setBankField({ account_number: e.target.value })} /></div>
          {bankKind === 'bank' && (
            <div className="field"><label className="lbl-row"><span className="lbl-ic"><CodeIcon size={18} /></span>SWIFT / BIC</label><input type="text" dir="ltr" value={bank.swift_code ?? ''} onChange={(e) => setBankField({ swift_code: e.target.value })} /></div>
          )}
        </div>
        {bankKind === 'bank' ? (
          <div className="field"><label className="lbl-row"><span className="lbl-ic"><LinkIcon size={18} /></span>IBAN</label><input type="text" dir="ltr" value={bank.iban ?? ''} onChange={(e) => setBankField({ iban: e.target.value })} /></div>
        ) : (
          <p style={{ color: 'var(--ink-soft)', fontSize: '.88rem', marginTop: 0 }}>
            للمحافظ الإلكترونية رقم المحفظة غالباً هو رقم الهاتف المرتبط بها — لا حاجة لـ IBAN.
          </p>
        )}
        <div className="field"><label className="lbl-row"><span className="lbl-ic"><EditIcon size={18} /></span>{bankKind === 'wallet' ? 'ملاحظات' : 'ملاحظات الدفع'}</label><input type="text" value={bank.notes ?? ''} onChange={(e) => setBankField({ notes: e.target.value })} placeholder="مثال: اكتب اسمك في مرجع التحويل" /></div>

        <label style={{ fontWeight: 700, display: 'block', margin: '16px 0 8px' }}>من يرى بيانات البنك؟</label>
        {(
          [
            { v: 'hidden', t: 'مخفية دائماً', d: 'لا تظهر لأحد من الصفحة العامة. أنت فقط تراها من التطبيق/هذه الصفحة.' },
            { v: 'temp_link', t: 'برابط مؤقت فقط', d: 'تظهر لمن يفتح رابطاً مؤقتاً (10 دقائق) تنشئه أنت وتشاركه يدوياً.' },
            { v: 'public', t: 'ظاهرة دائماً', d: 'كل من يفتح بروفايلك يراها. اختر هذا فقط لو كنت تنشر بيانات استلام عامة.' },
          ] as const
        ).map((o) => (
          <label className="radio-row" key={o.v}>
            <input
              type="radio"
              name="bank_reveal_mode"
              checked={profile.bank_reveal_mode === o.v}
              onChange={() => set({ bank_reveal_mode: o.v })}
            />
            <span>
              <strong>{o.t}</strong>
              <div className="r-desc">{o.d}</div>
            </span>
          </label>
        ))}
        <button className="btn secondary" type="button" onClick={() => void makeTempLink()}>
          إنشاء رابط بنك مؤقت الآن (10 دقائق)
        </button>
      </div>

      {/* Share modes */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic amber"><ReceiptIcon size={20} /></span>التحويلات</h2>
        <p style={{ marginTop: 0 }}>
          <a className="btn" href={`${import.meta.env.BASE_URL}transfers`}>
            <ReceiptIcon size={18} />فتح مركز التحويلات (وارد + صادر + كشف حساب)
          </a>
        </p>
        <p style={{ color: 'var(--ink-soft)', lineHeight: 1.8 }}>
          عندما يحوّل لك شخص مبلغاً ويرفع صورة الإشعار من بروفايلك العام، تظهر هنا مباشرة
          (وتظهر أيضاً في تطبيقك مع تنبيه). يتفعّل هذا القسم تلقائياً عند حفظ بيانات البنك/المحفظة أعلاه.
        </p>
        <button type="button" className="btn secondary" onClick={() => void refreshTransfers()}>
          <ReceiptIcon size={18} />تحديث القائمة
        </button>
        <div style={{ marginTop: 14 }}>
          {transfers.length === 0 && <p style={{ color: 'var(--ink-soft)' }}>لا إشعارات واردة بعد.</p>}
          {transfers.map((t) => (
            <div className={`tr-card${t.seen ? '' : ' unseen'}`} key={t.id}>
              <a href={t.receipt_url} target="_blank" rel="noreferrer">
                <img className="tr-thumb" src={t.receipt_url} alt="إشعار تحويل" loading="lazy" />
              </a>
              <div className="tr-meta">
                <div><strong>{t.sender_name}</strong>{!t.seen && <span className="new-tag">جديد</span>}</div>
                <div className="tr-amount">{t.amount}</div>
                {t.note && <div style={{ color: 'var(--ink-soft)', fontSize: '.88rem' }}>{t.note}</div>}
                <div style={{ color: 'var(--ink-soft)', fontSize: '.8rem' }}>{new Date(t.created_at).toLocaleString('ar-EG')}</div>
              </div>
              {!t.seen && (
                <button type="button" className="btn secondary" onClick={() => void actOnTransfer(t, 'seen')}>تمت المشاهدة</button>
              )}
              <button type="button" className="btn secondary" onClick={() => void actOnTransfer(t, 'delete')}>حذف</button>
            </div>
          ))}
        </div>
      </div>

      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><BriefcaseIcon size={20} /></span>أوضاع المشاركة</h2>
        <p style={{ color: '#475569', lineHeight: 1.8 }}>
          الوضع النشط هو ما يُبثّ عند اللمس. «شخصي» و«عمل» افتراضيان — عدّل
          ظهور الحقول لكل وضع من التطبيق (تفصيل كامل لكل وضع)، ومن هنا اختر النشط:
        </p>
        {modes.length === 0 && <p>لا توجد أوضاع بعد — تُنشأ تلقائياً عند أول حفظ.</p>}
        {modes.map((m) => (
          <label className="radio-row" key={m.slug}>
            <input
              type="radio"
              name="active_mode"
              checked={profile.active_mode_slug === m.slug}
              onChange={() => set({ active_mode_slug: m.slug })}
            />
            <span>
              <strong>{m.title || m.slug}</strong>
              <div className="r-desc dir-ltr" style={{ textAlign: 'right' }}>{m.slug}</div>
            </span>
          </label>
        ))}
      </div>

      {/* Media uploads */}
      <div className="form-card">
        <h2 className="sec-title"><span className="sec-ic"><ImageIcon size={20} /></span>الصور والملفات</h2>
        <div className="field">
          <label className="lbl-row"><span className="lbl-ic"><ImageIcon size={18} /></span>أضف صورة للمعرض</label>
          <input type="file" accept="image/*" onChange={(e) => void uploadGallery(e.target.files?.[0])} />
        </div>
        <div className="field">
          <label className="lbl-row"><span className="lbl-ic"><FileIcon size={18} /></span>ارفع ملفاً (PDF / مستندات)</label>
          <input type="file" onChange={(e) => void uploadFile(e.target.files?.[0])} />
          <span className="hint">سيظهر في قسم «الملفات» بالبروفايل العام ما لم تُطفئه بمفتاح الخصوصية.</span>
        </div>
      </div>

      <div className="cta-row" style={{ marginTop: 22 }}>
        <button className="btn" disabled={busy} onClick={() => void saveAll()}>
          <CheckIcon size={19} />{busy ? 'جارٍ الحفظ…' : 'حفظ كل شيء'}
        </button>
        {profile.username && (
          <a className="btn secondary" href={profileUrl(profile.username)} target="_blank" rel="noreferrer">
            <EyeIcon size={19} />عرض بروفايلي العام
          </a>
        )}
      </div>

      {qr && profile.username && (
        <section className="section qr-box">
          <h2 className="sec-title" style={{ justifyContent: 'center' }}><span className="sec-ic"><QrIcon size={20} /></span>QR بروفايلك</h2>
          <div className="qr-img-wrap"><img className="qr-img" src={qr} alt="QR Code" /></div>
          <div className="url">{profileUrl(profile.username)}</div>
          <p style={{ color: '#475569' }}>الصقه/اطبعه أو شاركه كبديل فوري للـ NFC (ومهم على iPhone).</p>
        </section>
      )}
    </div>
  );
}
