package com.zall.app

import android.app.PendingIntent
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.WifiTethering
import com.zall.app.ui.screens.AuthScreen
import com.zall.app.ui.screens.EditorScreen
import com.zall.app.ui.screens.HomeScreen
import com.zall.app.ui.screens.MediaScreen
import com.zall.app.ui.screens.MoreScreen
import com.zall.app.ui.screens.NfcToolsScreen
import com.zall.app.ui.theme.ZAllTheme
import com.zall.app.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collectLatest

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("الرئيسية", Icons.Filled.Home),
    Tab("البروفايل", Icons.Filled.Edit),
    Tab("الوسائط", Icons.Filled.PhotoLibrary),
    Tab("NFC و QR", Icons.Filled.WifiTethering),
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

        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    TABS.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = tabIndex == index,
                            onClick = { tabIndex = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            },
        ) { padding ->
            androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                when (tabIndex) {
                    0 -> HomeScreen(vm, onGoToEditor = { tabIndex = 1 })
                    1 -> EditorScreen(vm)
                    2 -> MediaScreen(vm)
                    3 -> NfcToolsScreen(vm)
                    else -> MoreScreen(vm)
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
