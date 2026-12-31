package com.zall.app.ui.screens

import android.nfc.NfcAdapter
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zall.app.ui.components.NfcPulseRings
import com.zall.app.ui.components.SectionCard
import com.zall.app.util.QrCode
import com.zall.app.viewmodel.AppViewModel
import com.zall.app.viewmodel.NfcAction

/**
 * NFC tools: write the profile URL to a physical tag (with read-back
 * verification), read any NDEF tag, inspect HCE status, and show the QR
 * fallback. The iOS limitation is stated plainly here, not buried in docs.
 */
@Composable
fun NfcToolsScreen(vm: AppViewModel) {
    val url = vm.profileUrl()
    val pending by vm.pendingNfcAction.collectAsState()
    val readResult by vm.nfcReadResult.collectAsState()
    val context = LocalContext.current
    val nfcAdapter = remember { NfcAdapter.getDefaultAdapter(context) }
    val qrBitmap = remember(url) { url?.let { QrCode.bitmap(it, 512) } }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("كتابة شريحة NFC", icon = Icons.Filled.Nfc) {
            if (nfcAdapter == null) {
                Text(
                    "هذا الجهاز لا يدعم NFC — استخدم QR أدناه أو اكتب الشريحة من هاتف آخر بنفس الحساب.",
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (url == null) {
                Text("احفظ اسم المستخدم في محرر البروفايل أولاً ليصبح لديك رابط تكتبه على الشريحة.")
            } else {
                Text("الرابط الذي سيُكتب:", style = MaterialTheme.typography.bodySmall)
                Text(url, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                if (nfcAdapter.isEnabled) {
                    when (pending) {
                        NfcAction.WRITE -> {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { NfcPulseRings() }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "قرّب ظهر الهاتف من ملصق/بطاقة NFC الآن… (أبقِ الظهر ملاصقاً حتى تظهر رسالة النجاح)",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { vm.cancelPendingNfc() }) { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("إلغاء") }
                        }
                        else -> Button(
                            onClick = { vm.requestNfcWrite() },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Icon(Icons.Filled.Nfc, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("اكتب على شريحة NFC (NTAG)") }
                    }
                } else {
                    Text(
                        "NFC معطّل في إعدادات الهاتف — فعّله من إعدادات أندرويد ثم عد هنا.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "تتحقق التطبيق بعد الكتابة بقراءة الشريحة ومطابقة الرابط قبل إعلان النجاح.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard("قراءة شريحة NFC", icon = Icons.Filled.Search) {
            if (pending == NfcAction.READ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { NfcPulseRings() }
                Spacer(Modifier.height(4.dp))
                Text(
                    "قرّب أي شريحة NDEF لقراءة محتواها…",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.cancelPendingNfc() }) { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("إلغاء") }
            } else {
                OutlinedButton(
                    onClick = { vm.requestNfcRead() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = nfcAdapter != null,
                ) { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("اقرأ شريحة الآن") }
            }
            readResult?.let { result ->
                Spacer(Modifier.height(12.dp))
                Text(result, style = MaterialTheme.typography.bodyMedium)
            }
        }

        SectionCard("البث هاتف-لهاتف (HCE) — أندرويد فقط", icon = Icons.Filled.PhoneAndroid) {
            Text(
                "فعّل NFC وأبقِ الشاشة مفتوحة، ثم قرّب هاتفك من هاتف أندرويد آخر: " +
                    "يُبث رابط بروفايلك عبر محاكاة شريحة NDEF (Type 4). " +
                    "يُبث الرابط فقط — لا صور ولا بيانات بنكية.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "ملاحظة iPhone (تقنية وليست عيباً في التطبيق): نظام iOS يمنع بثّ NFC " +
                    "هاتف-لهاتف لتطبيقات الطرف الثالث. ما يدعمه الآيفون هو قراءة الملصقات " +
                    "المادية وفتح الرابط في Safari — وQR أدناه يعمل دائماً على كل الأجهزة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("QR Code — البديل الفوري الدائم", icon = Icons.Filled.QrCode) {
            if (url == null) {
                Text("احفظ البروفايل أولاً ليظهر QR الخاص بك.")
            } else {
                qrBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "QR Code لرابط البروفايل",
                        modifier = Modifier.size(220.dp).align(Alignment.CenterHorizontally),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "اطبع هذا الكود أو اعرضه على شاشة الهاتف: أي كاميرا تمسحه فيفتح بروفايلك العام مباشرة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
