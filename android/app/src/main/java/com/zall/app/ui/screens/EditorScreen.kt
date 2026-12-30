package com.zall.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import coil.compose.AsyncImage
import com.zall.app.ui.components.LabeledField
import com.zall.app.ui.components.SectionCard
import com.zall.app.ui.components.ToggleRow
import com.zall.app.viewmodel.AppViewModel

/**
 * Profile builder: identity, contact/social links, privacy toggles and the
 * bank section with its reveal mode. Bank details are saved to the separate
 * owner-only bank_details table (never to the public view).
 */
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
        SectionCard("البيانات الأساسية") {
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
            )
            Spacer(Modifier.height(10.dp))
            LabeledField("الاسم الظاهر", displayName, { displayName = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("النبذة", bio, { bio = it }, singleLine = false, minLines = 3)
            Spacer(Modifier.height(10.dp))
            LabeledField("البريد العام (اختياري)", publicEmail, { publicEmail = it })
        }

        // ---------- Contact & socials ----------
        SectionCard("التواصل والسوشيال") {
            LabeledField("واتساب (صيغة دولية بدون +)", whatsapp, { whatsapp = it }, placeholder = "2010xxxxxxxx")
            Spacer(Modifier.height(10.dp))
            LabeledField("رقم الهاتف", phone, { phone = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("العنوان (نص للعرض)", locationLabel, { locationLabel = it }, placeholder = "المنزل — التجمع الخامس")
            Spacer(Modifier.height(10.dp))
            LabeledField("رابط Google Maps", locationUrl, { locationUrl = it }, placeholder = "https://maps.google.com/?q=...")
            Spacer(Modifier.height(10.dp))
            LabeledField("Instagram", instagram, { instagram = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("X (Twitter)", xHandle, { xHandle = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("LinkedIn", linkedin, { linkedin = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("Facebook", facebook, { facebook = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("Telegram", telegram, { telegram = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("الموقع الشخصي", website, { website = it })
        }

        // ---------- Privacy toggles ----------
        SectionCard("مفاتيح الخصوصية") {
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

        // ---------- Bank ----------
        SectionCard("الحساب البنكي / التحويل") {
            Text(
                "محفوظة في جدول منفصل مقيد بحسابك فقط — الصفحة العامة لا تستطيع قراءتها إلا بالوضع المختار تالياً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            LabeledField("اسم البنك", bankName, { bankName = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("اسم صاحب الحساب", accountHolder, { accountHolder = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("رقم الحساب", accountNumber, { accountNumber = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("IBAN", iban, { iban = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("SWIFT / BIC", swiftCode, { swiftCode = it })
            Spacer(Modifier.height(10.dp))
            LabeledField("ملاحظات الدفع", bankNotes, { bankNotes = it })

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

        Button(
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
                val bankDraft = com.zall.app.data.BankDto(
                    userId = p.id,
                    bankName = blank(bankName),
                    accountHolder = blank(accountHolder),
                    accountNumber = blank(accountNumber),
                    iban = blank(iban),
                    swiftCode = blank(swiftCode),
                    notes = blank(bankNotes),
                )
                vm.saveProfile(
                    draft, bankDraft,
                    onDone = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
                    onError = { e -> error = e },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("حفظ البروفايل")
        }
        Spacer(Modifier.height(24.dp))
    }
}
