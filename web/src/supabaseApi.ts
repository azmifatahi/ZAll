import type {
  BankDetails,
  GalleryItem,
  Profile,
  PublicBankDetails,
  PublicProfile,
  Session,
  ShareMode,
  TransferReceipt,
  UserFile,
} from './types';

// Minimal Supabase client over fetch (PostgREST + Auth + Storage REST APIs).
// The anon key is safe to ship: ALL authorization is enforced by Postgres RLS.
// The service_role key must NEVER appear in browser code.

const SUPABASE_URL: string = import.meta.env.VITE_SUPABASE_URL ?? '';
const ANON_KEY: string = import.meta.env.VITE_SUPABASE_ANON_KEY ?? '';
const SESSION_KEY = 'zall_session';

export const publicBaseUrl: string = (
  import.meta.env.VITE_PUBLIC_BASE_URL || window.location.origin
).replace(/\/+$/, '');

export function profileUrl(username: string): string {
  return `${publicBaseUrl}/u/${username}`;
}

export function loadSession(): Session | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    return raw ? (JSON.parse(raw) as Session) : null;
  } catch {
    return null;
  }
}

export function saveSession(s: Session | null): void {
  if (s) localStorage.setItem(SESSION_KEY, JSON.stringify(s));
  else localStorage.removeItem(SESSION_KEY);
}

