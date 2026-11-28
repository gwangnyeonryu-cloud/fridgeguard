package com.fridgeguard.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/** 하루 몇 번 깨어나서, 기한이 임박했거나 지난 품목이 있으면 하루 한 번 알림을 보내요. */
class ExpiryWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        try {
            check(applicationContext)
        } catch (_: Exception) {
        }
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "expiry"

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<ExpiryWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("expiry-check", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun check(ctx: Context) {
            val prefs = Store.prefs(ctx)
            val raw = prefs.getString(Store.KEY_ITEMS, null) ?: return
            val data = JSONObject(raw)
            val alertDays = data.optInt("alertDays", 3)
            val items = data.optJSONArray("items") ?: return
            val today = LocalDate.now()

            val expired = mutableListOf<String>()
            val soon = mutableListOf<String>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val exp = try {
                    LocalDate.parse(item.optString("exp"))
                } catch (_: Exception) {
                    continue
                }
                val name = item.optString("name", "품목")
                val d = ChronoUnit.DAYS.between(today, exp)
                when {
                    d < 0 -> expired.add(name)
                    d == 0L -> soon.add("$name(오늘)")
                    d <= alertDays -> soon.add("$name(D-$d)")
                }
            }
            if (expired.isEmpty() && soon.isEmpty()) return

            val todayKey = today.toString()
            if (prefs.getString(Store.KEY_NOTIFIED, "") == todayKey) return

            if (Build.VERSION.SDK_INT >= 33 &&
                ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            )

            val title = when {
                soon.isNotEmpty() -> "곧 기한이 와요: ${soon.size}개"
                else -> "기한이 지난 품목: ${expired.size}개"
            }
            val body = buildList {
                if (soon.isNotEmpty()) add("먼저 드세요 — " + soon.take(4).joinToString(", "))
                if (expired.isNotEmpty()) add("확인 필요 — " + expired.take(4).joinToString(", "))
            }.joinToString("\n")

            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_fridge)
                .setColor(0xFF1F6B45.toInt())
                .setContentTitle(title)
                .setContentText(body.lineSequence().first())
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()

            try {
                NotificationManagerCompat.from(ctx).notify(1001, n)
                prefs.edit().putString(Store.KEY_NOTIFIED, todayKey).apply()
            } catch (_: SecurityException) {
            }
        }
    }
}
