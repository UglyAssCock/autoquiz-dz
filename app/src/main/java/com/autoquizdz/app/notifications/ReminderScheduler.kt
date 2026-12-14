package com.autoquizdz.app.notifications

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
import androidx.core.content.ContextCompat
import androidx.work.*
import com.autoquizdz.app.MainActivity
import com.autoquizdz.app.R
import java.util.concurrent.TimeUnit

class LearningReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        ReminderScheduler.ensureChannel(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val messages = listOf(
            "تحدي اليوم جاهز!" to "أكمل 10 أسئلة يومية في أوتوكويز DZ وحافظ على سلسلة تعلمك.",
            "حان وقت المراجعة الذكية" to "راجع إشارات المرور وأخطاءك السابقة لرفع جاهزيتك للامتحان.",
            "خطوة نحو رخصة السياقة" to "درس واحد يومياً يقربك من النجاح في امتحان قانون المرور الجزائري.",
        )
        val pick = messages[(System.currentTimeMillis() / 86_400_000L % messages.size).toInt()]

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(pick.first)
            .setContentText(pick.second)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext).notify(2026, notification)
        } catch (_: SecurityException) {
        }
        return Result.success()
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "autoquiz_dz_reminders"
    private const val WORK_NAME = "autoquiz_dz_daily_reminder"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تذكيرات التعلم اليومية — أوتوكويز DZ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكيرات اختيارية للتحدي اليومي وسلسلة التعلم والمراجعة"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean) {
        ensureChannel(context)
        val wm = WorkManager.getInstance(context.applicationContext)
        if (enabled) {
            val req = PeriodicWorkRequestBuilder<LearningReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(18, TimeUnit.HOURS)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }
    }
}
