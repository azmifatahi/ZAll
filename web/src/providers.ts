// Sudanese banks & payment apps catalog.
// Banks: the Central Bank of Sudan licensed-banks list (38 banks, March 2023).
// Wallets/apps: Bankak, Fawry, O-Cash, Sahel, MyCashi, Cashi Mobile, MTN MoMo
// and the major bank apps. Mirrored in android/.../data/Providers.kt — keep
// the two lists in sync. `color` drives the monogram tile (no official logo
// files are bundled); replace a tile with a real logo later if desired.

export type ProviderKind = 'bank' | 'wallet';

export interface Provider {
  id: string;
  kind: ProviderKind;
  nameAr: string;
  nameEn: string;
  initials: string;
  color: string; // hex, monogram tile background
  /** Official domain — its real logo/favicon is loaded at runtime
   *  (DuckDuckGo favicon service) with the monogram tile as fallback. */
  domain?: string;
}

export const CUSTOM_PROVIDER_ID = '__custom__';

export const PROVIDERS: Provider[] = [
  // ------------------------------------------------------------ banks (CBOS)
  { id: 'bok', kind: 'bank', nameAr: 'بنك الخرطوم', nameEn: 'Bank of Khartoum', initials: 'BOK', color: '#005BAC' , domain: 'bankofkhartoum.com' },
  { id: 'nilein', kind: 'bank', nameAr: 'بنك النيلين', nameEn: 'Al Nilein Bank', initials: 'NB', color: '#177245' , domain: 'nidbg.com' },
  { id: 'agribank', kind: 'bank', nameAr: 'البنك الزراعي السوداني', nameEn: 'Agricultural Bank of Sudan', initials: 'ABS', color: '#2E7D32' },
  { id: 'realestate', kind: 'bank', nameAr: 'البنك العقاري التجاري', nameEn: 'Real Estate Commercial Bank', initials: 'REB', color: '#795548' , domain: 'agaribank.sd' },
  { id: 'animalwealth', kind: 'bank', nameAr: 'بنك الثروة الحيوانية', nameEn: 'Animal Wealth Bank', initials: 'AWB', color: '#6D4C41' , domain: 'ar-bank.sd' },
  { id: 'alnile', kind: 'bank', nameAr: 'بنك النيل', nameEn: 'Al Nile Bank', initials: 'ANB', color: '#0277BD' },
  { id: 'savings', kind: 'bank', nameAr: 'بنك الإدخار والتنمية الاجتماعية', nameEn: 'Savings & Social Development Bank', initials: 'SSD', color: '#00897B' , domain: 'idikharbank.com' },
  { id: 'onb', kind: 'bank', nameAr: 'بنك أم درمان الوطني', nameEn: 'Omdurman National Bank', initials: 'ONB', color: '#A67C00' , domain: 'onb-sd.com' },
  { id: 'sudfr', kind: 'bank', nameAr: 'البنك السوداني الفرنسي', nameEn: 'Sudanese French Bank', initials: 'SFB', color: '#283593' , domain: 'sfbank.net' },
  { id: 'faisal', kind: 'bank', nameAr: 'بنك فيصل الإسلامي', nameEn: 'Faisal Islamic Bank', initials: 'FI', color: '#00796B' , domain: 'fibsudan.co' },
  { id: 'tadhamon', kind: 'bank', nameAr: 'بنك التضامن الإسلامي', nameEn: 'Tadhamon Islamic Bank', initials: 'TI', color: '#43A047' , domain: 'tadamonbank-sd.com' },
  { id: 'baraka', kind: 'bank', nameAr: 'بنك البركة السوداني', nameEn: 'Al Baraka Sudan', initials: 'BAR', color: '#1B5E20' , domain: 'albarakasudan.com' },
  { id: 'saudi', kind: 'bank', nameAr: 'البنك السعودي السوداني', nameEn: 'Saudi Sudanese Bank', initials: 'SB', color: '#558B2F' , domain: 'saudisb.sd' },
  { id: 'sudisl', kind: 'bank', nameAr: 'البنك الإسلامي السوداني', nameEn: 'Sudanese Islamic Bank', initials: 'SIB', color: '#00695C' , domain: 'sib.sd' },
  { id: 'balad', kind: 'bank', nameAr: 'بنك البلد', nameEn: 'Al Balad Bank', initials: 'BL', color: '#5E35B1' },
  { id: 'natbank', kind: 'bank', nameAr: 'البنك الأهلي السوداني', nameEn: 'National Bank of Sudan', initials: 'NBS', color: '#1565C0' },
  { id: 'exports', kind: 'bank', nameAr: 'بنك تنمية الصادرات', nameEn: 'Export Development Bank', initials: 'EDB', color: '#EF6C00' , domain: 'edb-sudan.com' },
  { id: 'workers', kind: 'bank', nameAr: 'بنك العمال الوطني', nameEn: 'National Workers Bank', initials: 'NW', color: '#AD1457' , domain: 'wnb-sd.com' },
  { id: 'farmers', kind: 'bank', nameAr: 'مصرف المزارع التجاري', nameEn: 'Farmers Commercial Bank', initials: 'FC', color: '#689F38' , domain: 'fcbsudan.com' },
  { id: 'ivory', kind: 'bank', nameAr: 'بنك ايفوري', nameEn: 'Ivory Bank', initials: 'IV', color: '#C17900' , domain: 'ivory-bank.com' },
  { id: 'afrgulf', kind: 'bank', nameAr: 'بنك أفريقيا والخليج', nameEn: 'Africa & Gulf Bank', initials: 'AG', color: '#6A1B9A' },
  { id: 'bluenile', kind: 'bank', nameAr: 'بنك النيل الأزرق المشرق', nameEn: 'Blue Nile Mashreg Bank', initials: 'BN', color: '#039BE5' , domain: 'bluemashreg.com' },
  { id: 'fininvest', kind: 'bank', nameAr: 'بنك الاستثمار المالي', nameEn: 'Financial Investment Bank', initials: 'FIB', color: '#37474F' },
  { id: 'sahelsahara', kind: 'bank', nameAr: 'مصرف الساحل والصحراء', nameEn: 'Sahel & Sahara Bank', initials: 'SS', color: '#9E9D24' },
  { id: 'byblos', kind: 'bank', nameAr: 'بنك بيبلوس أفريقيا', nameEn: 'Byblos Bank Africa', initials: 'BY', color: '#C62828' , domain: 'byblosbank.com' },
  { id: 'sudeg', kind: 'bank', nameAr: 'البنك السوداني المصري', nameEn: 'Sudanese Egyptian Bank', initials: 'SE', color: '#B71C1C' , domain: 'sebank.sd' },
  { id: 'salam', kind: 'bank', nameAr: 'مصرف السلام', nameEn: 'Al Salam Bank', initials: 'SL', color: '#00838F' , domain: 'alsalambank.net' },
  { id: 'industrial', kind: 'bank', nameAr: 'مصرف التنمية الصناعية', nameEn: 'Industrial Development Bank', initials: 'IDB', color: '#455A64' , domain: 'idb-sudan.com' },
  { id: 'united', kind: 'bank', nameAr: 'بنك المال المتحد', nameEn: 'United Bank Sudan', initials: 'UB', color: '#4527A0' , domain: 'bankalmal.com' },
  { id: 'jordan', kind: 'bank', nameAr: 'بنك الجزيرة السوداني الأردني', nameEn: 'Sudan Jordan Bank', initials: 'SJ', color: '#FB8C00' },
  { id: 'family', kind: 'bank', nameAr: 'بنك الأسرة', nameEn: 'Family Bank', initials: 'FM', color: '#EC407A' },
  { id: 'qnb', kind: 'bank', nameAr: 'بنك قطر الوطني', nameEn: 'QNB Sudan', initials: 'QNB', color: '#880E4F' , domain: 'qnb.com.qa' },
  { id: 'arab', kind: 'bank', nameAr: 'البنك العربي السوداني', nameEn: 'Arab Sudanese Bank', initials: 'AS', color: '#1E88E5' , domain: 'arabsudanesebank.com' },
  { id: 'nbe', kind: 'bank', nameAr: 'البنك الأهلي المصري (الخرطوم)', nameEn: 'National Bank of Egypt — Khartoum', initials: 'NBE', color: '#0D47A1' , domain: 'nbe.com.eg' },
  { id: 'adib', kind: 'bank', nameAr: 'مصرف أبوظبي الإسلامي', nameEn: 'Abu Dhabi Islamic Bank', initials: 'ADIB', color: '#004D40' , domain: 'adib.eg' },
  { id: 'gulf', kind: 'bank', nameAr: 'بنك الخليج', nameEn: 'Gulf Bank', initials: 'GL', color: '#5D4037' },
  { id: 'qib', kind: 'bank', nameAr: 'بنك قطر الإسلامي', nameEn: 'Qatar Islamic Bank', initials: 'QIB', color: '#4A148C' , domain: 'qib.com.qa' },
  { id: 'ziraat', kind: 'bank', nameAr: 'بنك زراعات كاتيليم', nameEn: 'Ziraat Katilim Sudan', initials: 'ZB', color: '#D32F2F' },

  // ------------------------------------------------------------ wallets & apps
  { id: 'bankak', kind: 'wallet', nameAr: 'بنكك', nameEn: 'Bankak — Bank of Khartoum', initials: 'BK', color: '#F26522' , domain: 'bankofkhartoum.com' },
  { id: 'fawry', kind: 'wallet', nameAr: 'فوري', nameEn: 'Fawry — Faisal Islamic', initials: 'FW', color: '#00A651' , domain: 'fibsudan.co' },
  { id: 'ocash', kind: 'wallet', nameAr: 'أوكاش', nameEn: 'O-Cash — Omdurman National', initials: 'OC', color: '#C17900' , domain: 'onb-sd.com' },
  { id: 'sahel', kind: 'wallet', nameAr: 'ساهل', nameEn: 'Sahel — Al Nile Bank', initials: 'SH', color: '#0288D1' },
  { id: 'mycashi', kind: 'wallet', nameAr: 'ماي كاشي', nameEn: 'MyCashi', initials: 'MC', color: '#6D28D9' , domain: 'getcashi.com' },
  { id: 'cashimobile', kind: 'wallet', nameAr: 'كاشي موبايل', nameEn: 'Cashi Mobile (merchants)', initials: 'CM', color: '#5E35B1' , domain: 'getcashi.com' },
  { id: 'mtnmomo', kind: 'wallet', nameAr: 'MTN MoMo', nameEn: 'MTN Mobile Money', initials: 'Mo', color: '#E8A100' , domain: 'mtn.com' },
  { id: 'barakaapp', kind: 'wallet', nameAr: 'تطبيق بنك البركة', nameEn: 'Al Baraka App', initials: 'BA', color: '#2E7D32' , domain: 'albarakasudan.com' },
  { id: 'tadhamonapp', kind: 'wallet', nameAr: 'تطبيق بنك التضامن', nameEn: 'Tadhamon App', initials: 'TD', color: '#388E3C' , domain: 'tadamonbank-sd.com' },
  { id: 'nileinapp', kind: 'wallet', nameAr: 'تطبيق بنك النيلين', nameEn: 'Al Nilein App', initials: 'NA', color: '#1B7A43' , domain: 'nidbg.com' },
  { id: 'salamapp', kind: 'wallet', nameAr: 'تطبيق مصرف السلام', nameEn: 'Al Salam App', initials: 'SA', color: '#0097A7' , domain: 'alsalambank.net' },
  { id: 'ibok', kind: 'wallet', nameAr: 'iBOK بنك الخرطوم', nameEn: 'iBOK — Bank of Khartoum e-services', initials: 'iB', color: '#1565C0' , domain: 'bankofkhartoum.com' },
  { id: 'bede', kind: 'wallet', nameAr: 'بيدي', nameEn: 'Bede — Zain Fintech', initials: 'BD', color: '#622BB0', domain: 'sd.zain.com' },
  { id: 'sah', kind: 'wallet', nameAr: 'صاح', nameEn: 'SAH — Sudani platform', initials: 'SA', color: '#D92323', domain: 'sudani.sd' },
  { id: 'sudanpay', kind: 'wallet', nameAr: 'سودان باي', nameEn: 'SudanPay', initials: 'SP', color: '#0B6E4F' },
  { id: 'bravo', kind: 'wallet', nameAr: 'برافو', nameEn: 'Bravo wallet', initials: 'BR', color: '#FF6B00' },
  { id: 'zikher', kind: 'wallet', nameAr: 'زخر', nameEn: 'Zikher', initials: 'ZK', color: '#7B1FA2' },
  { id: 'nilpay', kind: 'wallet', nameAr: 'نيل باي', nameEn: 'Nil Pay', initials: 'NP', color: '#0288D1' },
  { id: 'sudabyte', kind: 'wallet', nameAr: 'سودابايت', nameEn: 'Sudabyte', initials: 'SB', color: '#00897B' },
  { id: 'ritapay', kind: 'wallet', nameAr: 'ريتا باي', nameEn: 'Rita Pay', initials: 'RP', color: '#C2185B' },
  { id: 'qurashi', kind: 'wallet', nameAr: 'قروشي', nameEn: 'Qurashi — Sudani', initials: 'QR', color: '#FB8C00' },
  { id: 'mashreg', kind: 'wallet', nameAr: 'تطبيق مشرق', nameEn: 'Mashreg — Blue Nile Mashreg Bank', initials: 'MS', color: '#039BE5', domain: 'bluemashreg.com' },
  { id: 'amenplus', kind: 'wallet', nameAr: 'أمن بلس', nameEn: 'Amen Plus', initials: 'AP', color: '#455A64' },
  { id: 'masrafak', kind: 'wallet', nameAr: 'مصرفك', nameEn: 'Masrafak', initials: 'MF', color: '#AD1457' },
];

export function providersOfKind(kind: ProviderKind): Provider[] {
  return PROVIDERS.filter((p) => p.kind === kind);
}

export function findProvider(kind: ProviderKind, nameAr: string | null | undefined): Provider | undefined {
  if (!nameAr) return undefined;
  return PROVIDERS.find((p) => p.kind === kind && p.nameAr === nameAr);
}

/** Display info for a selected provider name (falls back to a neutral tile). */
export function providerDisplay(kind: ProviderKind, nameAr: string | null | undefined): { label: string; initials: string; color: string; domain?: string } {
  const found = findProvider(kind, nameAr);
  if (found) return { label: found.nameAr, initials: found.initials, color: found.color, domain: found.domain };
  const label = (nameAr || '').trim() || (kind === 'wallet' ? 'محفظة إلكترونية' : 'بنك');
  return { label, initials: label.slice(0, 2).toUpperCase(), color: kind === 'wallet' ? '#6D28D9' : '#2563EB' };
}
