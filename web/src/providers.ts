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
}

export const CUSTOM_PROVIDER_ID = '__custom__';

export const PROVIDERS: Provider[] = [
  // ------------------------------------------------------------ banks (CBOS)
  { id: 'bok', kind: 'bank', nameAr: 'بنك الخرطوم', nameEn: 'Bank of Khartoum', initials: 'BOK', color: '#005BAC' },
  { id: 'nilein', kind: 'bank', nameAr: 'بنك النيلين', nameEn: 'Al Nilein Bank', initials: 'NB', color: '#177245' },
  { id: 'agribank', kind: 'bank', nameAr: 'البنك الزراعي السوداني', nameEn: 'Agricultural Bank of Sudan', initials: 'ABS', color: '#2E7D32' },
  { id: 'realestate', kind: 'bank', nameAr: 'البنك العقاري التجاري', nameEn: 'Real Estate Commercial Bank', initials: 'REB', color: '#795548' },
  { id: 'animalwealth', kind: 'bank', nameAr: 'بنك الثروة الحيوانية', nameEn: 'Animal Wealth Bank', initials: 'AWB', color: '#6D4C41' },
  { id: 'alnile', kind: 'bank', nameAr: 'بنك النيل', nameEn: 'Al Nile Bank', initials: 'ANB', color: '#0277BD' },
  { id: 'savings', kind: 'bank', nameAr: 'بنك الإدخار والتنمية الاجتماعية', nameEn: 'Savings & Social Development Bank', initials: 'SSD', color: '#00897B' },
  { id: 'onb', kind: 'bank', nameAr: 'بنك أم درمان الوطني', nameEn: 'Omdurman National Bank', initials: 'ONB', color: '#A67C00' },
  { id: 'sudfr', kind: 'bank', nameAr: 'البنك السوداني الفرنسي', nameEn: 'Sudanese French Bank', initials: 'SFB', color: '#283593' },
  { id: 'faisal', kind: 'bank', nameAr: 'بنك فيصل الإسلامي', nameEn: 'Faisal Islamic Bank', initials: 'FI', color: '#00796B' },
  { id: 'tadhamon', kind: 'bank', nameAr: 'بنك التضامن الإسلامي', nameEn: 'Tadhamon Islamic Bank', initials: 'TI', color: '#43A047' },
  { id: 'baraka', kind: 'bank', nameAr: 'بنك البركة السوداني', nameEn: 'Al Baraka Sudan', initials: 'BAR', color: '#1B5E20' },
  { id: 'saudi', kind: 'bank', nameAr: 'البنك السعودي السوداني', nameEn: 'Saudi Sudanese Bank', initials: 'SB', color: '#558B2F' },
  { id: 'sudisl', kind: 'bank', nameAr: 'البنك الإسلامي السوداني', nameEn: 'Sudanese Islamic Bank', initials: 'SIB', color: '#00695C' },
  { id: 'balad', kind: 'bank', nameAr: 'بنك البلد', nameEn: 'Al Balad Bank', initials: 'BL', color: '#5E35B1' },
  { id: 'natbank', kind: 'bank', nameAr: 'البنك الأهلي السوداني', nameEn: 'National Bank of Sudan', initials: 'NBS', color: '#1565C0' },
  { id: 'exports', kind: 'bank', nameAr: 'بنك تنمية الصادرات', nameEn: 'Export Development Bank', initials: 'EDB', color: '#EF6C00' },
  { id: 'workers', kind: 'bank', nameAr: 'بنك العمال الوطني', nameEn: 'National Workers Bank', initials: 'NW', color: '#AD1457' },
  { id: 'farmers', kind: 'bank', nameAr: 'مصرف المزارع التجاري', nameEn: 'Farmers Commercial Bank', initials: 'FC', color: '#689F38' },
  { id: 'ivory', kind: 'bank', nameAr: 'بنك ايفوري', nameEn: 'Ivory Bank', initials: 'IV', color: '#C17900' },
  { id: 'afrgulf', kind: 'bank', nameAr: 'بنك أفريقيا والخليج', nameEn: 'Africa & Gulf Bank', initials: 'AG', color: '#6A1B9A' },
  { id: 'bluenile', kind: 'bank', nameAr: 'بنك النيل الأزرق المشرق', nameEn: 'Blue Nile Mashreg Bank', initials: 'BN', color: '#039BE5' },
  { id: 'fininvest', kind: 'bank', nameAr: 'بنك الاستثمار المالي', nameEn: 'Financial Investment Bank', initials: 'FIB', color: '#37474F' },
  { id: 'sahelsahara', kind: 'bank', nameAr: 'مصرف الساحل والصحراء', nameEn: 'Sahel & Sahara Bank', initials: 'SS', color: '#9E9D24' },
  { id: 'byblos', kind: 'bank', nameAr: 'بنك بيبلوس أفريقيا', nameEn: 'Byblos Bank Africa', initials: 'BY', color: '#C62828' },
  { id: 'sudeg', kind: 'bank', nameAr: 'البنك السوداني المصري', nameEn: 'Sudanese Egyptian Bank', initials: 'SE', color: '#B71C1C' },
  { id: 'salam', kind: 'bank', nameAr: 'مصرف السلام', nameEn: 'Al Salam Bank', initials: 'SL', color: '#00838F' },
  { id: 'industrial', kind: 'bank', nameAr: 'مصرف التنمية الصناعية', nameEn: 'Industrial Development Bank', initials: 'IDB', color: '#455A64' },
  { id: 'united', kind: 'bank', nameAr: 'بنك المال المتحد', nameEn: 'United Bank Sudan', initials: 'UB', color: '#4527A0' },
  { id: 'jordan', kind: 'bank', nameAr: 'بنك الجزيرة السوداني الأردني', nameEn: 'Sudan Jordan Bank', initials: 'SJ', color: '#FB8C00' },
  { id: 'family', kind: 'bank', nameAr: 'بنك الأسرة', nameEn: 'Family Bank', initials: 'FM', color: '#EC407A' },
  { id: 'qnb', kind: 'bank', nameAr: 'بنك قطر الوطني', nameEn: 'QNB Sudan', initials: 'QNB', color: '#880E4F' },
  { id: 'arab', kind: 'bank', nameAr: 'البنك العربي السوداني', nameEn: 'Arab Sudanese Bank', initials: 'AS', color: '#1E88E5' },
  { id: 'nbe', kind: 'bank', nameAr: 'البنك الأهلي المصري (الخرطوم)', nameEn: 'National Bank of Egypt — Khartoum', initials: 'NBE', color: '#0D47A1' },
  { id: 'adib', kind: 'bank', nameAr: 'مصرف أبوظبي الإسلامي', nameEn: 'Abu Dhabi Islamic Bank', initials: 'ADIB', color: '#004D40' },
  { id: 'gulf', kind: 'bank', nameAr: 'بنك الخليج', nameEn: 'Gulf Bank', initials: 'GL', color: '#5D4037' },
  { id: 'qib', kind: 'bank', nameAr: 'بنك قطر الإسلامي', nameEn: 'Qatar Islamic Bank', initials: 'QIB', color: '#4A148C' },
  { id: 'ziraat', kind: 'bank', nameAr: 'بنك زراعات كاتيليم', nameEn: 'Ziraat Katilim Sudan', initials: 'ZB', color: '#D32F2F' },

  // ------------------------------------------------------------ wallets & apps
  { id: 'bankak', kind: 'wallet', nameAr: 'بنكك', nameEn: 'Bankak — Bank of Khartoum', initials: 'BK', color: '#F26522' },
  { id: 'fawry', kind: 'wallet', nameAr: 'فوري', nameEn: 'Fawry — Faisal Islamic', initials: 'FW', color: '#00A651' },
  { id: 'ocash', kind: 'wallet', nameAr: 'أوكاش', nameEn: 'O-Cash — Omdurman National', initials: 'OC', color: '#C17900' },
  { id: 'sahel', kind: 'wallet', nameAr: 'ساهل', nameEn: 'Sahel — Al Nile Bank', initials: 'SH', color: '#0288D1' },
  { id: 'mycashi', kind: 'wallet', nameAr: 'ماي كاشي', nameEn: 'MyCashi', initials: 'MC', color: '#6D28D9' },
  { id: 'cashimobile', kind: 'wallet', nameAr: 'كاشي موبايل', nameEn: 'Cashi Mobile (merchants)', initials: 'CM', color: '#5E35B1' },
  { id: 'mtnmomo', kind: 'wallet', nameAr: 'MTN MoMo', nameEn: 'MTN Mobile Money', initials: 'Mo', color: '#E8A100' },
  { id: 'barakaapp', kind: 'wallet', nameAr: 'تطبيق بنك البركة', nameEn: 'Al Baraka App', initials: 'BA', color: '#2E7D32' },
  { id: 'tadhamonapp', kind: 'wallet', nameAr: 'تطبيق بنك التضامن', nameEn: 'Tadhamon App', initials: 'TD', color: '#388E3C' },
  { id: 'nileinapp', kind: 'wallet', nameAr: 'تطبيق بنك النيلين', nameEn: 'Al Nilein App', initials: 'NA', color: '#1B7A43' },
  { id: 'salamapp', kind: 'wallet', nameAr: 'تطبيق مصرف السلام', nameEn: 'Al Salam App', initials: 'SA', color: '#0097A7' },
  { id: 'ibok', kind: 'wallet', nameAr: 'iBOK بنك الخرطوم', nameEn: 'iBOK — Bank of Khartoum e-services', initials: 'iB', color: '#1565C0' },
];

export function providersOfKind(kind: ProviderKind): Provider[] {
  return PROVIDERS.filter((p) => p.kind === kind);
}

export function findProvider(kind: ProviderKind, nameAr: string | null | undefined): Provider | undefined {
  if (!nameAr) return undefined;
  return PROVIDERS.find((p) => p.kind === kind && p.nameAr === nameAr);
}

/** Display info for a selected provider name (falls back to a neutral tile). */
export function providerDisplay(kind: ProviderKind, nameAr: string | null | undefined): { label: string; initials: string; color: string } {
  const found = findProvider(kind, nameAr);
  if (found) return { label: found.nameAr, initials: found.initials, color: found.color };
  const label = (nameAr || '').trim() || (kind === 'wallet' ? 'محفظة إلكترونية' : 'بنك');
  return { label, initials: label.slice(0, 2).toUpperCase(), color: kind === 'wallet' ? '#6D28D9' : '#2563EB' };
}