async function request<T>(
  path: string,
  init: RequestInit = {},
  bearer?: string,
): Promise<T> {
  const res = await fetch(`${SUPABASE_URL}${path}`, {
    ...init,
    headers: {
      apikey: ANON_KEY,
      Authorization: `Bearer ${bearer ?? ANON_KEY}`,
      'Content-Type': 'application/json',
      ...(init.headers ?? {}),
    },
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(`HTTP ${res.status}: ${text.slice(0, 300)}`);
  }
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

/* ------------------------------- Auth ------------------------------------ */

interface AuthResponse {
  access_token?: string;
  refresh_token?: string;
  user?: { id: string; email?: string };
}

async function fetchMe(accessToken: string): Promise<{ id: string; email: string }> {
  const me = await request<{ id: string; email?: string }>('/auth/v1/user', {}, accessToken);
  return { id: me.id, email: me.email ?? '' };
}

export async function signIn(email: string, password: string): Promise<Session> {
  const body = await request<AuthResponse>(
    '/auth/v1/token?grant_type=password',
    { method: 'POST', body: JSON.stringify({ email, password }) },
  );
  if (!body.access_token) throw new Error('لم يتم الحصول على جلسة صالحة.');
  const me = await fetchMe(body.access_token);
  const session: Session = {
    access_token: body.access_token,
    refresh_token: body.refresh_token,
    user_id: me.id,
    email: me.email || email,
  };
  saveSession(session);
  return session;
}

export async function signUp(email: string, password: string): Promise<Session> {
  const body = await request<AuthResponse>('/auth/v1/signup', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
  // With "Confirm email" ON, Supabase returns a user but no access_token.
  if (!body.access_token) {
    throw new Error('تم إنشاء الحساب — تأكد من بريدك ثم سجل الدخول.');
  }
  const me = await fetchMe(body.access_token);
  const session: Session = {
    access_token: body.access_token,
    refresh_token: body.refresh_token,
    user_id: me.id,
    email: me.email || email,
  };
  saveSession(session);
  return session;
}

/* ------------------------- Google OAuth (PKCE) --------------------------- */

/**
 * Builds the Supabase Google authorization URL (PKCE). Google is configured
 * server-side in Supabase (Auth → Providers → Google) with a Web OAuth
 * client; after consent the browser returns to /edit?code=... and
 * exchangePkceCode() swaps the code for a session.
 */
export async function buildGoogleSignInUrl(): Promise<string> {
  const verifierBytes = new Uint8Array(32);
  crypto.getRandomValues(verifierBytes);
  const verifier = [...verifierBytes].map((b) => b.toString(16).padStart(2, '0')).join('');
  sessionStorage.setItem('zall_oauth_verifier', verifier);
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
  const challenge = btoa(String.fromCharCode(...new Uint8Array(digest)))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');
  const redirectTo = `${publicBaseUrl}/edit`;
  return (
    `${SUPABASE_URL}/auth/v1/authorize?provider=google` +
    `&redirect_to=${encodeURIComponent(redirectTo)}` +
    `&code_challenge=${challenge}&code_challenge_method=s256`
  );
}

export async function exchangePkceCode(code: string, verifier: string): Promise<Session> {
  const body = await request<AuthResponse>('/auth/v1/token?grant_type=pkce', {
    method: 'POST',
    body: JSON.stringify({ auth_code: code, code_verifier: verifier }),
  });
  if (!body.access_token) throw new Error('لم يتم الحصول على جلسة صالحة من جوجل.');
  const me = await fetchMe(body.access_token);
  const session: Session = {
    access_token: body.access_token,
    refresh_token: body.refresh_token,
    user_id: me.id,
    email: me.email,
  };
  saveSession(session);
  return session;
}

/* ------------------------------ Public ----------------------------------- */

export async function getPublicProfile(username: string): Promise<PublicProfile | null> {
  const rows = await request<PublicProfile[]>(
    `/rest/v1/public_profiles?username=eq.${encodeURIComponent(username)}&limit=1`,
  );
  return rows[0] ?? null;
}

export async function getGallery(userId: string): Promise<GalleryItem[]> {
  return request<GalleryItem[]>(
    `/rest/v1/gallery_items?user_id=eq.${userId}&order=sort_order.asc`,
  );
}

export async function getFiles(userId: string): Promise<UserFile[]> {
  return request<UserFile[]>(
    `/rest/v1/user_files?user_id=eq.${userId}&order=created_at.desc`,
  );
}

export async function incrementView(username: string): Promise<void> {
  try {
    await request('/rest/v1/rpc/increment_view_count', {
      method: 'POST',
      body: JSON.stringify({ p_username: username, p_referrer: document.referrer || null }),
    });
  } catch {
    /* analytics must never break the public page */
  }
}

/** Bank details only if the owner set bank_reveal_mode = 'public'. */
export async function getPublicBank(username: string): Promise<PublicBankDetails | null> {
  const rows = await request<PublicBankDetails[]>('/rest/v1/rpc/get_public_bank_details', {
    method: 'POST',
    body: JSON.stringify({ p_username: username }),
  });
  return rows?.[0] ?? null;
}

/** Bank details only with a valid, unexpired temporary token. */
export async function getTempBank(token: string): Promise<PublicBankDetails | null> {
  const rows = await request<PublicBankDetails[]>('/rest/v1/rpc/get_temp_bank_details', {
    method: 'POST',
    body: JSON.stringify({ p_token: token }),
  });
  return rows?.[0] ?? null;
}

export async function usernameAvailable(username: string): Promise<boolean> {
  return request<boolean>('/rest/v1/rpc/username_available', {
    method: 'POST',
    body: JSON.stringify({ p_username: username }),
  });
}

/* ------------------------------- Owner ----------------------------------- */

const ownerHeaders = (s: Session) => ({ bearer: s.access_token });

export async function getMyProfile(s: Session): Promise<Profile | null> {
  const rows = await request<Profile[]>(
    `/rest/v1/profiles?id=eq.${s.user_id}&limit=1`,
    {},
    s.access_token,
  );
  return rows[0] ?? null;
}

export async function getMyBank(s: Session): Promise<BankDetails | null> {
  const rows = await request<BankDetails[]>(
    `/rest/v1/bank_details?user_id=eq.${s.user_id}&limit=1`,
    {},
    s.access_token,
  );
  return rows[0] ?? null;
}

export async function getMyModes(s: Session): Promise<ShareMode[]> {
  return request<ShareMode[]>(
    `/rest/v1/share_modes?user_id=eq.${s.user_id}&order=sort_order.asc`,
    {},
    s.access_token,
  );
}

export async function upsertProfile(s: Session, p: Profile): Promise<Profile> {
  const rows = await request<Profile[]>(
    `/rest/v1/profiles?on_conflict=id`,
    {
      method: 'POST',
      headers: { Prefer: 'resolution=merge-duplicates,return=representation' },
      body: JSON.stringify(p),
    },
    s.access_token,
  );
  return rows[0];
}

export async function upsertBank(s: Session, b: BankDetails): Promise<void> {
  await request(
    `/rest/v1/bank_details?on_conflict=user_id`,
    {
      method: 'POST',
      headers: { Prefer: 'resolution=merge-duplicates,return=minimal' },
      body: JSON.stringify(b),
    },
    s.access_token,
  );
}

export async function upsertModes(s: Session, modes: ShareMode[]): Promise<void> {
  const payload = modes.map((m) => ({ ...m, user_id: s.user_id }));
  await request(
    `/rest/v1/share_modes?on_conflict=user_id,slug`,
    {
      method: 'POST',
      headers: { Prefer: 'resolution=merge-duplicates,return=minimal' },
      body: JSON.stringify(payload),
    },
    s.access_token,
  );
}

export async function createTempShare(s: Session, minutes: number): Promise<string> {
  const res = await fetch(`${SUPABASE_URL}/rest/v1/rpc/create_temp_share`, {
    method: 'POST',
    headers: {
      apikey: ANON_KEY,
      Authorization: `Bearer ${s.access_token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ p_minutes: minutes }),
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}: ${(await res.text()).slice(0, 200)}`);
  const text = await res.text();
  return text.replace(/^"|"$/g, '');
}

// Downscale phone photos (often 5-15 MB, sometimes HEIC) to a web-friendly
// JPEG before upload so bucket limits never reject avatar/cover/gallery
// images. Any decode failure falls back to the original file.
async function compressImageToJpeg(file: File, maxDim = 1600): Promise<Blob | null> {
  type Drawable = CanvasImageSource & { width: number; height: number; close?: () => void };
  try {
    let source: Drawable;
    try {
      source = (await createImageBitmap(file)) as Drawable;
    } catch {
      const url = URL.createObjectURL(file);
      try {
        const img = await new Promise<HTMLImageElement>((resolve, reject) => {
          const el = new Image();
          el.onload = () => resolve(el);
          el.onerror = () => reject(new Error('image decode failed'));
          el.src = url;
        });
        source = img as unknown as Drawable;
      } finally {
        URL.revokeObjectURL(url);
      }
    }
    const scale = Math.min(1, maxDim / Math.max(source.width, source.height));
    const w = Math.max(1, Math.round(source.width * scale));
    const h = Math.max(1, Math.round(source.height * scale));
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) return null;
    ctx.drawImage(source, 0, 0, w, h);
    source.close?.();
    return await new Promise<Blob | null>((resolve) =>
      canvas.toBlob(resolve, 'image/jpeg', 0.82),
    );
  } catch {
    return null;
  }
}

export async function uploadToStorage(
  s: Session,
  bucket: 'avatars' | 'gallery' | 'files',
  file: File,
): Promise<string> {
  let body: Blob = file;
  let mime = file.type || 'application/octet-stream';
  let ext = (file.name.split('.').pop() || 'jpg').toLowerCase();
  if ((bucket === 'avatars' || bucket === 'gallery') && file.type.startsWith('image/')) {
    const jpeg = await compressImageToJpeg(file).catch(() => null);
    if (jpeg) {
      body = jpeg;
      mime = 'image/jpeg';
      ext = 'jpg';
    }
  }
  const path = `${s.user_id}/${crypto.randomUUID()}.${ext}`;
  const res = await fetch(`${SUPABASE_URL}/storage/v1/object/${bucket}/${path}`, {
    method: 'POST',
    headers: {
      apikey: ANON_KEY,
      Authorization: `Bearer ${s.access_token}`,
      'Content-Type': mime,
      'x-upsert': 'true',
    },
    body,
  });
  if (!res.ok) throw new Error(`فشل الرفع (${res.status}): ${(await res.text()).slice(0, 200)}`);
  return `${SUPABASE_URL}/storage/v1/object/public/${bucket}/${path}`;
}


// ------------------------------------------------------ transfer receipts
// Visitors (anon) upload a payment screenshot + name/amount on a public
// profile; the owner sees them in the app/editor (RLS: owner-only reads).

export async function uploadReceiptAnonymous(profileId: string, file: File): Promise<string> {
  let body: Blob = file;
  let mime = file.type || 'application/octet-stream';
  let ext = (file.name.split('.').pop() || 'jpg').toLowerCase();
  if (file.type.startsWith('image/')) {
    const jpeg = await compressImageToJpeg(file).catch(() => null);
    if (jpeg) {
      body = jpeg;
      mime = 'image/jpeg';
      ext = 'jpg';
    }
  }
  const path = `${profileId}/${crypto.randomUUID()}.${ext}`;
  const res = await fetch(`${SUPABASE_URL}/storage/v1/object/receipts/${path}`, {
    method: 'POST',
    headers: {
      apikey: ANON_KEY,
      Authorization: `Bearer ${ANON_KEY}`,
      'Content-Type': mime,
      'x-upsert': 'true',
    },
    body,
  });
  if (!res.ok) throw new Error(`فشل رفع صورة الإشعار (${res.status}): ${(await res.text()).slice(0, 200)}`);
  return `${SUPABASE_URL}/storage/v1/object/public/receipts/${path}`;
}

export async function submitTransferReceipt(
  profileId: string,
  senderName: string,
  amount: string,
  note: string | null,
  receiptUrl: string,
  opts?: { recipientName?: string; recipientAccount?: string; senderUserId?: string; token?: string },
): Promise<string | null> {
  // The id is generated client-side and Prefer is return=minimal on
  // purpose: with return=representation PostgreSQL applies the SELECT
  // policies to the inserted row, and an anonymous visitor cannot "see"
  // the new row (owner/sender policies only) — the whole insert then
  // fails with 42501 "new row violates row-level security policy".
  const id = crypto.randomUUID();
  const res = await fetch(`${SUPABASE_URL}/rest/v1/transfer_receipts`, {
    method: 'POST',
    headers: {
      apikey: ANON_KEY,
      Authorization: `Bearer ${opts?.token ?? ANON_KEY}`,
      'Content-Type': 'application/json',
      Prefer: 'return=minimal',
    },
    body: JSON.stringify({
      id,
      profile_id: profileId,
      sender_name: senderName,
      amount,
      note,
      receipt_url: receiptUrl,
      recipient_name: opts?.recipientName || null,
      recipient_account: opts?.recipientAccount || null,
      sender_user_id: opts?.senderUserId ?? null,
    }),
  });
  if (!res.ok) throw new Error(`فشل إرسال الإشعار (${res.status}): ${(await res.text()).slice(0, 200)}`);
  void notifyTransfer(id).catch(() => undefined); // automatic system WhatsApp alert
  return id;
}

export async function getMyTransfers(s: Session): Promise<TransferReceipt[]> {
  return request<TransferReceipt[]>(
    `/rest/v1/transfer_receipts?profile_id=eq.${s.user_id}&order=created_at.desc&limit=300`,
    {},
    s.access_token,
  );
}

export async function markTransferSeen(s: Session, id: string): Promise<void> {
  await request(
    `/rest/v1/transfer_receipts?id=eq.${id}`,
    {
      method: 'PATCH',
      headers: { Prefer: 'return=minimal' },
      body: JSON.stringify({ seen: true }),
    },
    s.access_token,
  );
}

export async function deleteMyTransfer(s: Session, id: string): Promise<void> {
  await request(
    `/rest/v1/transfer_receipts?id=eq.${id}`,
    { method: 'DELETE', headers: { Prefer: 'return=minimal' } },
    s.access_token,
  );
}

export async function addGalleryItem(s: Session, imageUrl: string): Promise<void> {
  await request(
    '/rest/v1/gallery_items',
    {
      method: 'POST',
      headers: { Prefer: 'return=minimal' },
      body: JSON.stringify({ user_id: s.user_id, image_url: imageUrl, caption: '' }),
    },
    s.access_token,
  );
}

export async function addFileRecord(
  s: Session,
  fileName: string,
  fileUrl: string,
  fileType: string,
  sizeBytes: number,
): Promise<void> {
  await request(
    '/rest/v1/user_files',
    {
      method: 'POST',
      headers: { Prefer: 'return=minimal' },
      body: JSON.stringify({
        user_id: s.user_id,
        file_name: fileName,
        file_url: fileUrl,
        file_type: fileType,
        size_bytes: sizeBytes,
      }),
    },
    s.access_token,
  );
}

// kept for symmetry with request() call sites that pass owner options
export { ownerHeaders };

// Fire-and-forget: triggers the automatic WhatsApp alert (Edge Function
// transfer-notify). Failure here never blocks the transfer itself — the
// recipient still gets it instantly in-app with a badge.
export async function notifyTransfer(transferId: string): Promise<void> {
  const res = await fetch(`${SUPABASE_URL}/functions/v1/transfer-notify`, {
    method: 'POST',
    headers: { apikey: ANON_KEY, Authorization: `Bearer ${ANON_KEY}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ transfer_id: transferId }),
  });
  if (!res.ok) throw new Error(`notify ${res.status}`);
}

// Outgoing transfers (rows where I am the sender) for the transfers center.
export async function getSentTransfers(s: Session): Promise<TransferReceipt[]> {
  return request<TransferReceipt[]>(
    `/rest/v1/transfer_receipts?sender_user_id=eq.${s.user_id}&order=created_at.desc&limit=200`,
    {},
    s.access_token,
  );
}

export interface TransferRecipientHit {
  profile_id: string;
  username: string;
  display_name: string | null;
  avatar_url: string | null;
  bank_kind: string | null;
  bank_provider: string | null;
  matched_on: string;
}

// Auto-match / search: find a ZAll user by account number, IBAN, phone,
// WhatsApp, username or name (server-side, authenticated only).
export async function findTransferRecipient(s: Session, query: string): Promise<TransferRecipientHit[]> {
  return request<TransferRecipientHit[]>(
    '/rest/v1/rpc/find_transfer_recipient',
    { method: 'POST', body: JSON.stringify({ p_query: query }) },
    s.access_token,
  );
}
