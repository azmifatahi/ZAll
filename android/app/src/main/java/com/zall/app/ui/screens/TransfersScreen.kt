package com.zall.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zall.app.data.TransferReceiptDto
import com.zall.app.data.TransferRecipientDto
import com.zall.app.ui.components.FadeUp
import com.zall.app.ui.components.GradientButton
import com.zall.app.ui.components.LabeledField
import com.zall.app.ui.components.SectionCard
import com.zall.app.ui.components.SegmentedTabs
import com.zall.app.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)
private val dateOnlyFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

private fun parseIso(s: String): LocalDateTime? =
    runCatching { OffsetDateTime.parse(s).toLocalDateTime() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(s) }.getOrNull()

private fun amountOf(t: TransferReceiptDto): Double =
    t.amountValue ?: t.amount.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0

private fun money(v: Double): String = String.format(Locale.US, "%,.0f", v)

@Composable
fun TransfersScreen(vm: AppViewModel) {
    val incoming by vm.transfers.collectAsState()
    val sent by vm.sentTransfers.collectAsState()
    val hits by vm.recipientHits.collectAsState()
    val searching by vm.searchingRecipient.collectAsState()
    val sending by vm.sendingTransfer.collectAsState()
    val context = LocalContext.current

    var tab by remember { mutableStateOf("in") }
    var period by remember { mutableStateOf("month") }
    var fromText by remember { mutableStateOf("") }
    var toText by remember { mutableStateOf("") }

    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<TransferRecipientDto?>(null) }
    var amount by remember { mutableStateOf("") }
    var recName by remember { mutableStateOf("") }
    var recAccount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        receiptUri = uri
    }

    LaunchedEffect(Unit) {
        vm.refreshTransfers()
        vm.refreshSentTransfers()
    }

    // Debounced auto-match search while no recipient is picked yet.
    LaunchedEffect(query, picked) {
        if (picked == null) {
            delay(450)
            vm.searchRecipient(query)
        }
    }

    val (start, end) = remember(period, fromText, toText) {
        val now = LocalDate.now()
        when (period) {
            "today" -> now.atStartOfDay() to LocalDateTime.MAX
            "week" -> now.with(DayOfWeek.MONDAY).atStartOfDay() to LocalDateTime.MAX
            "custom" -> {
                val f = runCatching { LocalDate.parse(fromText.trim(), dateOnlyFmt) }.getOrNull()
                val t = runCatching { LocalDate.parse(toText.trim(), dateOnlyFmt) }.getOrNull()
                (f?.atStartOfDay() ?: LocalDateTime.MIN) to (t?.atTime(23, 59, 59) ?: LocalDateTime.MAX)
            }
            else -> now.withDayOfMonth(1).atStartOfDay() to LocalDateTime.MAX
        }
    }

    fun inPeriod(t: TransferReceiptDto): Boolean {
        val dt = parseIso(t.createdAt) ?: return true
        return !dt.isBefore(start) && !dt.isAfter(end)
    }

    val incFiltered = incoming.filter(::inPeriod)
    val outFiltered = sent.filter(::inPeriod)
    val incTotal = incFiltered.sumOf(::amountOf)
    val outTotal = outFiltered.sumOf(::amountOf)
    val grand = incTotal + outTotal

    fun shareStatement() {
        val sb = StringBuilder()
        sb.appendLine("كشف حساب ZAll — التحويلات")
        sb.appendLine("الفترة: $period")
        sb.appendLine("وارد: ${money(incTotal)} ج.س (${incFiltered.size} عملية)")
        sb.appendLine("صادر: ${money(outTotal)} ج.س (${outFiltered.size} عملية)")
        sb.appendLine("الصافي: ${money(incTotal - outTotal)} ج.س")
        sb.appendLine("——————————————")
        val rows = (incFiltered.map { it to "وارد" } + outFiltered.map { it to "صادر" })
            .sortedByDescending { it.first.createdAt }
        rows.forEach { (t, dir) ->
            val who = if (dir == "وارد") t.senderName else (t.recipientName ?: t.profileId.take(8))
            val match = when (t.matchStatus) {
                "matched" -> "مطابقة"
                "unmatched" -> "غير مطابقة ⚠"
                else -> "—"
            }
            sb.appendLine("${t.createdAt.take(10)} | $dir | ${money(amountOf(t))} | $who | $match")
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "كشف حساب ZAll")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        context.startActivity(Intent.createChooser(send, "مشاركة كشف الحساب"))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("التحويلات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    "الوارد والصادر في مكان واحد — الجرد وكشف الحساب والمطابقة التلقائية",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        SegmentedTabs(
            options = listOf("in" to "وارد", "out" to "صادر", "send" to "إرسال تحويل"),
            selected = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(12.dp))

        SegmentedTabs(
            options = listOf(
                "today" to "اليوم",
                "week" to "الأسبوع",
                "month" to "الشهر",
                "custom" to "مخصص",
            ),
            selected = period,
            onSelect = { period = it },
        )
        if (period == "custom") {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledField(
                    label = "من تاريخ (2026-01-01)",
                    value = fromText,
                    onValueChange = { fromText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "2026-01-01",
                )
                LabeledField(
                    label = "إلى تاريخ",
                    value = toText,
                    onValueChange = { toText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "2026-12-31",
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------------- Inventory ----------------
        FadeUp {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InventoryCard(
                    title = "إجمالي الوارد",
                    total = incTotal,
                    count = incFiltered.size,
                    percent = if (grand > 0) (incTotal / grand * 100).toInt() else 0,
                    incoming = true,
                )
                InventoryCard(
                    title = "إجمالي الصادر",
                    total = outTotal,
                    count = outFiltered.size,
                    percent = if (grand > 0) (outTotal / grand * 100).toInt() else 0,
                    incoming = false,
                )
                InventoryCard(
                    title = "صافي الحركة",
                    total = incTotal - outTotal,
                    count = incFiltered.size + outFiltered.size,
                    percent = 100,
                    incoming = true,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = ::shareStatement, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("مشاركة كشف الحساب (PDF/نص عبر أي تطبيق)")
        }

        Spacer(Modifier.height(18.dp))

        when (tab) {
            "in" -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "التحويلات الواردة (${incoming.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.refreshTransfers() }) { Text("تحديث") }
                }
                if (incoming.isEmpty()) {
                    Text(
                        "لا تحويلات واردة بعد. عندما يرفع شخص إشعار تحويل من بروفايلك يظهر هنا فوراً.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                incoming.forEach { tr ->
                    TransferCard(tr, directionIn = true, vm = vm)
                    Spacer(Modifier.height(10.dp))
                }
            }

            "out" -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "التحويلات الصادرة (${sent.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.refreshSentTransfers() }) { Text("تحديث") }
                }
                if (sent.isEmpty()) {
                    Text(
                        "لا تحويلات صادرة بعد — أرسل أول تحويل من تبويب «إرسال تحويل».",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                sent.forEach { tr ->
                    TransferCard(tr, directionIn = false, vm = vm)
                    Spacer(Modifier.height(10.dp))
                }
            }

            else -> {
                // ---------------- Send to a ZAll user ----------------
                SectionCard("إرسال تحويل لمستخدم ZAll", icon = Icons.Filled.Person) {
                    Text(
                        "اكتب رقم حساب المستلم/IBAN/هاتفه أو اسمه — يقترح النظام المستخدم المقابل تلقائياً. يصله التحويل فوراً داخل تطبيقه مع إشعار واتساب تلقائي من النظام.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    val p = picked
                    if (p == null) {
                        LabeledField(
                            label = "ابحث بالاسم / الحساب / IBAN / الهاتف",
                            value = query,
                            onValueChange = { query = it },
                            placeholder = "مثال: 0912... أو اسم المستلم",
                            leading = {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                        )
                        if (searching) {
                            Spacer(Modifier.height(8.dp))
                            Text("جارٍ البحث والمطابقة…", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        hits.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        picked = h
                                        vm.clearRecipientHits()
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        (h.displayName ?: h.username).trim().firstOrNull()?.toString() ?: "؟",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(h.displayName ?: "@${h.username}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "@${h.username}" + (h.bankProvider?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        "مطابقة: ${h.matchedOn}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (!searching && query.trim().length >= 2 && hits.isEmpty()) {
                            Text(
                                "لا مستخدم مطابق بعد — جرّب رقم الحساب أو الهاتف كما في إشعار التحويل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (p.displayName ?: p.username).trim().firstOrNull()?.toString() ?: "؟",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.displayName ?: "@${p.username}", fontWeight = FontWeight.Bold)
                                Text(
                                    "@${p.username} · مطابقة عبر: ${p.matchedOn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { picked = null }) { Text("تغيير") }
                        }
                        Spacer(Modifier.height(12.dp))
                        LabeledField(
                            label = "المبلغ",
                            value = amount,
                            onValueChange = { amount = it },
                            placeholder = "مثال: 50000",
                            leading = {
                                Icon(Icons.Filled.AttachMoney, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        LabeledField(
                            label = "اسم المستلم كما في الإشعار",
                            value = recName,
                            onValueChange = { recName = it },
                            placeholder = "مثال: محمد عبدالله",
                        )
                        Spacer(Modifier.height(10.dp))
                        LabeledField(
                            label = "رقم حساب/IBAN/هاتف المستلم كما في الإشعار",
                            value = recAccount,
                            onValueChange = { recAccount = it },
                            placeholder = "مثال: SD... أو 0912345678",
                        )
                        Spacer(Modifier.height(10.dp))
                        LabeledField(
                            label = "ملاحظة (اختياري)",
                            value = note,
                            onValueChange = { note = it },
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { picker.launch("image/*,application/pdf") },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (receiptUri == null) "اختر صورة إشعار التحويل" else "تم اختيار الصورة ✓ — تغييرها")
                        }
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = if (sending) "جارٍ الإرسال…" else "إرسال التحويل للمستلم",
                            icon = Icons.Filled.CheckCircle,
                            enabled = !sending && receiptUri != null && amount.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val uri = receiptUri ?: return@GradientButton
                                vm.sendTransferToUser(
                                    recipient = p,
                                    amount = amount,
                                    note = note.ifBlank { null },
                                    recipientName = recName.ifBlank { null },
                                    recipientAccount = recAccount.ifBlank { null },
                                    receiptUri = uri,
                                )
                                picked = null
                                query = ""
                                amount = ""
                                recName = ""
                                recAccount = ""
                                note = ""
                                receiptUri = null
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InventoryCard(title: String, total: Double, count: Int, percent: Int, incoming: Boolean) {
    val animated by animateFloatAsState(
        targetValue = percent.coerceIn(0, 100) / 100f,
        label = "bar_$title",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (incoming) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = null,
                tint = if (incoming) Color(0xFF16A34A) else Color(0xFF7C3AED),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("$percent%", fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${money(total)} ج.س · $count عملية",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (incoming) Color(0xFF22C55E) else Color(0xFFA855F7)),
            )
        }
    }
}

@Composable
private fun MatchBadge(status: String) {
    val (label, bg, fg) = when (status) {
        "matched" -> Triple("✓ مطابقة", Color(0xFFDCFCE7), Color(0xFF15803D))
        "unmatched" -> Triple("⚠ غير مطابقة", Color(0xFFFEE2E2), Color(0xFFB91C1C))
        else -> Triple("بدون بيانات فحص", Color(0xFFE2E8F0), Color(0xFF475569))
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun TransferCard(tr: TransferReceiptDto, directionIn: Boolean, vm: AppViewModel) {
    val context = LocalContext.current
    val isPdf = tr.receiptUrl.lowercase().endsWith(".pdf")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (isPdf) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Receipt, contentDescription = "إشعار PDF")
                }
            } else {
                AsyncImage(
                    model = tr.receiptUrl,
                    contentDescription = "صورة إشعار التحويل",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (directionIn && !tr.seen) vm.markTransferSeen(tr.id)
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tr.receiptUrl)))
                        },
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (directionIn) "من: ${tr.senderName}" else "إلى: ${tr.recipientName ?: tr.profileId.take(8)}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    if (directionIn && !tr.seen) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFFDC2626))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text("جديد", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    MatchBadge(tr.matchStatus)
                }
                Text(
                    tr.amount,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                )
                if (!directionIn && !tr.recipientAccount.isNullOrBlank()) {
                    Text(
                        tr.recipientAccount!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!tr.note.isNullOrBlank()) {
                    Text(
                        tr.note!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    parseIso(tr.createdAt)?.format(dateFmt) ?: tr.createdAt.take(16).replace("T", " "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tr.matchStatus == "unmatched") {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF2F2))
                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "تنبيه أمان: بيانات هذا الإشعار لا تطابق الحساب المضبوط — قد يكون احتيال/هكر. تحقق قبل تأكيد الاستلام.",
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (tr.matchStatus == "matched") {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "بيانات الإشعار مطابقة لحسابك المضبوط ✓",
                            color = Color(0xFF166534),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = {
                if (directionIn && !tr.seen) vm.markTransferSeen(tr.id)
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tr.receiptUrl)))
            }) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("عرض الإشعار")
            }
            if (directionIn && !tr.seen) {
                TextButton(onClick = { vm.markTransferSeen(tr.id) }) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تمت المشاهدة")
                }
            }
            if (directionIn) {
                TextButton(onClick = { vm.deleteTransfer(tr.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حذف")
                }
            }
        }
    }
}
