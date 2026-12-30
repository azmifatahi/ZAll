package com.zall.app.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import com.zall.app.BuildConfig
import com.zall.app.data.SessionStore

/**
 * Host Card Emulation (HCE) service — Android-to-Android NFC sharing.
 *
 * When another NFC device taps this phone, the reader SELECTs the NFC Forum
 * NDEF Tag Application (AID D2 76 00 00 85 01 01), reads the Capability
 * Container (file E103) and then the NDEF file (E104). We answer those APDUs
 * with a single URI record containing the owner's PUBLIC profile URL —
 * exactly like a physical NTAG sticker, but emulated in software.
 *
 * CRITICAL DESIGN RULES:
 *  1. Only the public URL is ever broadcast. No name/phone/bank data leaves
 *     the device over NFC (any reader in range could harvest it).
 *  2. processCommandApdu() must be FAST and allocation-light: the reader has
 *     a short timeout. The URL is pre-cached in SharedPreferences
 *     ("zall_nfc"/"profile_url") by the UI layer whenever the profile or the
 *     active share mode changes — no network/DB work happens here.
 *
 * iOS LIMITATION (documented in-app too): iPhones do NOT allow third-party
 * apps to emulate cards/tags for phone-to-phone NFC (HCE is blocked by the
 * platform). iPhones CAN read physical NDEF tags and open the URL, and QR
 * always works — which is why the app shows a QR wherever HCE is offered.
 * Likewise, on the Android side the peer normally needs an NFC reader
 * context (our own app opened in reader mode, or the system's tag dispatch);
 * exchanging with a locked/closed peer phone is not reliable. Physical tags
 * and QR remain the guaranteed paths; HCE is a best-effort convenience.
 */
class ProfileHostService : HostApduService() {

    private var selectedFile: Int = FILE_NONE

    /**
     * API 31+ entry point (the abstract method in the API 35 stub).
     * The peer/framework dispatches by method signature at runtime.
     */
    override fun processCommandApdu(apdu: ByteArray, extras: Bundle?): ByteArray =
        handleSafely(apdu)

    /**
     * Pre-API 31 entry point kept WITHOUT `override` on purpose: the API 35
     * stub no longer declares the 1-arg method, but on devices running
     * API < 31 the framework dispatches it virtually by signature — this
     * method has the exact descriptor, so it is picked up there too.
     */
    @Suppress("unused")
    fun processCommandApdu(commandApdu: ByteArray): ByteArray =
        handleSafely(commandApdu)

    private fun handleSafely(apdu: ByteArray): ByteArray {
        return try {
            handle(apdu)
        } catch (e: Exception) {
            // Never crash the NFC stack on a malformed APDU.
            status(0x6F, 0x00)
        }
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = FILE_NONE
    }

    private fun handle(apdu: ByteArray): ByteArray {
        if (apdu.size < 4) return status(0x67, 0x00) // wrong length
        val cla = apdu[0].toInt() and 0xFF
        val ins = apdu[1].toInt() and 0xFF
        val p1 = apdu[2].toInt() and 0xFF
        val p2 = apdu[3].toInt() and 0xFF
        if (cla != 0x00) return status(0x6E, 0x00) // CLA not supported

        return when (ins) {
            INS_SELECT -> handleSelect(apdu, p1, p2)
            INS_READ_BINARY -> handleReadBinary(apdu, p1, p2)
            else -> status(0x6A, 0x86) // instruction not supported
        }
    }

    private fun handleSelect(apdu: ByteArray, p1: Int, p2: Int): ByteArray {
        // P1=0x04 -> SELECT by dfName (application AID); P1=0x00 -> by file id.
        val data = extractData(apdu) ?: return status(0x67, 0x00)
        return if (p1 == 0x04) {
            if (data.contentEquals(NDEF_APPLICATION_AID)) {
                selectedFile = FILE_NONE
                ok()
            } else {
                status(0x6A, 0x82) // application not found
            }
        } else {
            if (data.size < 2) return status(0x67, 0x00)
            val fileId = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
            when (fileId) {
                FILE_CC, FILE_NDEF -> {
                    selectedFile = fileId
                    ok()
                }
                else -> status(0x6A, 0x82) // file not found
            }
        }
    }

    private fun handleReadBinary(apdu: ByteArray, p1: Int, p2: Int): ByteArray {
        val file = when (selectedFile) {
            FILE_CC -> capabilityContainer()
            FILE_NDEF -> ndefFile()
            else -> return status(0x69, 0x86) // no file selected
        }
        val offset = (p1 shl 8) or p2
        if (offset >= file.size) return status(0x6B, 0x00) // end reached (EOF)
        val le = if (apdu.size > 4) apdu[apdu.size - 1].toInt() and 0xFF else 0
        val maxLen = if (le == 0) 256 else le
        val end = minOf(file.size, offset + maxLen)
        return ok(file.copyOfRange(offset, end))
    }

    /** Data field of a short APDU: CLA INS P1 P2 Lc DATA [Le]. */
    private fun extractData(apdu: ByteArray): ByteArray? {
        if (apdu.size < 5) return null
        val lc = apdu[4].toInt() and 0xFF
        if (apdu.size < 5 + lc) return null
        return apdu.copyOfRange(5, 5 + lc)
    }

    /**
     * Capability Container (file E103), 15 bytes:
     *   CCLEN(2)=0x000F | MappingVersion(1)=0x20 | MLe(2)=0x00FF | MLc(2)=0x00FF
     *   NDEF file control TLV: tag 0x34, len 0x04, FileID E104, MaxNDEF size(2)
     *   Access: read=0x00, write=0x00 (write access control unused by readers)
     */
    private fun capabilityContainer(): ByteArray {
        val maxNdef = ndefFile().size and 0xFFFF
        return byteArrayOf(
            0x00, 0x0F,
            0x20,
            0x00, 0xFF.toByte(),
            0x00, 0xFF.toByte(),
            0x34, 0x04,
            0xE1.toByte(), 0x04,
            (maxNdef shr 8).toByte(), (maxNdef and 0xFF).toByte(),
            0x00, 0x00,
        )
    }

    /**
     * NDEF file (E104): NLEN(2, big-endian length of the NDEF message)
     * followed by the NDEF message bytes (one URI record).
     */
    private fun ndefFile(): ByteArray {
        val url = cachedProfileUrl()
        val message = NfcTagWriter.buildUriMessage(url).toByteArray()
        val out = ByteArray(2 + message.size)
        out[0] = (message.size shr 8).toByte()
        out[1] = (message.size and 0xFF).toByte()
        System.arraycopy(message, 0, out, 2, message.size)
        return out
    }

    private fun cachedProfileUrl(): String {
        val prefs = getSharedPreferences("zall_nfc", MODE_PRIVATE)
        return prefs.getString(SessionStore.KEY_NFC_URL, null)
            ?: (BuildConfig.PUBLIC_BASE_URL.trimEnd('/') + "/u/")
    }

    private fun ok(data: ByteArray = ByteArray(0)): ByteArray =
        data + byteArrayOf(0x90.toByte(), 0x00)

    private fun status(sw1: Int, sw2: Int): ByteArray =
        byteArrayOf(sw1.toByte(), sw2.toByte())

    companion object {
        private const val INS_SELECT = 0xA4
        private const val INS_READ_BINARY = 0xB0

        private const val FILE_NONE = -1
        private const val FILE_CC = 0xE103
        private const val FILE_NDEF = 0xE104

        // NFC Forum NDEF Tag Application AID
        private val NDEF_APPLICATION_AID = byteArrayOf(
            0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01,
        )
    }
}
