package com.zall.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zall.app.data.Backend
import com.zall.app.ui.components.SectionCard
import com.zall.app.ui.theme.ZAllGradient
import com.zall.app.util.QrCode
import com.zall.app.viewmodel.AppViewModel

/**
 * Dashboard: the live broadcast URL + QR, active share-mode switcher,
 * temporary bank-link generator, and the view counter.
 */
@Composable
fun HomeScreen(vm: AppViewModel, onGoToEditor: () -> Unit) {
    val profile by vm.profile.collectAsState()
    val modes by vm.modes.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var tempLink by remember { mutableStateOf<String?>(null) }
    var tempError by remember { mutableStateOf<String?>(null) }
    val updateAvailable by vm.updateAvailable.collectAsState()

    // Silent auto-update check on dashboard open (GitHub Release version.json)
    LaunchedEffect(Unit) { vm.checkForUpdate(manual = false) }

    val url = vm.profileUrl()
    val qrBitmap = remember(url) { url?.let { QrCode.bitmap(it, 512) } }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header mini-preview on the brand gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(ZAllGradient), RoundedCornerShape(22.dp))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = profile?.avatarUrl,
                    contentDescription = "الصورة الشخصية",
                    modifier = Modifier.size(60.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.padding(horizontal = 10.dp))
                Column {
                    Text(
                        profile?.displayName?.ifBlank { "بدون اسم بعد" } ?: "جارٍ التحميل…",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        "@${profile?.username ?: "..."}",
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                        "الوضع النشط: ${profile?.activeModeSlug ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
        }

        if (updateAvailable) {
            SectionCard("يتوفر تحديث جديد للتطبيق") {
                Text("نسخة أحدث من ZAll منشورة الآن. نزّلها ثم ثبّتها فوق النسخة الحالية (بياناتك على السحابة ولن تضيع).")
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(Backend.APK_DOWNLOAD_URL)),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("تحميل التحديث وتثبيته") }
            }
        }

        if (url == null) {
            SectionCard("ابدأ من هنا") {
                Text("أكمل اسم المستخدم وبقية بياناتك لتفعيل رابط البروفايل وQR والشريحة.")
                Spacer(Modifier.height(10.dp))
                Button(onClick = onGoToEditor, modifier = Modifier.fillMaxWidth()) {
                    Text("الذهاب لمحرر البروفايل")
                }
            }
        } else {
            SectionCard("رابط بروفايلك العام — هذا ما تحمله الشريحة/QR") {
                Text(url, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                qrBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "QR Code لرابط البروفايل",
                        modifier = Modifier.size(220.dp).align(Alignment.CenterHorizontally),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(url))
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("نسخ الرابط") }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("فتح المعاينة") }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "امسح QR أو المس الشريحة بأي هاتف (حتى iPhone يقرأ الشريحة المادية) — تُفتح الصفحة في المتصفح دون الحاجة للتطبيق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Active share mode
        SectionCard("وضع المشاركة النشط (يحدد ما يظهر عند اللمس)") {
            if (modes.isEmpty()) {
                Text("لا توجد أوضاع بعد — احفظ البروفايل مرة لتنشأ أوضاع «شخصي» و«عمل» الافتراضية.")
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    modes.forEach { mode ->
                        val active = profile?.activeModeSlug == mode.slug
                        FilterChip(
                            selected = active,
                            onClick = { if (!active) vm.setActiveMode(mode.slug) },
                            label = { Text("${mode.title} (${mode.slug})") },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "التبديل فوري: يتحدث الـ View العام وذاكرة الـ HCE على هذا الهاتف.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Temporary bank link
        SectionCard("رابط بنك مؤقت") {
            Text(
                "ينشئ رابطاً صالحاً 10 دقائق يعرض بيانات التحويل فقط لحامله. " +
                    "يعمل فقط إذا كان وضع كشف البنك في المحرر على «برابط مؤقت».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    vm.createTempShareLink(10) { link, error ->
                        tempLink = link
                        tempError = error
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("إنشاء رابط مؤقت (10 دقائق)") }
            tempLink?.let { link ->
                Spacer(Modifier.height(10.dp))
                Text(link, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(link)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("نسخ الرابط المؤقت") }
            }
            tempError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }

        // Stats mini
        SectionCard("الزيارات") {
            Text(
                "${profile?.viewCount ?: 0}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "مرة فُتح فيها بروفايلك العام (تفاصيل آخر الزيارات في تبويب «المزيد»).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
