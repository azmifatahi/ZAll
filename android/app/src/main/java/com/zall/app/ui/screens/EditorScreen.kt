package com.zall.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.zall.app.data.CUSTOM_PROVIDER_ID
import com.zall.app.data.ProviderKind
import com.zall.app.data.findProvider
import com.zall.app.data.providerKindFromDb
import com.zall.app.data.providersOfKind
import com.zall.app.ui.components.GradientButton
import com.zall.app.ui.components.ProviderTile
import com.zall.app.ui.components.SegmentedTabs
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.zall.app.R
import com.zall.app.ui.components.LabeledField
import com.zall.app.ui.components.SectionCard
import com.zall.app.ui.components.ToggleRow
import com.zall.app.viewmodel.AppViewModel

/**
 * Profile builder: identity, contact/social links, privacy toggles and the
 * bank section with its reveal mode. Bank details are saved to the separate
 * owner-only bank_details table (never to the public view).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(vm: AppViewModel) {
    val profile by vm.profile.collectAsState()
    val bank by vm.bank.collectAsState()

    if (profile == null) {
        Text("جارٍ تحميل البروفايل…", modifier = Modifier.padding(24.dp))
        return
    }
    val p = profile!!

    // Drafts are keyed by the stable user id so a server refresh (new object,
    // same id) doesn't wipe what the user is typing.
    var username by remember(p.id) { mutableStateOf(p.username) }
    var displayName by remember(p.id) { mutableStateOf(p.displayName) }
    var bio by remember(p.id) { mutableStateOf(p.bio) }
    var whatsapp by remember(p.id) { mutableStateOf(p.whatsapp ?: "") }
    var phone by remember(p.id) { mutableStateOf(p.phone ?: "") }
    var publicEmail by remember(p.id) { mutableStateOf(p.publicEmail ?: "") }
    var locationLabel by remember(p.id) { mutableStateOf(p.locationLabel ?: "") }
    var locationUrl by remember(p.id) { mutableStateOf(p.locationUrl ?: "") }
    var instagram by remember(p.id) { mutableStateOf(p.instagram ?: "") }
    var xHandle by remember(p.id) { mutableStateOf(p.xHandle ?: "") }
    var linkedin by remember(p.id) { mutableStateOf(p.linkedin ?: "") }
    var facebook by remember(p.id) { mutableStateOf(p.facebook ?: "") }
    var telegram by remember(p.id) { mutableStateOf(p.telegram ?: "") }
    var website by remember(p.id) { mutableStateOf(p.website ?: "") }

    var showPhone by remember(p.id) { mutableStateOf(p.showPhone) }
    var showWhatsapp by remember(p.id) { mutableStateOf(p.showWhatsapp) }
    var showLocation by remember(p.id) { mutableStateOf(p.showLocation) }
    var showSocials by remember(p.id) { mutableStateOf(p.showSocials) }
    var showGallery by remember(p.id) { mutableStateOf(p.showGallery) }
    var showFiles by remember(p.id) { mutableStateOf(p.showFiles) }
    var bankRevealMode by remember(p.id) { mutableStateOf(p.bankRevealMode) }

    val b = bank
    var bankName by remember(b?.userId) { mutableStateOf(b?.bankName ?: "") }
    var accountHolder by remember(b?.userId) { mutableStateOf(b?.accountHolder ?: "") }
    var accountNumber by remember(b?.userId) { mutableStateOf(b?.accountNumber ?: "") }
    var iban by remember(b?.userId) { mutableStateOf(b?.iban ?: "") }
    var swiftCode by remember(b?.userId) { mutableStateOf(b?.swiftCode ?: "") }
    var bankNotes by remember(b?.userId) { mutableStateOf(b?.notes ?: "") }
    var bankKind by remember(b?.userId) { mutableStateOf(providerKindFromDb(b?.kind)) }
    var providerId by remember(b?.userId) {
        mutableStateOf(
            findProvider(providerKindFromDb(b?.kind), b?.provider ?: b?.bankName)?.id ?: CUSTOM_PROVIDER_ID,
        )
    }
    var customProvider by remember(b?.userId) {
        mutableStateOf(
            if (findProvider(providerKindFromDb(b?.kind), b?.provider ?: b?.bankName) == null) {
                b?.provider ?: b?.bankName ?: ""
            } else {
                ""
            },
        )
    }

    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.uploadAvatarOrCover(it, isCover = false) }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.uploadAvatarOrCover(it, isCover = true) }
    }

    fun blank(s: String): String? = s.trim().ifBlank { null }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---------- Identity ----------
        SectionCard("البيانات الأساسية", icon = Icons.Filled.Person) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = p.avatarUrl,
                    contentDescription = "الصورة الشخصية",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable { avatarPicker.launch("image/*") },
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.padding(horizontal = 8.dp))
                Column {
                    TextButton(onClick = { avatarPicker.launch("image/*") }) { Text("تغيير الصورة الشخصية") }
                    TextButton(onClick = { coverPicker.launch("image/*") }) { Text("تغيير صورة الغلاف") }
                }
            }
            Spacer(Modifier.height(12.dp))
            LabeledField(
                "اسم المستخدم", username, { username = it.lowercase().trim() },
                placeholder = "azmi (حروف إنجليزية صغيرة، أرقام، _)",
                leading = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
            )
            Spacer(Modifier.height(10.dp))
            LabeledField("الاسم الظاهر", displayName, { displayName = it }, leading = { Icon(Icons.Filled.Person, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("النبذة", bio, { bio = it }, singleLine = false, minLines = 3, leading = { Icon(Icons.Filled.Edit, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("البريد العام (اختياري)", publicEmail, { publicEmail = it }, leading = { Icon(Icons.Filled.Mail, contentDescription = null) })
        }

        // ---------- Contact & socials ----------
        SectionCard("التواصل والسوشيال", icon = Icons.Filled.Share) {
            LabeledField("واتساب (صيغة دولية بدون +)", whatsapp, { whatsapp = it }, placeholder = "2010xxxxxxxx", leading = { Image(painterResource(R.drawable.ic_whatsapp), contentDescription = "واتساب", modifier = Modifier.size(22.dp)) })
            Spacer(Modifier.height(10.dp))
            LabeledField("رقم الهاتف", phone, { phone = it }, leading = { Icon(Icons.Filled.Call, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("العنوان (نص للعرض)", locationLabel, { locationLabel = it }, placeholder = "المنزل — التجمع الخامس", leading = { Icon(Icons.Filled.LocationOn, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("رابط Google Maps", locationUrl, { locationUrl = it }, placeholder = "https://maps.google.com/?q=...", leading = { Icon(Icons.Filled.Place, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("Instagram", instagram, { instagram = it }, leading = { Image(painterResource(R.drawable.ic_instagram), contentDescription = "Instagram", modifier = Modifier.size(22.dp)) })
            Spacer(Modifier.height(10.dp))
            LabeledField("X (Twitter)", xHandle, { xHandle = it }, leading = { Image(painterResource(R.drawable.ic_x), contentDescription = "X", modifier = Modifier.size(22.dp)) })
            Spacer(Modifier.height(10.dp))
            LabeledField("LinkedIn", linkedin, { linkedin = it }, leading = { Icon(Icons.Filled.Work, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("Facebook", facebook, { facebook = it }, leading = { Icon(Icons.Filled.Share, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("Telegram", telegram, { telegram = it }, leading = { Icon(Icons.Filled.Send, contentDescription = null) })
            Spacer(Modifier.height(10.dp))
            LabeledField("الموقع الشخصي", website, { website = it }, leading = { Icon(Icons.Filled.Language, contentDescription = null) })
        }

        // ---------- Privacy toggles ----------
        SectionCard("مفاتيح الخصوصية", icon = Icons.Filled.Visibility) {
            Text(
                "الحقول المطفأة تُحجب على الخادم (Postgres View) — لا تصل للصفحة العامة أصلاً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToggleRow("رقم الهاتف", "زر اتصال tel:", showPhone) { showPhone = it }
            ToggleRow("واتساب", "زر مباشر عبر wa.me", showWhatsapp) { showWhatsapp = it }
            ToggleRow("الموقع", "النص والرابط معاً", showLocation) { showLocation = it }
            ToggleRow("السوشيال والبريد العام", null, showSocials) { showSocials = it }
            ToggleRow("معرض الصور", null, showGallery) { showGallery = it }
            ToggleRow("الملفات المرفوعة", null, showFiles) { showFiles = it }
        }

        // ---------- Bank / wallet ----------
        SectionCard("الحساب البنكي / المحفظة والتحويل", icon = Icons.Filled.Lock) {
            Text(
                "محفوظة في جدول منفصل مقيد بحسابك فقط — الصفحة العامة لا تستطيع قراءتها إلا بالوضع المختار تالياً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            SegmentedTabs(
                options = listOf("bank" to "بنوك", "wallet" to "حلول مصرفية / تطبيقات"),
                selected = if (bankKind == ProviderKind.WALLET) "wallet" else "bank",
                onSelect = { key ->
                    bankKind = if (key == "wallet") ProviderKind.WALLET else ProviderKind.BANK
                    providerId = CUSTOM_PROVIDER_ID
                    customProvider = ""
                    if (bankKind == ProviderKind.WALLET) {
                        iban = ""
                        swiftCode = ""
                    }
                },
            )
            Spacer(Modifier.height(14.dp))

            var providerMenuOpen by remember { mutableStateOf(false) }
            val kindProviders = providersOfKind(bankKind)
            val selectedProvider = kindProviders.firstOrNull { it.id == providerId }
            val providerTileInitials = selectedProvider?.initials
                ?: customProvider.trim().take(2).uppercase().ifBlank { if (bankKind == ProviderKind.WALLET) "WL" else "BK" }
            val providerTileColor = selectedProvider?.color
                ?: if (bankKind == ProviderKind.WALLET) 0xFF6D28D9 else 0xFF2563EB
            val providerLabel = if (providerId == CUSTOM_PROVIDER_ID) {
                customProvider.ifBlank { if (bankKind == ProviderKind.WALLET) "أخرى — اكتب الاسم يدوياً" else "بنك آخر — اكتب الاسم يدوياً" }
            } else {
                selectedProvider?.nameAr ?: ""
            }
            Text(
                if (bankKind == ProviderKind.WALLET) "اختر المحفظة / التطبيق" else "اختر البنك",
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(6.dp))
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable { providerMenuOpen = true }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderTile(providerTileInitials, providerTileColor, size = 42.dp, domain = selectedProvider?.domain, name = selectedProvider?.nameAr)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(providerLabel, fontWeight = FontWeight.SemiBold)
                        selectedProvider?.let {
                            Text(it.nameEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "اختيار", tint = MaterialTheme.colorScheme.primary)
                }
                DropdownMenu(
                    expanded = providerMenuOpen,
                    onDismissRequest = { providerMenuOpen = false },
                    modifier = Modifier.heightIn(max = 340.dp),
                ) {
                    kindProviders.forEach { provider ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ProviderTile(provider.initials, provider.color, size = 38.dp, domain = provider.domain, name = provider.nameAr)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(provider.nameAr, fontWeight = FontWeight.SemiBold)
                                        Text(provider.nameEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            },
                            onClick = {
                                providerId = provider.id
                                providerMenuOpen = false
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProviderTile("+", 0xFF64748B, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (bankKind == ProviderKind.WALLET) "أخرى — اكتب الاسم يدوياً" else "بنك آخر — اكتب الاسم يدوياً",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        },
                        onClick = {
                            providerId = CUSTOM_PROVIDER_ID
                            providerMenuOpen = false
                        },
                    )
                }
            }

            if (providerId == CUSTOM_PROVIDER_ID) {
                Spacer(Modifier.height(10.dp))
                LabeledField(
                    if (bankKind == ProviderKind.WALLET) "اسم المحفظة / التطبيق" else "اسم البنك",
                    customProvider, { customProvider = it },
                    leading = { Icon(if (bankKind == ProviderKind.WALLET) Icons.Filled.AccountBalanceWallet else Icons.Filled.AccountBalance, contentDescription = null) },
                )
            }
            Spacer(Modifier.height(10.dp))
            LabeledField(
                if (bankKind == ProviderKind.WALLET) "اسم صاحب المحفظة" else "اسم صاحب الحساب",
                accountHolder, { accountHolder = it },
                leading = { Icon(Icons.Filled.Person, contentDescription = null) },
            )
            Spacer(Modifier.height(10.dp))
            LabeledField(
                if (bankKind == ProviderKind.WALLET) "رقم المحفظة / الهاتف المرتبط" else "رقم الحساب",
                accountNumber, { accountNumber = it },
                leading = { Icon(Icons.Filled.CreditCard, contentDescription = null) },
            )
            if (bankKind == ProviderKind.BANK) {
                Spacer(Modifier.height(10.dp))
                LabeledField("IBAN", iban, { iban = it }, leading = { Icon(Icons.Filled.Link, contentDescription = null) })
                Spacer(Modifier.height(10.dp))
                LabeledField("SWIFT / BIC", swiftCode, { swiftCode = it }, leading = { Icon(Icons.Filled.Code, contentDescription = null) })
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    "للمحافظ الإلكترونية رقم المحفظة غالباً هو رقم الهاتف المرتبط بها — لا حاجة لـ IBAN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            LabeledField(
                if (bankKind == ProviderKind.WALLET) "ملاحظات" else "ملاحظات الدفع",
                bankNotes, { bankNotes = it },
                leading = { Icon(Icons.Filled.Edit, contentDescription = null) },
            )

            Spacer(Modifier.height(14.dp))
            Text("من يرى بيانات البنك؟", fontWeight = FontWeight.Bold)
            val options = listOf(
                "hidden" to ("مخفية دائماً" to "لا تظهر لأحد من الصفحة العامة — أنت فقط تراها هنا."),
                "temp_link" to ("برابط مؤقت فقط" to "تظهر لمن يفتح رابطاً مؤقتاً (10 دقائق) تنشئه وتشاركه يدوياً من الشاشة الرئيسية."),
                "public" to ("ظاهرة دائماً" to "كل من يفتح بروفايلك يراها — لحسابات الاستلام العامة فقط."),
            )
            options.forEach { (value, t) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = bankRevealMode == value,
                        onClick = { bankRevealMode = value },
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column {
                        Text(t.first, fontWeight = FontWeight.SemiBold)
                        Text(t.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        GradientButton(
            text = "حفظ البروفايل",
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Filled.Check,
            onClick = {
                error = null
                val draft = p.copy(
                    username = username.trim(),
                    displayName = displayName.trim(),
                    bio = bio,
                    whatsapp = blank(whatsapp),
                    phone = blank(phone),
                    publicEmail = blank(publicEmail),
                    locationLabel = blank(locationLabel),
                    locationUrl = blank(locationUrl),
                    instagram = blank(instagram),
                    xHandle = blank(xHandle),
                    linkedin = blank(linkedin),
                    facebook = blank(facebook),
                    telegram = blank(telegram),
                    website = blank(website),
                    showPhone = showPhone,
                    showWhatsapp = showWhatsapp,
                    showLocation = showLocation,
                    showSocials = showSocials,
                    showGallery = showGallery,
                    showFiles = showFiles,
                    bankRevealMode = bankRevealMode,
                )
                val chosenProviderName = if (providerId == CUSTOM_PROVIDER_ID) {
                    customProvider.trim()
                } else {
                    providersOfKind(bankKind).firstOrNull { it.id == providerId }?.nameAr ?: ""
                }
                val bankDraft = com.zall.app.data.BankDto(
                    userId = p.id,
                    kind = if (bankKind == ProviderKind.WALLET) "wallet" else "bank",
                    provider = chosenProviderName.ifBlank { null },
                    bankName = chosenProviderName.ifBlank { null },
                    accountHolder = blank(accountHolder),
                    accountNumber = blank(accountNumber),
                    iban = if (bankKind == ProviderKind.WALLET) null else blank(iban),
                    swiftCode = if (bankKind == ProviderKind.WALLET) null else blank(swiftCode),
                    notes = blank(bankNotes),
                )
                vm.saveProfile(
                    draft, bankDraft,
                    onDone = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
                    onError = { e -> error = e },
                )
            },
        )
        Spacer(Modifier.height(24.dp))
    }
}
