package com.zall.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.nfc.Tag
import android.provider.OpenableColumns
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import com.zall.app.data.Backend
import com.zall.app.data.BankDto
import com.zall.app.data.EmailConfirmationRequired
import com.zall.app.data.ProfileDto
import com.zall.app.data.Session
import com.zall.app.data.SessionStore
import com.zall.app.data.ShareModeDto
import com.zall.app.data.TransferReceiptDto
import com.zall.app.data.TransferRecipientDto
import com.zall.app.data.UserFileDto
import com.zall.app.BuildConfig
import com.zall.app.nfc.NfcTagWriter
import com.zall.app.ui.theme.ThemeMode
import com.zall.app.util.ZallUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

enum class NfcAction { WRITE, READ }

/**
 * Single-app ViewModel (MVVM): owns session, profile, bank, modes, gallery,
 * files and stats; all IO goes through [Backend]. UI screens stay dumb and
 * render this state. Errors surface via callbacks (inline text) or [message]
 * (snackbar) so nothing fails silently.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SessionStore(application)
    private val backend = Backend(application)

    private val _session = MutableStateFlow<Session?>(store.loadSession())
    val session: StateFlow<Session?> = _session

    private val _profile = MutableStateFlow<ProfileDto?>(null)
    val profile: StateFlow<ProfileDto?> = _profile

    private val _bank = MutableStateFlow<BankDto?>(null)
    val bank: StateFlow<BankDto?> = _bank

    private val _modes = MutableStateFlow<List<ShareModeDto>>(emptyList())
    val modes: StateFlow<List<ShareModeDto>> = _modes

    private val _gallery = MutableStateFlow<List<com.zall.app.data.GalleryItemDto>>(emptyList())
    val gallery: StateFlow<List<com.zall.app.data.GalleryItemDto>> = _gallery

    private val _files = MutableStateFlow<List<UserFileDto>>(emptyList())
    val files: StateFlow<List<UserFileDto>> = _files

    private val _viewEvents = MutableStateFlow<List<com.zall.app.data.ViewEventDto>>(emptyList())
    val viewEvents: StateFlow<List<com.zall.app.data.ViewEventDto>> = _viewEvents

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _pendingNfcAction = MutableStateFlow<NfcAction?>(null)
    val pendingNfcAction: StateFlow<NfcAction?> = _pendingNfcAction

    private val _nfcReadResult = MutableStateFlow<String?>(null)
    val nfcReadResult: StateFlow<String?> = _nfcReadResult

    // Appearance (Settings): SYSTEM follows the phone's day/night setting.
    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(store.loadThemeMode()) }.getOrDefault(ThemeMode.SYSTEM),
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode.name)
        _themeMode.value = mode
    }

    // Auto-update (rolling GitHub Release latest-android)
    private val _updateAvailable = MutableStateFlow(false)
    val updateAvailable: StateFlow<Boolean> = _updateAvailable

    private val _checkingUpdate = MutableStateFlow(false)
    val checkingUpdate: StateFlow<Boolean> = _checkingUpdate

    fun checkForUpdate(manual: Boolean) {
        if (_checkingUpdate.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _checkingUpdate.value = true
            try {
                val (remote, remoteName) = backend.fetchLatestVersionInfo()
                _latestVersionName.value = remoteName
                if (remote != null && remote > BuildConfig.VERSION_CODE) {
                    _updateAvailable.value = true
                    _message.value = "يتوفر تحديث جديد للتطبيق — راجعه من «المزيد ← التحديثات»"
                } else if (manual) {
                    _message.value = if (remote == null) {
                        "تعذر التحقق من التحديثات الآن (تحقق من الإنترنت)"
                    } else {
                        "أنت تستخدم أحدث نسخة من ZAll"
                    }
                }
            } catch (e: Exception) {
                if (manual) _message.value = "تعذر التحقق من التحديثات: ${e.message}"
            } finally {
                _checkingUpdate.value = false
            }
        }
    }


    // ------------------------------------------------- in-app update download
    // Downloads the new APK into the app cache with progress, then hands it
    // to the system installer — the user never leaves the app.
    private val _updateProgress = MutableStateFlow<Int?>(null)
    val updateProgress: StateFlow<Int?> = _updateProgress

    private val _updateReadyToInstall = MutableStateFlow(false)
    val updateReadyToInstall: StateFlow<Boolean> = _updateReadyToInstall

    private val _latestVersionName = MutableStateFlow<String?>(null)
    val latestVersionName: StateFlow<String?> = _latestVersionName

    private fun downloadedApkFile(): File =
        File(getApplication<Application>().cacheDir, "updates/zall-latest.apk")

    fun downloadUpdateInApp() {
        if (_updateProgress.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            _updateProgress.value = 0
            _updateReadyToInstall.value = false
            try {
                backend.downloadApkWithProgress(Backend.APK_DOWNLOAD_URL, downloadedApkFile()) { pct ->
                    _updateProgress.value = pct
                }
                _updateReadyToInstall.value = true
                _message.value = "اكتمل تحميل التحديث — اضغط «تثبيت التحديث» لإكماله"
            } catch (e: Exception) {
                _message.value = "فشل تحميل التحديث: ${e.message}"
            } finally {
                _updateProgress.value = null
            }
        }
    }

    fun installDownloadedUpdate() {
        val ctx = getApplication<Application>()
        val file = downloadedApkFile()
        if (!file.exists()) {
            downloadUpdateInApp()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(intent)
        } catch (e: Exception) {
            _message.value = "تعذر فتح المثبّت (${e.message}) — من إعدادات الهاتف فعّل «تثبيت التطبيقات غير المعروفة» لتطبيق ZAll ثم حاول مجدداً"
        }
    }

    // ------------------------------------------------- incoming transfer receipts
    private val _transfers = MutableStateFlow<List<TransferReceiptDto>>(emptyList())
    val transfers: StateFlow<List<TransferReceiptDto>> = _transfers

    private val _unreadTransfers = MutableStateFlow(0)
    val unreadTransfers: StateFlow<Int> = _unreadTransfers

    private fun publishTransfers(rows: List<TransferReceiptDto>) {
        _transfers.value = rows
        _unreadTransfers.value = rows.count { !it.seen }
    }

    fun refreshTransfers() {
        val s = _session.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backend.getTransfers(s.accessToken, s.userId) }
                .onSuccess { publishTransfers(it) }
        }
    }

    fun markTransferSeen(receiptId: String) {
        val s = _session.value ?: return
        publishTransfers(_transfers.value.map { if (it.id == receiptId) it.copy(seen = true) else it })
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backend.markTransferSeen(s.accessToken, receiptId) }
        }
    }

    fun deleteTransfer(receiptId: String) {
        val s = _session.value ?: return
        publishTransfers(_transfers.value.filter { it.id != receiptId })
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backend.deleteTransfer(s.accessToken, receiptId) }
        }
    }

    // ------------------------------------------------- outgoing transfers + sending
    private val _sentTransfers = MutableStateFlow<List<TransferReceiptDto>>(emptyList())
    val sentTransfers: StateFlow<List<TransferReceiptDto>> = _sentTransfers

    private val _recipientHits = MutableStateFlow<List<TransferRecipientDto>>(emptyList())
    val recipientHits: StateFlow<List<TransferRecipientDto>> = _recipientHits

    private val _searchingRecipient = MutableStateFlow(false)
    val searchingRecipient: StateFlow<Boolean> = _searchingRecipient

    private val _sendingTransfer = MutableStateFlow(false)
    val sendingTransfer: StateFlow<Boolean> = _sendingTransfer

    fun refreshSentTransfers() {
        val s = _session.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { backend.getSentTransfers(s.accessToken, s.userId) }
                .onSuccess { _sentTransfers.value = it }
        }
    }

    /** Auto-match / search a ZAll user by account, IBAN, phone, username or name. */
    fun searchRecipient(query: String) {
        val s = _session.value ?: return
        val q = query.trim()
        if (q.length < 2) {
            _recipientHits.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _searchingRecipient.value = true
            runCatching { backend.findRecipient(s.accessToken, q) }
                .onSuccess { _recipientHits.value = it }
                .onFailure { _recipientHits.value = emptyList() }
            _searchingRecipient.value = false
        }
    }

    fun clearRecipientHits() {
        _recipientHits.value = emptyList()
    }

    /**
     * Sends a transfer to a chosen ZAll user: compresses + uploads the
     * receipt image into THEIR receipts folder, inserts the ledger row
     * (server auto-matches the data and fires the WhatsApp alert), then
     * refreshes my outgoing list.
     */
    fun sendTransferToUser(
        recipient: TransferRecipientDto,
        amount: String,
        note: String?,
        recipientName: String?,
        recipientAccount: String?,
        receiptUri: Uri,
    ) {
        val s = _session.value ?: return
        if (amount.isBlank()) return
        viewModelScope.launch {
            _sendingTransfer.value = true
            try {
                val isPdf = getApplication<Application>().contentResolver.getType(receiptUri)
                    ?.contains("pdf") == true
                val bytes = if (isPdf) readUri(receiptUri).first else compressImage(receiptUri)
                val url = backend.uploadObject(
                    token = s.accessToken,
                    userId = recipient.profileId, // receipts bucket: <profile_id>/<uuid>
                    bucket = "receipts",
                    bytes = bytes,
                    mimeType = if (isPdf) "application/pdf" else "image/jpeg",
                    extension = if (isPdf) "pdf" else "jpg",
                )
                backend.submitTransfer(
                    token = s.accessToken,
                    recipientProfileId = recipient.profileId,
                    senderUserId = s.userId,
                    senderName = _profile.value?.displayName?.takeIf { it.isNotBlank() }
                        ?: s.email.substringBefore("@"),
                    amount = amount.trim(),
                    note = note?.takeIf { it.isNotBlank() },
                    receiptUrl = url,
                    recipientName = recipientName?.takeIf { it.isNotBlank() },
                    recipientAccount = recipientAccount?.takeIf { it.isNotBlank() },
                )
                _message.value = "تم إرسال التحويل — وصل المستلم داخل تطبيقه مع إشعار واتساب تلقائي"
                refreshSentTransfers()
            } catch (e: Exception) {
                _message.value = "فشل إرسال التحويل: ${e.message}"
            } finally {
                _sendingTransfer.value = false
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    // ------------------------------------------------------------------- Auth

    fun login(email: String, password: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val s = backend.signIn(email.trim(), password)
                store.saveSession(s)
                _session.value = s
                loadAll()
            } catch (e: Exception) {
                onError(e.message ?: "فشل تسجيل الدخول")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun register(email: String, password: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val s = backend.signUp(email.trim(), password)
                store.saveSession(s)
                _session.value = s
                loadAll()
            } catch (e: EmailConfirmationRequired) {
                onError(e.message ?: "أكّد بريدك ثم سجل الدخول")
            } catch (e: Exception) {
                onError(e.message ?: "فشل إنشاء الحساب")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun logout() {
        store.clearSession()
        _session.value = null
        _profile.value = null
        _bank.value = null
        _modes.value = emptyList()
        _gallery.value = emptyList()
        _files.value = emptyList()
        _viewEvents.value = emptyList()
    }

    // --------------------------------------------------------- Google sign-in

    /**
     * Starts Google sign-in (PKCE + browser). The returned URL is opened in
     * the browser/Custom Tab; after consent the browser returns to
     * zall://auth-callback?code=... and [handleGoogleCallback] finishes it.
     * No Google Android client ID or SHA-1 is needed for this flow — the
     * Google Web client is configured in Supabase Auth providers.
     */
    fun startGoogleSignIn(onUrl: (String?, String?) -> Unit) {
        try {
            val raw = ByteArray(32)
            SecureRandom().nextBytes(raw)
            val verifier = Base64.encodeToString(
                raw, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.toByteArray(StandardCharsets.UTF_8))
            val challenge = Base64.encodeToString(
                digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            store.saveOAuthVerifier(verifier)
            onUrl(backend.googleAuthUrl(challenge), null)
        } catch (e: Exception) {
            onUrl(null, e.message ?: "تعذر بدء تسجيل الدخول بجوجل")
        }
    }

    fun handleGoogleCallback(code: String) {
        val verifier = store.loadOAuthVerifier()
        if (verifier.isNullOrBlank()) {
            _message.value = "انتهت محاولة تسجيل الدخول بجوجل — حاول مرة أخرى من شاشة الدخول"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val s = backend.exchangePkceCode(code, verifier)
                store.saveSession(s)
                _session.value = s
                _message.value = "تم تسجيل الدخول بنجاح (${s.email})"
                loadAll()
            } catch (e: Exception) {
                // Most common cause: Google provider not configured yet in
                // Supabase (Auth -> Providers -> Google needs Web client
                // ID + Secret from Google Cloud Console).
                _message.value = "فشل إكمال تسجيل الدخول بجوجل: ${e.message}"
            } finally {
                store.saveOAuthVerifier(null)
                _isLoading.value = false
            }
        }
    }

    // ------------------------------------------------------------------ Load

    fun loadAll() {
        val s = _session.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val p = backend.getProfile(s.accessToken, s.userId)
                // First run: keep a local draft; it becomes a real row on Save.
                _profile.value = p ?: ProfileDto(id = s.userId)
                _bank.value = backend.getBank(s.accessToken, s.userId)
                    ?: BankDto(userId = s.userId)
                _modes.value = backend.getModes(s.accessToken, s.userId)
                _gallery.value = backend.getGallery(s.accessToken, s.userId)
                _files.value = backend.getFiles(s.accessToken, s.userId)
                runCatching { backend.getTransfers(s.accessToken, s.userId) }
                    .onSuccess { publishTransfers(it) }
                runCatching { backend.getSentTransfers(s.accessToken, s.userId) }
                    .onSuccess { _sentTransfers.value = it }
                refreshNfcCache()
            } catch (e: Exception) {
                _message.value = "تعذر تحميل البيانات: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadStats() {
        val s = _session.value ?: return
        viewModelScope.launch {
            try {
                _viewEvents.value = backend.getViewEvents(s.accessToken, s.userId)
            } catch (_: Exception) {
                // stats are best-effort
            }
        }
    }

    // ------------------------------------------------------------------ Save

    fun saveProfile(
        draft: ProfileDto,
        bankDraft: BankDto?,
        onDone: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val s = _session.value ?: return onError("لا توجد جلسة مسجلة")
        if (!ZallUrls.isValidUsername(draft.username)) {
            return onError("اسم المستخدم يجب أن يكون 3-30 حرفاً: حروف إنجليزية صغيرة وأرقام و _ فقط")
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val saved = backend.upsertProfile(s.accessToken, draft)
                if (bankDraft != null) backend.upsertBank(s.accessToken, bankDraft)
                _profile.value = saved
                _bank.value = bankDraft ?: _bank.value
                _modes.value = backend.getModes(s.accessToken, s.userId)
                refreshNfcCache()
                onDone("تم حفظ البروفايل بنجاح")
            } catch (e: Exception) {
                onError(e.message ?: "فشل الحفظ")
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Keeps the HCE cache in sync with the CURRENTLY BROADCAST url. */
    fun refreshNfcCache() {
        val username = _profile.value?.username?.trim().orEmpty()
        if (username.isNotEmpty()) {
            store.saveNfcProfileUrl(ZallUrls.profileUrl(username))
        }
    }

    fun profileUrl(): String? =
        _profile.value?.username?.takeIf { it.isNotBlank() }
            ?.let { ZallUrls.profileUrl(it) }

    fun setActiveMode(slug: String, onError: (String) -> Unit = {}) {
        val s = _session.value ?: return
        val current = _profile.value ?: return
        viewModelScope.launch {
            try {
                backend.setActiveMode(s.accessToken, s.userId, slug)
                _profile.value = current.copy(activeModeSlug = slug)
                refreshNfcCache()
                _message.value = "الوضع النشط الآن: $slug — سيظهر عند اللمس"
            } catch (e: Exception) {
                onError(e.message ?: "فشل تبديل الوضع")
            }
        }
    }

    fun saveMode(mode: ShareModeDto, onDone: () -> Unit, onError: (String) -> Unit) {
        val s = _session.value ?: return
        viewModelScope.launch {
            try {
                backend.upsertMode(
                    s.accessToken,
                    mode.copy(userId = s.userId),
                )
                _modes.value = backend.getModes(s.accessToken, s.userId)
                onDone()
            } catch (e: Exception) {
                onError(e.message ?: "فشل حفظ الوضع")
            }
        }
    }

    fun deleteMode(modeId: String, onError: (String) -> Unit = {}) {
        val s = _session.value ?: return
        viewModelScope.launch {
            try {
                backend.deleteMode(s.accessToken, modeId)
                _modes.value = backend.getModes(s.accessToken, s.userId)
                _message.value = "تم حذف الوضع"
            } catch (e: Exception) {
                onError(e.message ?: "فشل الحذف")
            }
        }
    }

    /** Creates a server-side temporary bank-share token (10 min default). */
    fun createTempShareLink(minutes: Int = 10, onResult: (link: String?, error: String?) -> Unit) {
        val s = _session.value ?: return onResult(null, "لا توجد جلسة مسجلة")
        val url = profileUrl() ?: return onResult(null, "احفظ اسم المستخدم أولاً")
        viewModelScope.launch {
            try {
                val token = backend.createTempShare(s.accessToken, minutes)
                onResult("$url?t=$token", null)
            } catch (e: Exception) {
                onResult(null, e.message ?: "فشل إنشاء الرابط المؤقت")
            }
        }
    }

    // ------------------------------------------------------------------ Media

    private suspend fun readUri(uri: Uri): Pair<ByteArray, String?> {
        val ctx = getApplication<Application>()
        val mime = ctx.contentResolver.getType(uri)
        val bytes = withContext(Dispatchers.IO) {
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw Exception("تعذر قراءة الملف المختار")
        }
        return bytes to mime
    }

    /**
     * Decodes an image, applies EXIF rotation, downscales to [maxDimension]
     * and re-encodes as JPEG. This fixes the classic "cover upload fails"
     * cases: gallery originals over the storage size limit, HEIC photos,
     * and huge PNGs — everything arrives as a small, universally accepted
     * JPEG well under the bucket limits.
     */
    private suspend fun compressImage(uri: Uri, maxDimension: Int = 1600): ByteArray {
        val ctx = getApplication<Application>()
        return withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                var w = bounds.outWidth
                var h = bounds.outHeight
                while (maxOf(w, h) / sample > maxDimension) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                var bitmap = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: throw Exception("تعذر قراءة الصورة المختارة")
                // EXIF rotation (camera photos are often stored sideways)
                try {
                    val rotation = ctx.contentResolver.openInputStream(uri)?.use { input ->
                        val exif = ExifInterface(input)
                        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
                            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
                            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
                            else -> 0
                        }
                    } ?: 0
                    if (rotation != 0) {
                        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                        bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                } catch (_: Exception) {
                    // rotation is best-effort; upload proceeds unrotated
                }
                val scale = maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
                val scaledBitmap = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    bitmap
                }
                ByteArrayOutputStream().use { out ->
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    out.toByteArray()
                }
            } catch (e: Exception) {
                // Fall back to the original bytes (e.g. exotic formats that
                // BitmapFactory cannot decode on this device).
                readUriBytesFallback(uri)
            }
        }
    }

    private fun readUriBytesFallback(uri: Uri): ByteArray {
        val ctx = getApplication<Application>()
        return ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw Exception("تعذر قراءة الصورة المختارة")
    }

    fun uploadAvatarOrCover(uri: Uri, isCover: Boolean) {
        val s = _session.value ?: return
        val current = _profile.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val bytes = compressImage(uri)
                val url = backend.uploadObject(
                    token = s.accessToken,
                    userId = s.userId,
                    bucket = "avatars",
                    bytes = bytes,
                    mimeType = "image/jpeg",
                    extension = "jpg",
                )
                val updated = if (isCover) current.copy(coverUrl = url) else current.copy(avatarUrl = url)
                val saved = backend.upsertProfile(s.accessToken, updated)
                _profile.value = saved
                _message.value = "تم رفع الصورة وتحديث البروفايل"
            } catch (e: Exception) {
                _message.value = "فشل رفع الصورة: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addGalleryImage(uri: Uri) {
        val s = _session.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val bytes = compressImage(uri)
                val url = backend.uploadObject(
                    s.accessToken, s.userId, "gallery", bytes, "image/jpeg", "jpg",
                )
                backend.addGalleryItem(
                    s.accessToken,
                    com.zall.app.data.GalleryItemDto(userId = s.userId, imageUrl = url),
                )
                _gallery.value = backend.getGallery(s.accessToken, s.userId)
                _message.value = "أُضيفت الصورة إلى المعرض"
            } catch (e: Exception) {
                _message.value = "فشل إضافة الصورة: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteGalleryItem(itemId: String) {
        val s = _session.value ?: return
        viewModelScope.launch {
            try {
                backend.deleteGalleryItem(s.accessToken, itemId)
                _gallery.value = _gallery.value.filterNot { it.id == itemId }
                _message.value = "حُذفت الصورة من المعرض"
            } catch (e: Exception) {
                _message.value = "فشل الحذف: ${e.message}"
            }
        }
    }

    fun addFile(uri: Uri) {
        val s = _session.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val ctx = getApplication<Application>()
                val (bytes, mime) = readUri(uri)
                val name = queryDisplayName(uri) ?: "file-${System.currentTimeMillis()}"
                val ext = name.substringAfterLast('.', "").ifBlank {
                    backend.extensionForMime(mime)
                }
                val url = backend.uploadObject(
                    s.accessToken, s.userId, "files", bytes, mime ?: "application/octet-stream", ext,
                )
                backend.addFileRecord(
                    s.accessToken,
                    UserFileDto(
                        userId = s.userId,
                        fileName = name,
                        fileUrl = url,
                        fileType = mime,
                        sizeBytes = bytes.size.toLong(),
                    ),
                )
                _files.value = backend.getFiles(s.accessToken, s.userId)
                _message.value = "تم رفع الملف بنجاح"
            } catch (e: Exception) {
                _message.value = "فشل رفع الملف: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteFile(fileId: String) {
        val s = _session.value ?: return
        viewModelScope.launch {
            try {
                backend.deleteFile(s.accessToken, fileId)
                _files.value = _files.value.filterNot { it.id == fileId }
                _message.value = "حُذف الملف"
            } catch (e: Exception) {
                _message.value = "فشل الحذف: ${e.message}"
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        val ctx = getApplication<Application>()
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return null
    }

    // -------------------------------------------------------------------- NFC

    fun requestNfcWrite() {
        _pendingNfcAction.value = NfcAction.WRITE
    }

    fun requestNfcRead() {
        _pendingNfcAction.value = NfcAction.READ
    }

    fun cancelPendingNfc() {
        _pendingNfcAction.value = null
    }

    /**
     * Called from MainActivity when a tag is discovered while the app is in
     * the foreground. Only writes when the user explicitly armed a write from
     * the NFC tools screen — scanning a tag never writes silently.
     */
    fun onTagDiscovered(tag: Tag) {
        val action = _pendingNfcAction.value
        when (action) {
            NfcAction.WRITE -> {
                val url = profileUrl()
                if (url == null) {
                    _message.value = "احفظ بروفايلك (باسم مستخدم) قبل كتابة الشريحة"
                    _pendingNfcAction.value = null
                    return
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val result = NfcTagWriter.writeUrl(tag, url)
                    _pendingNfcAction.value = null
                    _nfcReadResult.value = result.message
                    _message.value = result.message
                }
            }

            NfcAction.READ -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val info = NfcTagWriter.readTagInfo(tag)
                    _pendingNfcAction.value = null
                    _nfcReadResult.value = info
                }
            }

            null -> {
                // Passive scan (user tapped a tag while app is open): show info.
                viewModelScope.launch(Dispatchers.IO) {
                    _nfcReadResult.value = NfcTagWriter.readTagInfo(tag)
                }
            }
        }
    }
}
