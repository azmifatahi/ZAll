package com.zall.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Local auth session (persisted in SharedPreferences — see SessionStore). */
data class Session(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String? = null,
)

/** Thrown when Supabase signup succeeds but email confirmation is required
 *  (no access token returned, per project Auth settings). */
class EmailConfirmationRequired(message: String) : Exception(message)

/**
 * Row of public.profiles. Field names map 1:1 to the SQL schema in
 * supabase/migrations/001_zall_schema.sql.
 */
@Serializable
data class ProfileDto(
    val id: String,
    var username: String = "",
    @SerialName("display_name") var displayName: String = "",
    var bio: String = "",
    @SerialName("avatar_url") var avatarUrl: String? = null,
    @SerialName("cover_url") var coverUrl: String? = null,
    var whatsapp: String? = null,
    var phone: String? = null,
    @SerialName("public_email") var publicEmail: String? = null,
    @SerialName("location_label") var locationLabel: String? = null,
    @SerialName("location_url") var locationUrl: String? = null,
    var instagram: String? = null,
    @SerialName("x_handle") var xHandle: String? = null,
    var linkedin: String? = null,
    var facebook: String? = null,
    var telegram: String? = null,
    var website: String? = null,
    @SerialName("show_phone") var showPhone: Boolean = true,
    @SerialName("show_whatsapp") var showWhatsapp: Boolean = true,
    @SerialName("show_location") var showLocation: Boolean = true,
    @SerialName("show_socials") var showSocials: Boolean = true,
    @SerialName("show_gallery") var showGallery: Boolean = true,
    @SerialName("show_files") var showFiles: Boolean = true,
    /** "hidden" | "temp_link" | "public" — see bank_details RLS/RPC design. */
    @SerialName("bank_reveal_mode") var bankRevealMode: String = "hidden",
    @SerialName("active_mode_slug") var activeModeSlug: String = "personal",
    @SerialName("view_count") val viewCount: Long = 0,
)

@Serializable
data class BankDto(
    @SerialName("user_id") val userId: String,
    /** "bank" | "wallet" — see Providers catalog / migration 003 */
    @SerialName("kind") var kind: String = "bank",
    @SerialName("provider") var provider: String? = null,
    @SerialName("bank_name") var bankName: String? = null,
    @SerialName("account_holder") var accountHolder: String? = null,
    @SerialName("account_number") var accountNumber: String? = null,
    var iban: String? = null,
    @SerialName("swift_code") var swiftCode: String? = null,
    var notes: String? = null,
)


@Serializable
data class TransferReceiptDto(
    val id: String = "",
    @SerialName("profile_id") val profileId: String = "",
    /** ZAll user who sent it (null when a public-page visitor uploaded). */
    @SerialName("sender_user_id") val senderUserId: String? = null,
    @SerialName("sender_name") val senderName: String = "",
    val amount: String = "",
    val note: String? = null,
    @SerialName("receipt_url") val receiptUrl: String = "",
    val seen: Boolean = false,
    /** Destination name shown on the receipt — auto-checked by trigger. */
    @SerialName("recipient_name") val recipientName: String? = null,
    /** Destination account/IBAN/phone shown on the receipt. */
    @SerialName("recipient_account") val recipientAccount: String? = null,
    /** "matched" | "unmatched" | "unknown" — computed server-side. */
    @SerialName("match_status") val matchStatus: String = "unknown",
    /** Numeric amount parsed server-side (for totals/reports). */
    @SerialName("amount_value") val amountValue: Double? = null,
    @SerialName("created_at") val createdAt: String = "",
)

/** One row of the find_transfer_recipient RPC (auto-match / user search). */
@Serializable
data class TransferRecipientDto(
    @SerialName("profile_id") val profileId: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("bank_kind") val bankKind: String? = null,
    @SerialName("bank_provider") val bankProvider: String? = null,
    @SerialName("matched_on") val matchedOn: String = "",
)

@Serializable
data class ShareModeDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String? = null,
    val slug: String,
    var title: String = "",
    var description: String = "",
    @SerialName("visible_fields") var visibleFields: Map<String, Boolean> = emptyMap(),
    @SerialName("is_default") var isDefault: Boolean = false,
    @SerialName("sort_order") var sortOrder: Int = 0,
) {
    fun visible(key: String): Boolean = visibleFields[key] ?: true
}

@Serializable
data class GalleryItemDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("image_url") val imageUrl: String,
    val caption: String = "",
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class UserFileDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("file_name") val fileName: String,
    @SerialName("file_url") val fileUrl: String,
    @SerialName("file_type") val fileType: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
)

@Serializable
data class ViewEventDto(
    val id: Long = 0,
    @SerialName("user_id") val userId: String? = null,
    val username: String? = null,
    val referrer: String? = null,
    @SerialName("viewed_at") val viewedAt: String? = null,
)
