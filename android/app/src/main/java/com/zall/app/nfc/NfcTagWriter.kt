package com.zall.app.nfc

import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import com.zall.app.util.ZallUrls

data class WriteResult(val success: Boolean, val message: String)

/**
 * Writes a profile URL to a physical NDEF tag (NTAG213/215/216 etc.) and
 * VERIFIES the write by reading the tag back and comparing the URI.
 */
object NfcTagWriter {

    fun buildUriMessage(url: String): NdefMessage =
        NdefMessage(arrayOf(NdefRecord.createUri(Uri.parse(url))))

    /**
     * Writes [url] to [tag]. Typical NTAG215 capacity is 504 bytes of NDEF —
     * a profile URL like https://zall.example/u/azmi is ~30 bytes, so capacity
     * is effectively never the constraint; we still check and report clearly.
     */
    fun writeUrl(tag: Tag, url: String): WriteResult {
        return try {
            val message = buildUriMessage(url)
            val messageBytes = message.toByteArray().size

            val existing = Ndef.get(tag)
            if (existing == null) {
                // Blank/unformatted tag -> format it first, then write.
                val formatted = formatTag(tag, message)
                if (formatted) {
                    return verify(tag, url, "تم تهيئة الشريحة وكتابة الرابط والتحقق منه بنجاح.")
                }
                return WriteResult(false, "هذه الشريحة لا تدعم NDEF ولا يمكن تهيئتها.")
            }

            existing.connect()
            try {
                if (!existing.isWritable) {
                    return WriteResult(false, "الشريحة مقفلة للكتابة (read-only).")
                }
                if (messageBytes > existing.maxSize) {
                    return WriteResult(
                        false,
                        "الرابط أطول من سعة الشريحة ($messageBytes > ${existing.maxSize} بايت).",
                    )
                }
                existing.writeNdefMessage(message)
            } finally {
                existing.close()
            }
            verify(tag, url, "تمت كتابة الرابط على الشريحة والتحقق منه بنجاح.")
        } catch (e: Exception) {
            WriteResult(false, "فشلت الكتابة: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun formatTag(tag: Tag, message: NdefMessage): Boolean {
        val formatable = android.nfc.tech.NdefFormatable.get(tag) ?: return false
        formatable.connect()
        try {
            formatable.format(message)
            return true
        } catch (e: Exception) {
            return false
        } finally {
            formatable.close()
        }
    }

    /** Reads the tag back and compares the stored URI with what we wrote. */
    private fun verify(tag: Tag, expectedUrl: String, successMessage: String): WriteResult {
        val ndef = Ndef.get(tag)
            ?: return WriteResult(false, "كُتبت الشريحة لكن تعذّرت إعادة قراءتها للتحقق.")
        ndef.connect()
        try {
            val stored = NfcUtils.extractFirstUri(ndef.queryNdefMessage())
            val matches = stored != null && normalize(stored) == normalize(expectedUrl)
            return if (matches) {
                WriteResult(true, successMessage)
            } else {
                WriteResult(
                    false,
                    "تمت الكتابة لكن القيمة المقروءة لا تطابق المطلوب (قُرئ: ${stored ?: "لا شيء"}). " +
                        "أبعد الهاتف قليلاً عن الشريحة وأعد المحاولة.",
                )
            }
        } finally {
            ndef.close()
        }
    }

    private fun normalize(url: String): String = url.trim().trimEnd('/')

    /** Reads the first URI record from any NDEF tag (for the Read-tag tool). */
    fun readTagInfo(tag: Tag): String {
        val ndef = Ndef.get(tag)
            ?: return "هذه الشريحة ليست NDEF (لا تحتوي رسالة NDEF مقروءة)."
        ndef.connect()
        try {
            val message = ndef.queryNdefMessage()
            ndef.close()
            val uri = NfcUtils.extractFirstUri(message)
            return buildString {
                append(NfcUtils.describe(message))
                if (uri != null) {
                    append("\n\nالرابط المستخرج:\n").append(uri)
                    if (uri.startsWith(ZallUrls.profileUrl("").substringBefore("/u/"))) {
                        append("\n\nهذا رابط بروفايل ZAll — افتحه في المتصفح لعرض الصفحة العامة.")
                    }
                }
            }
        } catch (e: Exception) {
            return "تعذّرت قراءة الشريحة: ${e.message}"
        }
    }
}
