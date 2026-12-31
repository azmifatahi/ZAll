package com.zall.app.data

/**
 * Sudanese banks & payment-apps catalog — mirror of web/src/providers.ts.
 * Banks: Central Bank of Sudan licensed list (38 banks). Wallets/apps:
 * Bankak, Fawry, O-Cash, Sahel, MyCashi, Cashi Mobile, MTN MoMo, Bede (Zain),
 * SAH (صاح — Sudani), SudanPay, Bravo, Zikher, Nil Pay, Qurashi + bank apps.
 * Tiles show the institution's real logo (via [domain]) with the colored
 * monogram as fallback.
 */
enum class ProviderKind { BANK, WALLET }

const val CUSTOM_PROVIDER_ID = "__custom__"

data class Provider(
    val id: String,
    val kind: ProviderKind,
    val nameAr: String,
    val nameEn: String,
    val initials: String,
    /** ARGB color for the monogram tile (fallback when no logo loads). */
    val color: Long,
    /** Official domain — real logo/favicon is fetched at runtime. */
    val domain: String? = null,
)

val PROVIDERS: List<Provider> = listOf(
    // ------------------------------------------------------------ banks (CBOS)
    Provider("bok", ProviderKind.BANK, "بنك الخرطوم", "Bank of Khartoum", "BOK", 0xFF005BAC, domain = "bankofkhartoum.com"),,
    Provider("nilein", ProviderKind.BANK, "بنك النيلين", "Al Nilein Bank", "NB", 0xFF177245, domain = "nidbg.com"),,
    Provider("agribank", ProviderKind.BANK, "البنك الزراعي السوداني", "Agricultural Bank of Sudan", "ABS", 0xFF2E7D32),
    Provider("realestate", ProviderKind.BANK, "البنك العقاري التجاري", "Real Estate Commercial Bank", "REB", 0xFF795548, domain = "agaribank.sd"),,
    Provider("animalwealth", ProviderKind.BANK, "بنك الثروة الحيوانية", "Animal Wealth Bank", "AWB", 0xFF6D4C41, domain = "ar-bank.sd"),,
    Provider("alnile", ProviderKind.BANK, "بنك النيل", "Al Nile Bank", "ANB", 0xFF0277BD),
    Provider("savings", ProviderKind.BANK, "بنك الإدخار والتنمية الاجتماعية", "Savings & Social Development Bank", "SSD", 0xFF00897B, domain = "idikharbank.com"),,
    Provider("onb", ProviderKind.BANK, "بنك أم درمان الوطني", "Omdurman National Bank", "ONB", 0xFFA67C00, domain = "onb-sd.com"),,
    Provider("sudfr", ProviderKind.BANK, "البنك السوداني الفرنسي", "Sudanese French Bank", "SFB", 0xFF283593, domain = "sfbank.net"),,
    Provider("faisal", ProviderKind.BANK, "بنك فيصل الإسلامي", "Faisal Islamic Bank", "FI", 0xFF00796B, domain = "fibsudan.co"),,
    Provider("tadhamon", ProviderKind.BANK, "بنك التضامن الإسلامي", "Tadhamon Islamic Bank", "TI", 0xFF43A047, domain = "tadamonbank-sd.com"),,
    Provider("baraka", ProviderKind.BANK, "بنك البركة السوداني", "Al Baraka Sudan", "BAR", 0xFF1B5E20, domain = "albarakasudan.com"),,
    Provider("saudi", ProviderKind.BANK, "البنك السعودي السوداني", "Saudi Sudanese Bank", "SB", 0xFF558B2F, domain = "saudisb.sd"),,
    Provider("sudisl", ProviderKind.BANK, "البنك الإسلامي السوداني", "Sudanese Islamic Bank", "SIB", 0xFF00695C, domain = "sib.sd"),,
    Provider("balad", ProviderKind.BANK, "بنك البلد", "Al Balad Bank", "BL", 0xFF5E35B1),
    Provider("natbank", ProviderKind.BANK, "البنك الأهلي السوداني", "National Bank of Sudan", "NBS", 0xFF1565C0),
    Provider("exports", ProviderKind.BANK, "بنك تنمية الصادرات", "Export Development Bank", "EDB", 0xFFEF6C00, domain = "edb-sudan.com"),,
    Provider("workers", ProviderKind.BANK, "بنك العمال الوطني", "National Workers Bank", "NW", 0xFFAD1457, domain = "wnb-sd.com"),,
    Provider("farmers", ProviderKind.BANK, "مصرف المزارع التجاري", "Farmers Commercial Bank", "FC", 0xFF689F38, domain = "fcbsudan.com"),,
    Provider("ivory", ProviderKind.BANK, "بنك ايفوري", "Ivory Bank", "IV", 0xFFC17900, domain = "ivory-bank.com"),,
    Provider("afrgulf", ProviderKind.BANK, "بنك أفريقيا والخليج", "Africa & Gulf Bank", "AG", 0xFF6A1B9A),
    Provider("bluenile", ProviderKind.BANK, "بنك النيل الأزرق المشرق", "Blue Nile Mashreg Bank", "BN", 0xFF039BE5, domain = "bluemashreg.com"),,
    Provider("fininvest", ProviderKind.BANK, "بنك الاستثمار المالي", "Financial Investment Bank", "FIB", 0xFF37474F),
    Provider("sahelsahara", ProviderKind.BANK, "مصرف الساحل والصحراء", "Sahel & Sahara Bank", "SS", 0xFF9E9D24),
    Provider("byblos", ProviderKind.BANK, "بنك بيبلوس أفريقيا", "Byblos Bank Africa", "BY", 0xFFC62828, domain = "byblosbank.com"),,
    Provider("sudeg", ProviderKind.BANK, "البنك السوداني المصري", "Sudanese Egyptian Bank", "SE", 0xFFB71C1C, domain = "sebank.sd"),,
    Provider("salam", ProviderKind.BANK, "مصرف السلام", "Al Salam Bank", "SL", 0xFF00838F, domain = "alsalambank.net"),,
    Provider("industrial", ProviderKind.BANK, "مصرف التنمية الصناعية", "Industrial Development Bank", "IDB", 0xFF455A64, domain = "idb-sudan.com"),,
    Provider("united", ProviderKind.BANK, "بنك المال المتحد", "United Bank Sudan", "UB", 0xFF4527A0, domain = "bankalmal.com"),,
    Provider("jordan", ProviderKind.BANK, "بنك الجزيرة السوداني الأردني", "Sudan Jordan Bank", "SJ", 0xFFFB8C00),
    Provider("family", ProviderKind.BANK, "بنك الأسرة", "Family Bank", "FM", 0xFFEC407A),
    Provider("qnb", ProviderKind.BANK, "بنك قطر الوطني", "QNB Sudan", "QNB", 0xFF880E4F, domain = "qnb.com.qa"),,
    Provider("arab", ProviderKind.BANK, "البنك العربي السوداني", "Arab Sudanese Bank", "AS", 0xFF1E88E5, domain = "arabsudanesebank.com"),,
    Provider("nbe", ProviderKind.BANK, "البنك الأهلي المصري (الخرطوم)", "National Bank of Egypt — Khartoum", "NBE", 0xFF0D47A1, domain = "nbe.com.eg"),,
    Provider("adib", ProviderKind.BANK, "مصرف أبوظبي الإسلامي", "Abu Dhabi Islamic Bank", "ADIB", 0xFF004D40, domain = "adib.eg"),,
    Provider("gulf", ProviderKind.BANK, "بنك الخليج", "Gulf Bank", "GL", 0xFF5D4037),
    Provider("qib", ProviderKind.BANK, "بنك قطر الإسلامي", "Qatar Islamic Bank", "QIB", 0xFF4A148C, domain = "qib.com.qa"),,
    Provider("ziraat", ProviderKind.BANK, "بنك زراعات كاتيليم", "Ziraat Katilim Sudan", "ZB", 0xFFD32F2F),

    // ------------------------------------------------------------ wallets & apps
    Provider("bankak", ProviderKind.WALLET, "بنكك", "Bankak — Bank of Khartoum", "BK", 0xFFF26522, domain = "bankofkhartoum.com"),,
    Provider("fawry", ProviderKind.WALLET, "فوري", "Fawry — Faisal Islamic", "FW", 0xFF00A651, domain = "fibsudan.co"),,
    Provider("ocash", ProviderKind.WALLET, "أوكاش", "O-Cash — Omdurman National", "OC", 0xFFC17900, domain = "onb-sd.com"),,
    Provider("sahel", ProviderKind.WALLET, "ساهل", "Sahel — Al Nile Bank", "SH", 0xFF0288D1),
    Provider("mycashi", ProviderKind.WALLET, "ماي كاشي", "MyCashi", "MC", 0xFF6D28D9, domain = "getcashi.com"),,
    Provider("cashimobile", ProviderKind.WALLET, "كاشي موبايل", "Cashi Mobile (merchants)", "CM", 0xFF5E35B1, domain = "getcashi.com"),,
    Provider("mtnmomo", ProviderKind.WALLET, "MTN MoMo", "MTN Mobile Money", "Mo", 0xFFE8A100, domain = "mtn.com"),,
    Provider("barakaapp", ProviderKind.WALLET, "تطبيق بنك البركة", "Al Baraka App", "BA", 0xFF2E7D32, domain = "albarakasudan.com"),,
    Provider("tadhamonapp", ProviderKind.WALLET, "تطبيق بنك التضامن", "Tadhamon App", "TD", 0xFF388E3C, domain = "tadamonbank-sd.com"),,
    Provider("nileinapp", ProviderKind.WALLET, "تطبيق بنك النيلين", "Al Nilein App", "NA", 0xFF1B7A43, domain = "nidbg.com"),,
    Provider("salamapp", ProviderKind.WALLET, "تطبيق مصرف السلام", "Al Salam App", "SA", 0xFF0097A7, domain = "alsalambank.net"),,
    Provider("ibok", ProviderKind.WALLET, "iBOK بنك الخرطوم", "iBOK — Bank of Khartoum e-services", "iB", 0xFF1565C0, domain = "bankofkhartoum.com"),,
    Provider("bede", ProviderKind.WALLET, "بيدي", "Bede — Zain Fintech", "BD", 0xFF622BB0, domain = "sd.zain.com"),
    Provider("sah", ProviderKind.WALLET, "صاح", "SAH — Sudani platform", "SA", 0xFFD92323, domain = "sudani.sd"),
    Provider("sudanpay", ProviderKind.WALLET, "سودان باي", "SudanPay", "SP", 0xFF0B6E4F),
    Provider("bravo", ProviderKind.WALLET, "برافو", "Bravo wallet", "BR", 0xFFFF6B00),
    Provider("zikher", ProviderKind.WALLET, "زخر", "Zikher", "ZK", 0xFF7B1FA2),
    Provider("nilpay", ProviderKind.WALLET, "نيل باي", "Nil Pay", "NP", 0xFF0288D1),
    Provider("sudabyte", ProviderKind.WALLET, "سودابايت", "Sudabyte", "SB", 0xFF00897B),
    Provider("ritapay", ProviderKind.WALLET, "ريتا باي", "Rita Pay", "RP", 0xFFC2185B),
    Provider("qurashi", ProviderKind.WALLET, "قروشي", "Qurashi — Sudani", "QR", 0xFFFB8C00),
    Provider("mashreg", ProviderKind.WALLET, "تطبيق مشرق", "Mashreg — Blue Nile Mashreg Bank", "MS", 0xFF039BE5, domain = "bluemashreg.com"),
    Provider("amenplus", ProviderKind.WALLET, "أمن بلس", "Amen Plus", "AP", 0xFF455A64),
    Provider("masrafak", ProviderKind.WALLET, "مصرفك", "Masrafak", "MF", 0xFFAD1457),
)

fun providersOfKind(kind: ProviderKind): List<Provider> =
    PROVIDERS.filter { it.kind == kind }

fun findProvider(kind: ProviderKind, nameAr: String?): Provider? =
    PROVIDERS.firstOrNull { it.kind == kind && it.nameAr == nameAr }

fun providerKindFromDb(dbKind: String?): ProviderKind =
    if (dbKind == "wallet") ProviderKind.WALLET else ProviderKind.BANK
