package com.zall.app.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.nio.charset.StandardCharsets

/**
 * NDEF parsing helpers shared by tag reading and the HCE service.
 *
 * IMPORTANT REALITY CHECK (also documented in-app and in docs/SETUP.md):
 *  - Physical NDEF tags (e.g. NTAG215 stickers): readable by Android AND by
 *    iPhone (CoreNFC) — tapping opens the URI in the browser. This is the
 *    most compatible path.
 *  - HCE phone-to-phone broadcast works Android-to-Android when the screen
 *    is unlocked and both NFC radios are on. iOS blocks third-party HCE
 *    entirely, so on iPhone the fallback is QR (always shown in the app).
 * In all cases the tag/air payload is ONLY the public profile URL
 * (https://DOMAIN/u/{username}) — never photos, files, or bank data.
 */
object NfcUtils {

    /** Extracts the first URI record from an NDEF message, or null. */
    fun extractFirstUri(message: NdefMessage?): String? {
        if (message == null) return null
        for (record in message.records) {
            if (record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                record.type.contentEquals(NdefRecord.RTD_URI)
            ) {
                // NdefRecord.toUri() applies the RTD_URI prefix compression.
                val uri = record.toUri() ?: continue
                return uri.toString()
            }
        }
        return null
    }

    /** Human-readable dump of every record — used by the "Read tag" screen. */
    fun describe(message: NdefMessage?): String {
        if (message == null) return "لا توجد رسالة NDEF على هذه الشريحة."
        val sb = StringBuilder()
        message.records.forEachIndexed { index, record ->
            sb.append("سجل ${index + 1}: ")
            when {
                record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                    record.type.contentEquals(NdefRecord.RTD_URI) -> {
                    sb.append("رابط URI → ").append(record.toUri()?.toString() ?: "(غير مقروء)")
                }

                record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                    record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
                    sb.append("نص → ").append(decodeTextRecord(record))
                }

                else -> {
                    val typeStr = runCatching { String(record.type, StandardCharsets.UTF_8) }
                        .getOrDefault("?")
                    sb.append("بيانات (TNF=${record.tnf}, type=$typeStr, ${record.payload.size} بايت)")
                }
            }
            sb.append("\n")
        }
        return sb.toString().trim()
    }

    private fun decodeTextRecord(record: NdefRecord): String {
        val payload = record.payload
        if (payload.isEmpty()) return ""
        val utf16 = (payload[0].toInt() and 0x80) != 0
        val langLen = payload[0].toInt() and 0x3F
        val charset = if (utf16) StandardCharsets.UTF_16 else StandardCharsets.UTF_8
        val from = 1 + langLen
        if (from >= payload.size) return ""
        return String(payload, from, payload.size - from, charset)
    }

    /** Connects to a tag's Ndef tech if present, else formats it if possible. */
    fun connectNdef(tag: Tag): Ndef? {
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.connect()
            return ndef
        }
        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            // Fresh blank tag: format with an empty message, close, reconnect.
            formatable.connect()
            try {
                formatable.format(NdefMessage(arrayOf()))
            } finally {
                formatable.close()
            }
            val reformatted = Ndef.get(tag)
            if (reformatted != null) {
                reformatted.connect()
                return reformatted
            }
        }
        return null
    }
}
