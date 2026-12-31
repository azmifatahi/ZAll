package com.zall.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zall.app.BuildConfig
import com.zall.app.data.Backend
import com.zall.app.data.ShareModeDto
import com.zall.app.ui.theme.ThemeMode
import com.zall.app.ui.components.LabeledField
import com.zall.app.ui.components.SectionCard
import com.zall.app.ui.components.UpdateControls
import com.zall.app.ui.components.ToggleRow
import com.zall.app.viewmodel.AppViewModel

private val MODE_FIELDS: List<Pair<String, String>> = listOf(
    "phone" to "رقم الهاتف",
    "whatsapp" to "واتساب",
    "location" to "الموقع",
    "socials" to "السوشيال والبريد",
    "gallery" to "المعرض",
    "files" to "الملفات",
)

/**
 * More tab: share-mode management (create/edit per-mode field visibility,
 * activate, delete), visit statistics, session and about.
 */
@Composable
fun MoreScreen(vm: AppViewModel) {
    val profile by vm.profile.collectAsState()
    val modes by vm.modes.collectAsState()
    val events by vm.viewEvents.collectAsState()
    val session by vm.session.collectAsState()
    val themeMode by vm.themeMode.collectAsState()
    val checkingUpdate by vm.checkingUpdate.collectAsState()
    val updateAvailable by vm.updateAvailable.collectAsState()
    val updateProgress by vm.updateProgress.collectAsState()
    val updateReady by vm.updateReadyToInstall.collectAsState()
    val latestVersionName by vm.latestVersionName.collectAsState()
    val context = LocalContext.current

    var selectedSlug by remember { mutableStateOf<String?>(null) }
    var newTitle by remember { mutableStateOf("") }
    var newSlug by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.loadStats() }

    val selectedMode: ShareModeDto? = modes.firstOrNull { it.slug == selectedSlug }
        ?: modes.firstOrNull { it.slug == profile?.activeModeSlug }
        ?: modes.firstOrNull()

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("أوضاع المشاركة") {
            Text(
                "الوضع النشط هو ما يظهر عند لمس الشريحة/مسح QR. عدّل ظهور كل حقل لكل وضع، ثم فعّله.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (modes.isEmpty()) {
                Text("لا توجد أوضاع بعد — تُنشأ «شخصي» و«عمل» تلقائياً عند أول حفظ للبروفايل.")
            }
            modes.forEach { mode ->
                val active = profile?.activeModeSlug == mode.slug
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${mode.title} (${mode.slug})" + if (active) " — نشط الآن" else "",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                MODE_FIELDS.filter { mode.visible(it.first) }.joinToString(", ") { it.second }
                                    .ifBlank { "كل الحقول مخفية في هذا الوضع" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { selectedSlug = mode.slug }) { Text("تحرير") }
                        if (!active) {
                            TextButton(onClick = { vm.setActiveMode(mode.slug) }) { Text("تفعيل") }
                        }
                        mode.id?.let { id ->
                            TextButton(onClick = { vm.deleteMode(id) }) { Text("حذف") }
                        }
                    }
                }
            }

            selectedMode?.let { mode ->
                Spacer(Modifier.height(12.dp))
                Text(
                    "تحرير وضع: ${mode.title} (${mode.slug})",
                    fontWeight = FontWeight.Bold,
                )
                // Local editable copy of the selected mode's fields.
                var fieldState by remember(mode.id, mode.slug) {
                    mutableStateOf(mode.visibleFields.toMutableMap())
                }
                MODE_FIELDS.forEach { (key, label) ->
                    ToggleRow(label, null, fieldState[key] ?: true) { checked ->
                        fieldState = fieldState.toMutableMap().also { it[key] = checked }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        vm.saveMode(
                            mode.copy(visibleFields = fieldState.toMap()),
                            onDone = {},
                            onError = { error = it },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("حفظ ظهور حقول هذا الوضع") }
                if (!profile?.activeModeSlug.equals(mode.slug)) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { vm.setActiveMode(mode.slug) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("تفعيل هذا الوضع للمشاركة") }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("إنشاء وضع جديد", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LabeledField("اسم الوضع", newTitle, { newTitle = it }, placeholder = "مثال: عائلة")
            Spacer(Modifier.height(8.dp))
            LabeledField(
                "المعرّف (slug)", newSlug, { newSlug = it.lowercase().trim() },
                placeholder = "family",
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    error = null
                    val slug = newSlug.trim()
                    when {
                        newTitle.isBlank() -> error = "اكتب اسم الوضع"
                        !Regex("^[a-z0-9_]{2,30}$").matches(slug) ->
                            error = "المعرّف: حروف إنجليزية صغيرة وأرقام و _ (2-30 حرفاً)"
                        modes.any { it.slug == slug } -> error = "هذا المعرّف مستخدم بالفعل"
                        else -> vm.saveMode(
                            ShareModeDto(
                                slug = slug,
                                title = newTitle.trim(),
                                visibleFields = MODE_FIELDS.associate { it.first to true },
                                sortOrder = modes.size + 1,
                            ),
                            onDone = { newTitle = ""; newSlug = ""; selectedSlug = slug },
                            onError = { error = it },
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("إضافة الوضع") }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }

        SectionCard("إحصائيات الزيارات") {
            Text(
                "${profile?.viewCount ?: 0} زيارة إجمالية",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            if (events.isEmpty()) {
                Text(
                    "لا زيارات مسجلة بعد — شارك شريحتك أو QR وستظهر هنا.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("آخر ${events.size} زيارة:", fontWeight = FontWeight.SemiBold)
                events.take(15).forEach { event ->
                    Text(
                        "· ${event.viewedAt ?: ""}" + (event.referrer?.takeIf { it.isNotBlank() }?.let { " — مصدر: $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.loadStats() }, modifier = Modifier.fillMaxWidth()) {
                Text("تحديث الإحصائيات")
            }
        }

        SectionCard("المظهر (نهاري / ليلي)") {
            val options = listOf(
                ThemeMode.SYSTEM to ("حسب نظام الهاتف" to "يتبع الوضع الليلي/النهاري في إعدادات أندرويد تلقائيًا"),
                ThemeMode.LIGHT to ("نهاري دائمًا" to "ألوان فاتحة في كل الأوقات"),
                ThemeMode.DARK to ("ليلي دائمًا" to "ألوان داكنة مريحة للعين ليلًا"),
            )
            options.forEach { (mode, text) ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = themeMode == mode,
                        onClick = { vm.setThemeMode(mode) },
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column {
                        Text(text.first, fontWeight = FontWeight.SemiBold)
                        Text(
                            text.second,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        SectionCard("تحديثات التطبيق") {
            Text("النسخة الحالية: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            Spacer(Modifier.height(8.dp))
            if (updateAvailable) {
                Text(
                    "يتوفر تحديث أحدث! يُحمَّل داخل التطبيق نفسه ثم يُثبَّت فوق النسخة الحالية — بياناتك محفوظة على السحابة.",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(10.dp))
                UpdateControls(
                    progress = updateProgress,
                    readyToInstall = updateReady,
                    latestVersionName = latestVersionName,
                    onDownload = { vm.downloadUpdateInApp() },
                    onInstall = { vm.installDownloadedUpdate() },
                )
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(
                onClick = { vm.checkForUpdate(manual = true) },
                enabled = !checkingUpdate,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (checkingUpdate) "جارٍ التحقق…" else "التحقق من وجود تحديث")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "التحقق التلقائي يعمل عند فتح الشاشة الرئيسية. التحميل والتثبيت يحدثان داخل التطبيق دون الخروج منه.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("الحساب") {
            Text("البريد: ${session?.email ?: "-"}")
            Spacer(Modifier.height(6.dp))
            Text(
                "الإصدار ${BuildConfig.VERSION_NAME} · الوضع النشط: ${profile?.activeModeSlug ?: "-"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { vm.logout() }, modifier = Modifier.fillMaxWidth()) {
                Text("تسجيل الخروج")
            }
        }

        SectionCard("عن ZAll و NFC") {
            Text(
                "الشريحة تحمل رابط بروفايلك فقط — الصور والملفات وبيانات البنك " +
                    "محفوظة على السحابة ومحمية بقواعد خصوصية على الخادم. " +
                    "على iPhone: بثّ NFC هاتف-لهاتف غير متاح من النظام، لكن قراءة " +
                    "الملصقات المادية وQR يعملان دائماً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
