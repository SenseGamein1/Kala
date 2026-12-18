package com.kala.lunar.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kala.lunar.MainActivity
import com.kala.lunar.R
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.preferences.KalaPreferences
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@HiltWorker
class StealthNotificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val cycleDao: CycleDao,
    private val dailyLogDao: DailyLogDao,
    private val profileDao: ContextProfileDao,
    private val preferences: KalaPreferences
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = preferences.settingsFlow.first()
        if (!settings.notificationsEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val profile = profileDao.getProfileOnce()?.toDomain() ?: ContextProfile()
        val cycles = cycleDao.getAllOnce().map { it.toDomain() }
        val logs = dailyLogDao.getAllOnce().map { it.toDomain() }
        val today = LocalDate.now().toEpochDay()
        val prediction = AdaptiveCyclePredictor.predict(cycles, logs, profile, today)
        val lunar = MeeusLunarCalculator.calculateForDate(today, profile.longitude, profile.timeZoneOffsetHours)

        val (title, body) = when {
            settings.customNotificationText.isNotBlank() ->
                settings.activeIconStyle.title to settings.customNotificationText
            settings.ultraDiscreetNotifications -> when (prediction.activePhase) {
                CyclePhase.MENSTRUAL ->
                    "Evening calm check-in" to "Lunar rhythm shifted to quiet restorative tide (${lunar.tithiName})."
                CyclePhase.FOLLICULAR ->
                    "Lunar rhythm shifted to Waxing Phase" to "Clear morning momentum under ${lunar.phaseDisplayName}."
                CyclePhase.OVULATORY ->
                    "Radiant midpoint check-in" to "${lunar.tithiName} brings bright, steady focus today."
                CyclePhase.LUTEAL ->
                    if (prediction.daysUntilNextPeriod <= 4) {
                        "New tide window approaching" to "Keep the evening unhurried under ${lunar.tithiName}."
                    } else {
                        "Gentle twilight check-in" to "Steady pacing and calm rest under ${lunar.tithiName}."
                    }
            }
            else ->
                "${settings.activeIconStyle.title} • Day ${prediction.currentCycleDay}" to
                    "${prediction.activePhase.title} • ${lunar.tithiName}"
        }

        showNotification(title, body)
        return Result.success()
    }

    private fun showNotification(title: String, body: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Lunar Rhythm Check-ins",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle, discreet evening reminders"
        }
        manager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kala_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIF_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "kala_stealth_checkin"
        private const val NOTIF_ID = 7071
        private const val WORK_NAME = "kala_daily_stealth_checkin"

        fun ensureScheduled(context: Context) {
            val req = PeriodicWorkRequestBuilder<StealthNotificationWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
