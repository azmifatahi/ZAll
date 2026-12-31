// Mirrors the Postgres schema in supabase/migrations/001_zall_schema.sql

/** Row from the `public_profiles` VIEW — hidden fields arrive as null. */
export interface PublicProfile {
  id: string;
  username: string;
  display_name: string;
  bio: string;
  avatar_url: string | null;
  cover_url: string | null;
  whatsapp: string | null;
  phone: string | null;
  public_email: string | null;
  location_label: string | null;
  location_url: string | null;
  instagram: string | null;
  x_handle: string | null;
  linkedin: string | null;
  facebook: string | null;
  telegram: string | null;
  website: string | null;
  show_gallery: boolean;
  show_files: boolean;
  bank_reveal_mode: 'hidden' | 'temp_link' | 'public';
  active_mode_slug: string;
  view_count: number;
  updated_at: string;
  /** True when the owner configured payment details (any reveal mode) —
   *  the public page shows the transfer-receipt form only then. */
  has_bank_details?: boolean;
}

/** Full owner row from the `profiles` table (authenticated, RLS-protected). */
export interface Profile {
  id: string;
  username: string;
  display_name: string;
  bio: string;
  avatar_url: string | null;
  cover_url: string | null;
  whatsapp: string | null;
  phone: string | null;
  public_email: string | null;
  location_label: string | null;
  location_url: string | null;
  instagram: string | null;
  x_handle: string | null;
  linkedin: string | null;
  facebook: string | null;
  telegram: string | null;
  website: string | null;
  show_phone: boolean;
  show_whatsapp: boolean;
  show_location: boolean;
  show_socials: boolean;
  show_gallery: boolean;
  show_files: boolean;
  bank_reveal_mode: 'hidden' | 'temp_link' | 'public';
  active_mode_slug: string;
  view_count: number;
  created_at?: string;
  updated_at?: string;
}

export interface BankDetails {
  user_id: string;
  kind?: 'bank' | 'wallet';
  provider?: string | null;
  bank_name: string | null;
  account_holder: string | null;
  account_number: string | null;
  iban: string | null;
  swift_code: string | null;
  notes: string | null;
  updated_at?: string;
}

/** Bank payload returned by the definer RPCs (no user_id). */
export interface PublicBankDetails {
  kind?: 'bank' | 'wallet';
  provider?: string | null;
  bank_name: string | null;
  account_holder: string | null;
  account_number: string | null;
  iban: string | null;
  swift_code: string | null;
  notes: string | null;
}

export interface ShareMode {
  id?: string;
  user_id?: string;
  slug: string;
  title: string;
  description: string;
  visible_fields: Record<string, boolean>;
  is_default: boolean;
  sort_order: number;
}

export interface GalleryItem {
  id: string;
  user_id: string;
  image_url: string;
  caption: string;
  sort_order: number;
}

export interface UserFile {
  id: string;
  user_id: string;
  file_name: string;
  file_url: string;
  file_type: string | null;
  size_bytes: number | null;
}

/** Row in transfer_receipts (owner-visible list in app + editor). */
export interface TransferReceipt {
  id: string;
  profile_id: string;
  sender_user_id?: string | null;
  recipient_name?: string | null;
  recipient_account?: string | null;
  match_status?: 'matched' | 'unmatched' | 'unknown';
  amount_value?: number | null;
  sender_name: string;
  amount: string;
  note: string | null;
  receipt_url: string;
  seen: boolean;
  created_at: string;
}

export interface Session {
  access_token: string;
  refresh_token?: string;
  user_id: string;
  email: string;
}
