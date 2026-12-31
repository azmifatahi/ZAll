package com.zall.app.data

import android.content.Context
import com.zall.app.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Supabase access layer (REST + Auth + Storage) over Ktor.
 *
 * Security model: requests carry the *anon* key as `apikey`, and the user's
 * access token as Bearer when acting as the owner. Postgres RLS decides what
 * each role may read/write — e.g. the anon role can ONLY read the
 * `public_profiles` view and the gated RPCs, never `profiles`/`bank_details`.
 * The service_role key is never used here (it must never ship in a client).
 */
class Backend(private val appContext: Context) {

    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val http = HttpClient(Android) {
        install(ContentNegotiation) { json(jsonConfig) }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
        }
        defaultRequest { header("apikey", anonKey) }
    }

    // ------------------------------------------------------------------ Auth

    suspend fun signIn(email: String, password: String): Session =
        authenticate("/auth/v1/token?grant_type=password", email, password)

    suspend fun signUp(email: String, password: String): Session {
        val session = runCatching {
            authenticate("/auth/v1/signup", email, password)
        }.getOrElse { e ->
            // Supabase returns 200 + user (no token) when email confirmation
            // is enabled — authenticate() maps that to this exception.
            throw e
        }
        return session
    }

    private suspend fun authenticate(path: String, email: String, password: String): Session {
        val resp = http.post("$baseUrl$path") {
            header(HttpHeaders.Authorization, "Bearer $anonKey")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("email", email)
                put("password", password)
            })
        }
        val text = resp.bodyAsText()
        val root = runCatching { jsonConfig.parseToJsonElement(text).jsonObject }.getOrNull()
        if (!resp.status.isSuccess()) {
            throw Exception(errorMessage(root) ?: "فشل تسجيل الدخول (${resp.status.value}).")
        }
        val token = root?.get("access_token")?.jsonPrimitive?.contentOrNull
            ?: throw EmailConfirmationRequired(
                "تم إنشاء الحساب بنجاح — افحص بريدك الإلكتروني لتأكيد الحساب ثم سجل الدخول.",
            )
        val refresh = root?.get("refresh_token")?.jsonPrimitive?.contentOrNull
        val (userId, userEmail) = fetchUser(token)
        return Session(
            userId = userId,
            email = userEmail.ifBlank { email },
            accessToken = token,
            refreshToken = refresh,
        )
    }

    /**
     * Supabase Google OAuth URL (PKCE). This browser-based flow needs NO
     * Google Android client and NO SHA-1 registration: Google is configured
     * once, server-side, in Supabase (Auth -> Providers -> Google) using a
     * Web OAuth client. After consent, Google/Supabase redirects the browser
     * to zall://auth-callback?code=... which MainActivity handles.
     */
    fun googleAuthUrl(codeChallenge: String): String {
        val redirect = URLEncoder.encode("zall://auth-callback", "UTF-8")
        return "$baseUrl/auth/v1/authorize?provider=google" +
            "&redirect_to=$redirect" +
            "&code_challenge=$codeChallenge&code_challenge_method=s256"
    }

    suspend fun exchangePkceCode(code: String, verifier: String): Session {
        val resp = http.post("$baseUrl/auth/v1/token?grant_type=pkce") {
            header(HttpHeaders.Authorization, "Bearer $anonKey")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("auth_code", code)
                put("code_verifier", verifier)
            })
        }
        val text = resp.bodyAsText()
        val root = runCatching { jsonConfig.parseToJsonElement(text).jsonObject }.getOrNull()
        if (!resp.status.isSuccess()) {
            throw Exception(errorMessage(root) ?: "فشل إكمال تسجيل الدخول بجوجل (${resp.status.value}).")
        }
        val token = root?.get("access_token")?.jsonPrimitive?.contentOrNull
            ?: throw Exception("لم يتم الحصول على جلسة صالحة من جوجل.")
        val refresh = root?.get("refresh_token")?.jsonPrimitive?.contentOrNull
        val (userId, userEmail) = fetchUser(token)
        return Session(
            userId = userId,
            email = userEmail,
            accessToken = token,
            refreshToken = refresh,
        )
    }

    // ----------------------------------------------------------- Auto-update

    /** Reads version.json from the rolling GitHub Release (latest-android). */
    suspend fun fetchLatestVersionCode(): Int? {
        val text = http.get(APK_VERSION_URL).bodyAsText()
        val root = runCatching { jsonConfig.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return null
        return root["versionCode"]?.jsonPrimitive?.intOrNull
    }

    /** versionCode + versionName from the same version.json (for update UI). */
    suspend fun fetchLatestVersionInfo(): Pair<Int?, String?> {
        val text = http.get(APK_VERSION_URL).bodyAsText()
        val root = runCatching { jsonConfig.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return null to null
        return root["versionCode"]?.jsonPrimitive?.intOrNull to
            root["versionName"]?.jsonPrimitive?.contentOrNull
    }

    /**
     * Downloads the APK inside the app (streaming, with % progress) so the
     * auto-updatenever kicks the user out to a browser. Follows the GitHub
     * Release redirect to the signed asset URL.
     */
    suspend fun downloadApkWithProgress(url: String, dest: File, onProgress: (Int) -> Unit) {
        withContext(Dispatchers.IO) {
            dest.parentFile?.mkdirs()
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 180_000
                instanceFollowRedirects = true
            }
            try {
                conn.connect()
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    dest.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                            }
                        }
                    }
                }
                onProgress(100)
            } finally {
                conn.disconnect()
            }
        }
    }

    // ------------------------------------------------- transfer receipts (owner)

    suspend fun getTransfers(token: String, userId: String): List<TransferReceiptDto> =
        http.get("$baseUrl/rest/v1/transfer_receipts?profile_id=eq.$userId&order=created_at.desc&limit=300") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    /** Transfers I sent to other ZAll users (outgoing side of the ledger). */
    suspend fun getSentTransfers(token: String, userId: String): List<TransferReceiptDto> =
        http.get("$baseUrl/rest/v1/transfer_receipts?sender_user_id=eq.$userId&order=created_at.desc&limit=300") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    /** Auto-match/search: find a ZAll user by account, IBAN, phone or name. */
    suspend fun findRecipient(token: String, query: String): List<TransferRecipientDto> =
        http.post("$baseUrl/rest/v1/rpc/find_transfer_recipient") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("p_query", query) })
        }.body()

    /**
     * Inserts a sent transfer and fires the automatic WhatsApp alert
     * (Edge Function transfer-notify). Returns the new row id.
     */
    suspend fun submitTransfer(
        token: String,
        recipientProfileId: String,
        senderUserId: String,
        senderName: String,
        amount: String,
        note: String?,
        receiptUrl: String,
        recipientName: String?,
        recipientAccount: String?,
    ): String? {
        // Client-generated id + return=minimal: asking PostgREST to return
        // the row makes Postgres apply SELECT policies to it (42501 trap
        // for rows the caller cannot see). We already know the id.
        val newId = java.util.UUID.randomUUID().toString()
        val resp = http.post("$baseUrl/rest/v1/transfer_receipts") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("id", newId)
                put("profile_id", recipientProfileId)
                put("sender_user_id", senderUserId)
                put("sender_name", senderName)
                put("amount", amount)
                put("note", note)
                put("receipt_url", receiptUrl)
                put("recipient_name", recipientName)
                put("recipient_account", recipientAccount)
            })
        }
        if (!resp.status.isSuccess()) {
            throw Exception("فشل إرسال التحويل (${resp.status.value}): ${resp.bodyAsText().take(300)}")
        }
        notifyTransfer(newId)
        return newId
    }

    /** Fire-and-forget automatic WhatsApp notification to the recipient. */
    private suspend fun notifyTransfer(transferId: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                http.post("$baseUrl/functions/v1/transfer-notify") {
                    header(HttpHeaders.Authorization, "Bearer $anonKey")
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject { put("transfer_id", transferId) })
                }
            }
        }
    }

    suspend fun markTransferSeen(token: String, receiptId: String) {
        val resp = http.patch("$baseUrl/rest/v1/transfer_receipts?id=eq.$receiptId") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("seen", true) })
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    suspend fun deleteTransfer(token: String, receiptId: String) {
        val resp = http.delete("$baseUrl/rest/v1/transfer_receipts?id=eq.$receiptId") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    companion object {
        const val APK_DOWNLOAD_URL =
            "https://github.com/azmifatahi/ZAll/releases/download/latest-android/zall-debug.apk"
        const val APK_VERSION_URL =
            "https://github.com/azmifatahi/ZAll/releases/download/latest-android/version.json"
    }

    private suspend fun fetchUser(token: String): Pair<String, String> {
        val resp = http.get("$baseUrl/auth/v1/user") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val root = jsonConfig.parseToJsonElement(resp.bodyAsText()).jsonObject
        val id = root["id"]?.jsonPrimitive?.contentOrNull
            ?: throw Exception("تعذر قراءة بيانات المستخدم من Supabase.")
        val email = root["email"]?.jsonPrimitive?.contentOrNull ?: ""
        return id to email
    }

    private fun errorMessage(obj: kotlinx.serialization.json.JsonObject?): String? =
        obj?.get("error_description")?.jsonPrimitive?.contentOrNull
            ?: obj?.get("msg")?.jsonPrimitive?.contentOrNull
            ?: obj?.get("message")?.jsonPrimitive?.contentOrNull

    // -------------------------------------------------------------- Profiles

    suspend fun getProfile(token: String, userId: String): ProfileDto? {
        val rows: List<ProfileDto> = http.get("$baseUrl/rest/v1/profiles?id=eq.$userId&limit=1") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()
        return rows.firstOrNull()
    }

    suspend fun upsertProfile(token: String, dto: ProfileDto): ProfileDto {
        val rows: List<ProfileDto> = http.post("$baseUrl/rest/v1/profiles?on_conflict=id") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "resolution=merge-duplicates,return=representation")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }.let { resp ->
            if (!resp.status.isSuccess()) throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
            resp.body()
        }
        return rows.first()
    }

    /** Single-column PATCH used for fast active-mode switching. */
    suspend fun setActiveMode(token: String, userId: String, slug: String) {
        val resp = http.patch("$baseUrl/rest/v1/profiles?id=eq.$userId") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("active_mode_slug", slug) })
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    // ------------------------------------------------------------------ Bank

    suspend fun getBank(token: String, userId: String): BankDto? {
        val rows: List<BankDto> =
            http.get("$baseUrl/rest/v1/bank_details?user_id=eq.$userId&limit=1") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.body()
        return rows.firstOrNull()
    }

    suspend fun upsertBank(token: String, dto: BankDto) {
        val resp = http.post("$baseUrl/rest/v1/bank_details?on_conflict=user_id") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    /**
     * Creates a temporary share token via RPC (owner only). The returned
     * token is appended to the public URL as ?t=... and expires server-side;
     * revocation/expiry is enforced by get_temp_bank_details in Postgres.
     */
    suspend fun createTempShare(token: String, minutes: Int): String {
        val resp = http.post("$baseUrl/rest/v1/rpc/create_temp_share") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("p_minutes", minutes) })
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
        return resp.bodyAsText().trim().trim('"')
    }

    // ------------------------------------------------------------------ Modes

    suspend fun getModes(token: String, userId: String): List<ShareModeDto> =
        http.get("$baseUrl/rest/v1/share_modes?user_id=eq.$userId&order=sort_order.asc") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    suspend fun upsertMode(token: String, dto: ShareModeDto) {
        val resp = http.post("$baseUrl/rest/v1/share_modes?on_conflict=user_id,slug") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    suspend fun deleteMode(token: String, modeId: String) {
        val resp = http.delete("$baseUrl/rest/v1/share_modes?id=eq.$modeId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    // ----------------------------------------------------------- Gallery/Files

    suspend fun getGallery(token: String, userId: String): List<GalleryItemDto> =
        http.get("$baseUrl/rest/v1/gallery_items?user_id=eq.$userId&order=sort_order.asc") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    suspend fun addGalleryItem(token: String, dto: GalleryItemDto) {
        val resp = http.post("$baseUrl/rest/v1/gallery_items") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    suspend fun deleteGalleryItem(token: String, itemId: String) {
        val resp = http.delete("$baseUrl/rest/v1/gallery_items?id=eq.$itemId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    suspend fun getFiles(token: String, userId: String): List<UserFileDto> =
        http.get("$baseUrl/rest/v1/user_files?user_id=eq.$userId&order=created_at.desc") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    suspend fun addFileRecord(token: String, dto: UserFileDto) {
        val resp = http.post("$baseUrl/rest/v1/user_files") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(dto)
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    suspend fun deleteFile(token: String, fileId: String) {
        val resp = http.delete("$baseUrl/rest/v1/user_files?id=eq.$fileId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        if (!resp.status.isSuccess()) {
            throw Exception("HTTP ${resp.status.value}: ${resp.bodyAsText().take(300)}")
        }
    }

    // ------------------------------------------------------------------ Stats

    suspend fun getViewEvents(token: String, userId: String): List<ViewEventDto> =
        http.get("$baseUrl/rest/v1/view_events?user_id=eq.$userId&order=viewed_at.desc&limit=200") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()

    // ---------------------------------------------------------------- Storage

    /**
     * Uploads raw bytes to a Supabase Storage bucket at {userId}/{uuid}.{ext}
     * and returns the public URL. Buckets + size/MIME limits are defined in
     * the SQL migration; storage RLS only allows writing into your own folder.
     */
    suspend fun uploadObject(
        token: String,
        userId: String,
        bucket: String,
        bytes: ByteArray,
        mimeType: String,
        extension: String,
    ): String {
        val path = "$userId/${java.util.UUID.randomUUID()}.$extension"
        val resp = http.post("$baseUrl/storage/v1/object/$bucket/$path") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("x-upsert", "true")
            header(HttpHeaders.ContentType, mimeType)
            setBody(bytes)
        }
        if (!resp.status.isSuccess()) {
            throw Exception("فشل الرفع (${resp.status.value}): ${resp.bodyAsText().take(200)}")
        }
        return "$baseUrl/storage/v1/object/public/$bucket/$path"
    }

    fun mimeForExtension(ext: String): String = when (ext.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "pdf" -> "application/pdf"
        else -> "application/octet-stream"
    }

    fun extensionForMime(mime: String?): String = when (mime) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "application/pdf" -> "pdf"
        else -> "bin"
    }
}
