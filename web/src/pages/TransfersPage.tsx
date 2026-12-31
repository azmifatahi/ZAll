import { useEffect, useMemo, useState } from 'react';
import type { Session, TransferReceipt } from '../types';
import {
  findTransferRecipient,
  getMyTransfers,
  getSentTransfers,
  loadSession,
  markTransferSeen,
  deleteMyTransfer,
  submitTransferReceipt,
  uploadReceiptAnonymous,
  type TransferRecipientHit,
} from '../supabaseApi';
import {
  BankIcon, CheckIcon, EyeIcon, ImageIcon, ReceiptIcon, SearchIcon,
  TrashIcon, UserIcon, WalletIcon, XIcon,
} from '../icons';
import { providerDisplay } from '../providers';

function money(v: number | null | undefined): string {
  if (v == null || Number.isNaN(v)) return '—';
  return v.toLocaleString('en-US', { maximumFractionDigits: 2 });
}

function pct(part: number, total: number): string {
  if (!total) return '0%';
  return `${Math.round((part / total) * 100)}%`;
}

type Period = 'today' | 'week' | 'month' | 'custom';

function startOf(period: Period, from?: string, to?: string): number {
  const now = new Date();
  if (period === 'today') return new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  if (period === 'week') {
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    d.setDate(d.getDate() - ((d.getDay() + 6) % 7));
    return d.getTime();
  }
  if (period === 'month') return new Date(now.getFullYear(), now.getMonth(), 1).getTime();
  return from ? new Date(`${from}T00:00:00`).getTime() : 0;
}

function endOf(period: Period, to?: string): number {
  if (period === 'custom' && to) return new Date(`${to}T23:59:59`).getTime();
  return Number.MAX_SAFE_INTEGER;
}

function MatchBadge({ t }: { t: TransferReceipt }) {
  if (t.match_status === 'matched') return <span className="tr-match ok">✓ مطابقة</span>;
  if (t.match_status === 'unmatched') return <span className="tr-match warn">⚠ غير مطابقة</span>;
  return <span className="tr-match na">بدون بيانات فحص</span>;
}

