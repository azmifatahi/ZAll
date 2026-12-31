package com.zall.app.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.zall.app.MainActivity
import com.zall.app.worker.TransferPollWorker
import java.util.concurrent.TimeUnit

/**
 * Local notifications for incoming transfers + background polling setup.
 *
 * Two layers:
 *  1. Foreground: MainActivity watches the unread counter and posts here
 *     immediately when it grows.
 *  2. Background: [TransferPollWorker] (WorkManager, every 15 minutes)
 *     polls Supabase and posts here when the unseen count grows — so the
 *     phone-bar alert arrives even when the app is closed (as long as the
 *     app is not force-stopped). Instant push while killed would need
 *     FCM; see docs/SETUP.md.
 */
object TransferNotifications {

    const val CHANNEL_ID = "zall_transfers"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "تحويلات ZAll", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "تنبيهات التحويلات الواردة الجديدة"
                    },
                )
            }
        }
    }

    /** Posts a phone-bar notification (with the unread count). */
    fun notifyNewTransfers(ctx: Context, count: Int) {
        runCatching {
            ensureChannel(ctx)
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
            val notif = NotificationCompat.Builder(ctx, CHANNEL_ID)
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

    /** (Re)schedules the 15-minute background poll. Safe to call often. */
    fun enqueuePolling(ctx: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<TransferPollWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "transfer_poll",
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
