package com.zall.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.zall.app.ui.theme.ZAllGradient
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Nfc
import com.zall.app.ui.screens.AuthScreen
import com.zall.app.ui.screens.EditorScreen
import com.zall.app.ui.screens.HomeScreen
import com.zall.app.ui.screens.MediaScreen
import com.zall.app.ui.screens.MoreScreen
import com.zall.app.ui.screens.TransfersScreen
import com.zall.app.ui.screens.NfcToolsScreen
import com.zall.app.ui.theme.ZAllTheme
import com.zall.app.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collectLatest

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("الرئيسية", Icons.Filled.Home),
    Tab("التحويلات", Icons.Filled.SwapHoriz),
    Tab("البروفايل", Icons.Filled.Edit),
    Tab("الوسائط", Icons.Filled.PhotoLibrary),
    Tab("NFC و QR", Icons.Filled.Nfc),
    Tab("المزيد", Icons.Filled.MoreHoriz),
)

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        setContent {
            val themeMode by vm.themeMode.collectAsState()
            ZAllTheme(themeMode) {
                AppRoot()
            }
        }
        // Cold start from an NFC tap (NDEF_DISCOVERED / TECH_DISCOVERED)
        // or from the Google sign-in browser redirect (zall://auth-callback):
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        enableReaderForegroundDispatch()
    }

    override fun onPause() {
        nfcAdapter?.disableForegroundDispatch(this)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /** Routes incoming intents: Google OAuth deep link first, then NFC tags. */
    private fun handleIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null && data.scheme == "zall" && data.host == "auth-callback") {
            val code = data.getQueryParameter("code")
            if (!code.isNullOrBlank()) {
                vm.handleGoogleCallback(code)
            }
            return
        }
        handleTagIntent(intent)
    }

    /**
     * Foreground dispatch: while ZAll is open, tag discoveries come straight
     * to this activity (no other app steals the tap, no screen flicker).
     * The ViewModel decides based on pendingNfcAction whether to write,
     * read, or just describe the tag — taps never write silently.
     */
    private fun enableReaderForegroundDispatch() {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) return
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, flags)
        try {
            adapter.enableForegroundDispatch(this, pendingIntent, null, null)
        } catch (_: Exception) {
            // Reader mode conflicts (e.g. another screen) — passive intent
            // delivery (NDEF_DISCOVERED filter) still works as a fallback.
        }
    }

    @Suppress("DEPRECATION")
    private fun tagFrom(intent: Intent?): Tag? =
        intent?.getParcelableExtra(NfcAdapter.EXTRA_TAG) as? Tag

    private fun handleTagIntent(intent: Intent?) {
        val tag = tagFrom(intent) ?: return
        // Ignore our own foreground-dispatch re-deliveries with no payload:
        // getParcelableExtra only returns a tag for real NFC discoveries.
        vm.onTagDiscovered(tag)
    }

    @Composable
    private fun AppRoot() {
        val session by vm.session.collectAsState()
        val loading by vm.isLoading.collectAsState()

        if (session == null) {
            AuthScreen(vm)
            return
        }

        LaunchedEffect(session?.userId) {
            if (session != null) vm.loadAll()
        }

        var tabIndex by remember { mutableIntStateOf(0) }
        val snackbar = remember { SnackbarHostState() }
        val message by vm.message.collectAsState()

        LaunchedEffect(message) {
            message?.let { msg ->
                snackbar.showSnackbar(msg)
                vm.consumeMessage()
            }
        }

        val unreadTransfers by vm.unreadTransfers.collectAsState()

        // Phone notification (with count) whenever new transfers arrive.
        val notifContext = LocalContext.current
        var prevUnread by remember { mutableIntStateOf(-1) }
        val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LaunchedEffect(Unit) {
            ensureTransferChannel(notifContext)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(notifContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                runCatching { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        LaunchedEffect(unreadTransfers) {
            if (prevUnread >= 0 && unreadTransfers > prevUnread) {
                postTransferNotification(notifContext, unreadTransfers)
            }
            prevUnread = unreadTransfers
        }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                ZAllBottomBar(
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    unreadTransfers = unreadTransfers,
                )
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                AnimatedContent(
                    targetState = tabIndex,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(initialOffsetX = { it / 3 * dir }) + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(targetOffsetX = { -it / 3 * dir }) + fadeOut(tween(200)))
                    },
                    label = "tabContent",
                ) { index ->
                    when (index) {
                        0 -> HomeScreen(vm, onGoToEditor = { tabIndex = 2 }, onGoToTransfers = { tabIndex = 1 })
                        1 -> TransfersScreen(vm)
                        2 -> EditorScreen(vm)
                        3 -> MediaScreen(vm)
                        4 -> NfcToolsScreen(vm)
                        else -> MoreScreen(vm)
                    }
                }
            }
        }

        if (loading) {
            // Lightweight global busy indicator (screens also guard actions).
            Text(
                "",
                modifier = Modifier.padding(0.dp),
            )
        }
    }
}

/**
 * Floating gradient bottom bar: the selected tab expands into a violet->teal
 * pill with a bouncy icon, others stay quiet; Home shows a red badge with
 * the count of unseen transfer receipts.
 */
@Composable
private fun ZAllBottomBar(selectedIndex: Int, onSelect: (Int) -> Unit, unreadTransfers: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.16f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "tabScale$index",
                )
                val iconColor by animateColorAsState(
                    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "tabColor$index",
                )
                Box(
                    modifier = Modifier
                        .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(ZAllGradient)
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelect(index) }
                        .padding(horizontal = if (selected) 13.dp else 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = iconColor,
                                modifier = Modifier.size(23.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                            )
                            if (index == 1 && unreadTransfers > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 7.dp, y = (-7).dp)
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFDC2626)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        if (unreadTransfers > 9) "9+" else "$unreadTransfers",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        AnimatedVisibility(visible = selected) {
                            Text(
                                tab.label,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Local notification channel for incoming-transfer alerts. */
private fun ensureTransferChannel(ctx: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel("zall_transfers") == null) {
            nm.createNotificationChannel(
                NotificationChannel("zall_transfers", "تحويلات ZAll", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيهات التحويلات الواردة الجديدة"
                },
            )
        }
    }
}

/** Posts a phone notification (with the unread count) for new transfers. */
private fun postTransferNotification(ctx: Context, count: Int) {
    runCatching {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = if (count == 1) {
            "وصلك تحويل جديد — افتح قسم «التحويلات» لعرض الإشعار"
        } else {
            "لديك $count تحويلات واردة جديدة — افتح قسم «التحويلات»"
        }
        val notif = NotificationCompat.Builder(ctx, "zall_transfers")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("تحويل جديد في ZAll")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(ctx).notify(1001, notif)
    }
}
