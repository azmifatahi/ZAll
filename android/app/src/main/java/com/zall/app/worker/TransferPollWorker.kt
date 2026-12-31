package com.zall.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.zall.app.data.Backend
import com.zall.app.data.SessionStore
import com.zall.app.util.TransferNotifications

/**
 * Background poll (every ~15 min via WorkManager): fetches my incoming
 * transfers and, when the unseen count grew since the last check, posts a
 * phone-bar notification — even while the app is closed. The baseline is
 * seeded silently on the first run (no notification for existing unread).
 */
class TransferPollWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val session = SessionStore(applicationContext).loadSession()
            ?: return Result.success() // signed out: nothing to poll
        val unseen = runCatching {
            Backend(applicationContext).getTransfers(session.accessToken, session.userId)
        }.getOrNull()?.count { !it.seen } ?: return Result.retry()

        val prefs = applicationContext.getSharedPreferences("zall_transfer_poll", Context.MODE_PRIVATE)
        val last = prefs.getInt("last_unseen", -1)
        if (last >= 0 && unseen > last) {
            TransferNotifications.notifyNewTransfers(applicationContext, unseen)
        }
        prefs.edit().putInt("last_unseen", unseen).apply()
        return Result.success()
    }
}
