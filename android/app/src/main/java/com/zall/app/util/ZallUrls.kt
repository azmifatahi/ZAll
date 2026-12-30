package com.zall.app.util

import com.zall.app.BuildConfig

/**
 * Pure URL builders (unit-testable on the JVM — no android.* imports).
 *
 * The single most important rule of ZAll: NFC tags and HCE only ever carry
 * the PUBLIC profile URL. No personal/banking data ever goes on a tag.
 */
object ZallUrls {

    /** https://DOMAIN/u/{username} — DOMAIN comes from PUBLIC_BASE_URL. */
    fun profileUrl(username: String, base: String = BuildConfig.PUBLIC_BASE_URL): String =
        base.trimEnd('/') + "/u/" + username.trim()

    /** wa.me expects digits only, international format (no '+', no spaces). */
    fun whatsappUrl(phone: String): String {
        val digits = phone.filter { it.isDigit() }.removePrefix("00")
        return "https://wa.me/$digits"
    }

    fun telUrl(phone: String): String =
        "tel:" + phone.filter { it.isDigit() || it == '+' }

    /** Username rules enforced by the DB CHECK: ^[a-z0-9_]{3,30}$ */
    fun isValidUsername(username: String): Boolean =
        Regex("^[a-z0-9_]{3,30}$").matches(username)
}