export default function TransfersPage() {
  const [session, setSession] = useState<Session | null>(null);
  const [loading, setLoading] = useState(true);
  const [mine, setMine] = useState<TransferReceipt[]>([]);
  const [sent, setSent] = useState<TransferReceipt[]>([]);
  const [period, setPeriod] = useState<Period>('month');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [query, setQuery] = useState('');
  const [hits, setHits] = useState<TransferRecipientHit[]>([]);
  const [searching, setSearching] = useState(false);
  const [picked, setPicked] = useState<TransferRecipientHit | null>(null);
  const [amt, setAmt] = useState('');
  const [recName, setRecName] = useState('');
  const [recAccount, setRecAccount] = useState('');
  const [note, setNote] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      const s = loadSession();
      if (cancelled) return;
      setSession(s);
      if (s) {
        const [inc, out] = await Promise.all([
          getMyTransfers(s).catch(() => [] as TransferReceipt[]),
          getSentTransfers(s).catch(() => [] as TransferReceipt[]),
        ]);
        if (!cancelled) { setMine(inc); setSent(out); }
      }
      if (!cancelled) setLoading(false);
    })();
    return () => { cancelled = true; };
  }, []);

  async function refresh() {
    if (!session) return;
    const [inc, out] = await Promise.all([
      getMyTransfers(session).catch(() => mine),
      getSentTransfers(session).catch(() => sent),
    ]);
    setMine(inc); setSent(out);
  }

  // Auto-match search (debounced): finds the ZAll user by account/IBAN/phone/name.
  useEffect(() => {
    const q = query.trim();
    if (!session || q.length < 2 || picked) { setHits([]); return; }
    let cancelled = false;
    setSearching(true);
    const timer = setTimeout(async () => {
      const rows = await findTransferRecipient(session, q).catch(() => [] as TransferRecipientHit[]);
      if (!cancelled) { setHits(rows); setSearching(false); }
    }, 350);
    return () => { cancelled = true; clearTimeout(timer); };
  }, [query, session, picked]);

  async function sendTransfer() {
    if (!session || !picked || !file || !amt.trim()) return;
    setBusy(true); setError(null);
    try {
      const url = await uploadReceiptAnonymous(picked.profile_id, file);
      await submitTransferReceipt(picked.profile_id, session.email ?? 'مستخدم ZAll', amt.trim(), note || null, url, {
        recipientName: recName.trim() || undefined,
        recipientAccount: recAccount.trim() || undefined,
        senderUserId: session.user_id,
        token: session.access_token,
      });
      setDone(true);
      setAmt(''); setNote(''); setFile(null); setPicked(null); setQuery('');
      await refresh();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'فشل الإرسال');
    } finally {
      setBusy(false);
    }
  }

  const stats = useMemo(() => {
    const a = startOf(period, from, to), b = endOf(period, to);
    const inPeriod = (rows: TransferReceipt[]) =>
      rows.filter((t) => { const ts = new Date(t.created_at).getTime(); return ts >= a && ts <= b; });
    const calc = (rows: TransferReceipt[]) => {
      const total = rows.reduce((s, t) => s + ((t.amount_value ?? Number((t.amount ?? '').replace(/[^0-9.]/g, ''))) || 0), 0);
      return { count: rows.length, total };
    };
    const inc = calc(inPeriod(mine)), out = calc(inPeriod(sent));
    const all = inc.total + out.total;
    return { inc, out, all };
  }, [mine, sent, period, from, to]);

  const statementRows = useMemo(() => {
    const a = startOf(period, from, to), b = endOf(period, to);
    const rows: Array<{ t: TransferReceipt; dir: 'in' | 'out' }> = [
      ...mine.map((t) => ({ t, dir: 'in' as const })),
      ...sent.map((t) => ({ t, dir: 'out' as const })),
    ].filter(({ t }) => { const ts = new Date(t.created_at).getTime(); return ts >= a && ts <= b; });
    rows.sort((x, y) => +new Date(y.t.created_at) - +new Date(x.t.created_at));
    return rows;
  }, [mine, sent, period, from, to]);

  function printStatement() {
    const w = window.open('', '_blank');
    if (!w) return;
    const rows = statementRows.map(({ t, dir }) => {
      const v = (t.amount_value ?? Number((t.amount ?? '').replace(/[^0-9.]/g, ''))) || 0;
      const who = dir === 'in' ? t.sender_name : `${t.recipient_name ?? ''} (${t.recipient_account ?? ''})`;
      const match = t.match_status === 'matched' ? 'مطابقة ✓' : t.match_status === 'unmatched' ? 'غير مطابقة ⚠' : '—';
      return `<tr><td>${new Date(t.created_at).toLocaleString('ar-EG')}</td><td>${dir === 'in' ? 'وارد' : 'صادر'}</td><td>${dir === 'in' ? '+' : '-'} ${money(v)}</td><td>${who}</td><td>${match}</td></tr>`;
    }).join('');
    w.document.write(`<!doctype html><html dir="rtl" lang="ar"><head><meta charset="utf-8"><title>كشف حساب ZAll</title><style>body{font-family:Tahoma,sans-serif;padding:24px}table{width:100%;border-collapse:collapse}td,th{border:1px solid #cbd5e1;padding:8px;font-size:13px}h1{font-size:18px}</style></head><body>
      <h1>كشف حساب ZAll — التحويلات</h1>
      <p>الفترة: ${period === 'custom' ? `${from} ← ${to}` : period} · وارد: ${money(stats.inc.total)} (${stats.inc.count}) · صادر: ${money(stats.out.total)} (${stats.out.count})</p>
      <table><thead><tr><th>التاريخ</th><th>الاتجاه</th><th>المبلغ</th><th>الطرف الآخر</th><th>المطابقة</th></tr></thead><tbody>${rows}</tbody></table>
      <script>window.onload=()=>window.print()<\/script></body></html>`);
    w.document.close();
  }

  if (loading) {
    return <div className="page"><p style={{ color: 'var(--ink-soft)' }}>جارٍ تحميل التحويلات…</p></div>;
  }
  if (!session) {
    return (
      <div className="page">
        <div className="form-card" style={{ textAlign: 'center' }}>
          <h2 className="sec-title" style={{ justifyContent: 'center' }}><span className="sec-ic"><ReceiptIcon size={20} /></span>التحويلات</h2>
          <p style={{ color: 'var(--ink-soft)', lineHeight: 1.85 }}>
            سجّل الدخول أولاً لعرض تحويلاتك الواردة والصادرة، جردها وكشف حسابها.
          </p>
          <a className="btn" href={`${import.meta.env.BASE_URL}edit`}>تسجيل الدخول / إنشاء حساب</a>
        </div>
      </div>
    );
  }

  return (
    <div className="page">
      <div className="tr-nav">
        <a className="icon-btn" href={`${import.meta.env.BASE_URL}edit`} aria-label="رجوع">
          <XIcon size={20} />
        </a>
        <h1 className="sec-title" style={{ margin: 0 }}><span className="sec-ic"><ReceiptIcon size={20} /></span>التحويلات</h1>
      </div>

      {/* Period selector + statement */}
      <div className="tr-tools no-print">
        <div className="seg-tabs" style={{ flex: '1 1 auto', maxWidth: 520 }}>
          {([['today', 'اليوم'], ['week', 'هذا الأسبوع'], ['month', 'هذا الشهر'], ['custom', 'فترة مخصصة']] as const).map(([v, l]) => (
            <button key={v} type="button" className={`seg-tab${period === v ? ' active' : ''}`} onClick={() => setPeriod(v)}>{l}</button>
          ))}
        </div>
        {period === 'custom' && (
          <>
            <input type="date" className="field-in" value={from} onChange={(e) => setFrom(e.target.value)} />
            <input type="date" className="field-in" value={to} onChange={(e) => setTo(e.target.value)} />
          </>
        )}
        <button type="button" className="btn secondary" onClick={printStatement}>
          <ImageIcon size={18} />طباعة كشف الحساب
        </button>
      </div>

      {/* Inventory */}
      <div className="tr-summary">
        <div className="tr-sum-card">
          <div className="tr-sum-title">إجمالي الوارد</div>
          <div className="tr-sum-nums"><span><b>{money(stats.inc.total)}</b> ج.س · {stats.inc.count} عملية</span><span>{pct(stats.inc.total, stats.all)}</span></div>
          <div className="tr-bar"><div className="bar-in" style={{ width: pct(stats.inc.total, stats.all) }} /></div>
        </div>
        <div className="tr-sum-card">
          <div className="tr-sum-title">إجمالي الصادر</div>
          <div className="tr-sum-nums"><span><b>{money(stats.out.total)}</b> ج.س · {stats.out.count} عملية</span><span>{pct(stats.out.total, stats.all)}</span></div>
          <div className="tr-bar"><div className="bar-out" style={{ width: pct(stats.out.total, stats.all) }} /></div>
        </div>
        <div className="tr-sum-card">
          <div className="tr-sum-title">صافي الحركة</div>
          <div className="tr-sum-nums"><span><b>{money(stats.inc.total - stats.out.total)}</b> ج.س</span><span>{stats.inc.count + stats.out.count} عملية</span></div>
          <div className="tr-bar"><div className="bar-in" style={{ width: '100%' }} /></div>
        </div>
      </div>

      {/* Send to a ZAll user (auto-match + manual search) */}
      <section className="form-card no-print">
        <h2 className="sec-title"><span className="sec-ic"><UserIcon size={20} /></span>إرسال تحويل لمستخدم ZAll</h2>
        <p style={{ color: 'var(--ink-soft)', lineHeight: 1.85, marginTop: 0 }}>
          اكتب اسم المستلم أو رقم حسابه/IBAN/هاتف محفظته — يقترح النظام المستخدم
          المقابل تلقائياً. إن لم يظهر، ابحث يدوياً واختره. يصله التحويل فوراً داخل
          تطبيقه مع إشعار واتساب تلقائي من النظام.
        </p>
        {!picked ? (
          <div className="field tr-search">
            <label className="lbl-row"><span className="lbl-ic"><SearchIcon size={18} /></span>ابحث بالاسم / الحساب / IBAN / الهاتف</label>
            <input type="text" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="مثال: 0912... أو اسم المستلم" />
            {searching && <p style={{ color: 'var(--ink-soft)', fontSize: '.85rem' }}>جارٍ البحث والمطابقة…</p>}
            <div style={{ marginTop: 10 }}>
              {hits.map((h) => {
                const disp = providerDisplay((h.bank_kind as 'bank' | 'wallet') ?? 'bank', h.bank_provider);
                return (
                  <button key={h.profile_id} type="button" className="tr-pick" onClick={() => { setPicked(h); setHits([]); }}>
                    <span className="avatar">{(h.display_name ?? h.username).slice(0, 2)}</span>
                    <span>
                      <strong>{h.display_name ?? `@${h.username}`}</strong>
                      <div className="tr-pick-meta">@{h.username}{h.bank_provider ? ` · ${disp.label}` : h.bank_kind ? ' · لديه بيانات بنكية' : ''}</div>
                    </span>
                    <span className="tr-pick-match">مطابقة: {h.matched_on}</span>
                  </button>
                );
              })}
              {!searching && query.trim().length >= 2 && hits.length === 0 && (
                <p style={{ color: 'var(--ink-soft)', fontSize: '.88rem' }}>لا مستخدم مطابق بعد — جرّب رقم الحساب أو الهاتف كما في إشعار التحويل.</p>
              )}
            </div>
          </div>
        ) : (
          <div>
            <div className="tr-pick" style={{ cursor: 'default' }}>
              <span className="avatar">{(picked.display_name ?? picked.username).slice(0, 2)}</span>
              <span>
                <strong>{picked.display_name ?? `@${picked.username}`}</strong>
                <div className="tr-pick-meta">@{picked.username} · مطابقة عبر: {picked.matched_on}</div>
              </span>
              <button type="button" className="btn secondary" onClick={() => setPicked(null)}>تغيير المستلم</button>
            </div>
            <div className="two-col">
              <div className="field">
                <label className="lbl-row"><span className="lbl-ic"><ReceiptIcon size={18} /></span>المبلغ</label>
                <input type="text" dir="ltr" value={amt} onChange={(e) => setAmt(e.target.value)} placeholder="مثال: 50000" />
              </div>
              <div className="field">
                <label className="lbl-row"><span className="lbl-ic"><ImageIcon size={18} /></span>صورة إشعار التحويل</label>
                <input type="file" accept="image/*,application/pdf" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
              </div>
              <div className="field">
                <label className="lbl-row"><span className="lbl-ic"><UserIcon size={18} /></span>اسم المستلم كما في الإشعار</label>
                <input type="text" value={recName} onChange={(e) => setRecName(e.target.value)} />
              </div>
              <div className="field">
                <label className="lbl-row"><span className="lbl-ic"><BankIcon size={18} /></span>رقم حساب/IBAN/هاتف المستلم كما في الإشعار</label>
                <input type="text" dir="ltr" value={recAccount} onChange={(e) => setRecAccount(e.target.value)} />
              </div>
            </div>
            <div className="field">
              <label className="lbl-row"><span className="lbl-ic"><WalletIcon size={18} /></span>ملاحظة (اختياري)</label>
              <input type="text" value={note} onChange={(e) => setNote(e.target.value)} />
            </div>
            {error && <div className="error-box" style={{ marginTop: 0 }}>{error}</div>}
            {done && <div className="tr-alert ok" style={{ margin: '0 0 12px' }}>✅ تم الإرسال — وصل المستلمَ التحويل داخل تطبيقه مع إشعار واتساب تلقائي من النظام.</div>}
            <button type="button" className="btn" disabled={busy || !file || !amt.trim()} onClick={() => void sendTransfer()} style={{ width: '100%' }}>
              <CheckIcon size={19} />{busy ? 'جارٍ الإرسال…' : 'إرسال التحويل للمستلم'}
            </button>
          </div>
        )}
      </section>

      {/* Incoming / Outgoing lists */}
      <div>
        <div className="tr-sec-head">
          <span>التحويلات الواردة ({mine.length})</span>
          <button type="button" className="btn secondary no-print" style={{ padding: '6px 14px' }} onClick={() => void refresh()}>تحديث</button>
        </div>
        {mine.length === 0 && <p style={{ color: 'var(--ink-soft)' }}>لا تحويلات واردة بعد.</p>}
        {mine.map((t) => (
          <div className={`tr-card${t.seen ? '' : ' unseen'}`} key={t.id}>
            <a href={t.receipt_url} target="_blank" rel="noreferrer">
              <img className="tr-thumb" src={t.receipt_url} alt="إشعار تحويل" loading="lazy" />
            </a>
            <div className="tr-meta">
              <div><strong>من: {t.sender_name}</strong>{!t.seen && <span className="new-tag">جديد</span>} <MatchBadge t={t} /></div>
              <div className="tr-amount">{t.amount}</div>
              {t.note && <div style={{ color: 'var(--ink-soft)', fontSize: '.88rem' }}>{t.note}</div>}
              <div style={{ color: 'var(--ink-soft)', fontSize: '.8rem' }}>{new Date(t.created_at).toLocaleString('ar-EG')}</div>
              {t.match_status === 'unmatched' && (
                <div className="tr-alert">⚠️ تنبيه: بيانات هذا الإشعار لا تطابق حسابك المضبوط في ZAll — قد يكون احتيال/هكر. تحقق قبل تأكيد الاستلام.</div>
              )}
              {t.match_status === 'matched' && (
                <div className="tr-alert ok">✅ بيانات الإشعار مطابقة لحسابك المضبوط في ZAll.</div>
              )}
            </div>
            <div className="no-print" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {!t.seen && (
                <button type="button" className="btn secondary" onClick={() => void markTransferSeen(session, t.id).then(refresh)}>
                  <EyeIcon size={17} />تمت المشاهدة
                </button>
              )}
              <button type="button" className="btn secondary" onClick={() => void deleteMyTransfer(session, t.id).then(refresh)}>
                <TrashIcon size={17} />حذف
              </button>
            </div>
          </div>
        ))}

        <div className="tr-sec-head"><span>التحويلات الصادرة ({sent.length})</span></div>
        {sent.length === 0 && <p style={{ color: 'var(--ink-soft)' }}>لا تحويلات صادرة بعد.</p>}
        {sent.map((t) => (
          <div className="tr-card" key={t.id}>
            <a href={t.receipt_url} target="_blank" rel="noreferrer">
              <img className="tr-thumb" src={t.receipt_url} alt="إشعار تحويل" loading="lazy" />
            </a>
            <div className="tr-meta">
              <div><strong>إلى: {t.recipient_name ?? `@${t.profile_id.slice(0, 8)}`}</strong> <MatchBadge t={t} /></div>
              <div className="tr-amount">{t.amount}</div>
              {t.recipient_account && <div style={{ color: 'var(--ink-soft)', fontSize: '.85rem' }} dir="ltr">{t.recipient_account}</div>}
              <div style={{ color: 'var(--ink-soft)', fontSize: '.8rem' }}>{new Date(t.created_at).toLocaleString('ar-EG')}</div>
            </div>
          </div>
        ))}
      </div>

      <p className="center-note" style={{ paddingTop: 10 }}>
        ZAll — التحويلات
      </p>
    </div>
  );
}

