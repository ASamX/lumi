package com.lumi.app.checkin

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lumi.app.MainActivity
import com.lumi.app.R
import com.lumi.domain.model.CheckInTime
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.repository.ConversationRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.usecase.GetCycleEstimateUseCase
import com.lumi.domain.usecase.LumiConversationEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime

/**
 * Lumi starting the conversation herself, at the time she chose.
 *
 * It writes her line into the conversation first, so tapping the notification lands on the
 * message rather than an empty screen, and it keeps every cycle and symptom word out of the
 * notification itself when lock-screen privacy is on.
 */
@HiltWorker
class CheckInWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferences: PreferencesRepository,
    private val conversation: ConversationRepository,
    private val getCycleEstimate: GetCycleEstimateUseCase,
    private val engine: LumiConversationEngine,
    private val overlaySettings: com.lumi.app.overlay.OverlaySettings
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runCatching {
        val prefs = preferences.observe().first()
        if (!prefs.checkInsEnabled) return@runCatching Result.success()

        val hour = LocalTime.now().hour
        val quiet = if (prefs.quietStartHour <= prefs.quietEndHour) {
            hour in prefs.quietStartHour until prefs.quietEndHour
        } else {
            hour >= prefs.quietStartHour || hour < prefs.quietEndHour
        }
        if (quiet) return@runCatching Result.success()

        val time = CheckInTime.forHour(hour)
        if (time !in prefs.checkInSlots) return@runCatching Result.success()

        val phase = runCatching { getCycleEstimate().first().phase }.getOrDefault(CyclePhase.UNKNOWN)
        val today = LocalDate.now()

        // Adaptive: if she has not spoken to Lumi in three days, one gentle line is enough and
        // the worker stays quiet instead of stacking reminders.
        val recent = conversation.observeRecent(1).first()
        if (prefs.adaptiveCheckIns && recent.isEmpty()) {
            // nothing said yet at all: still fine to greet once, but never twice a day
            val lastToday = conversation.observeRecent(50).first()
                .any { java.time.Instant.ofEpochMilli(it.atMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today }
            if (lastToday) return@runCatching Result.success()
        }

        val line = engine.checkInMessage(
            time = time,
            phase = phase,
            alreadyCheckedInToday = false,
            personality = prefs.personality
        )
        val language: Language = prefs.language
        conversation.add(true, line.text(language), line.state)

        // On a period day the same line goes out through whichever of the two routes is alive: the
        // bubble if the overlay service is running, the notification if it is not. One slot, one
        // route, recorded first so she never gets the same question twice.
        val slotName = time.name.lowercase()
        val overlayOn = runCatching { overlaySettings.state.first().enabled }.getOrDefault(false)
        val asked = runCatching { overlaySettings.askedSlots(today) }.getOrDefault(emptySet())
        if (phase == CyclePhase.MENSTRUAL && overlayOn && slotName !in asked) {
            runCatching { overlaySettings.markAsked(today, slotName) }
            if (com.lumi.app.overlay.OverlayService.alive) {
                com.lumi.app.overlay.OverlayService.showNow(applicationContext, line.text(language))
                return@runCatching Result.success()
            }
        }

        notify(
            title = applicationContext.getString(R.string.checkin_notification_title),
            body = if (prefs.lockScreenPrivate) {
                applicationContext.getString(R.string.checkin_notification_private)
            } else {
                line.text(language)
            }
        )
        Result.success()
    }.getOrElse { Result.success() }

    private fun notify(title: String, body: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.checkin_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = applicationContext.getString(R.string.checkin_channel_description)
        }
        manager.createNotificationChannel(channel)

        val open = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = Notification.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_lumi)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "lumi_checkin"
        const val NOTIFICATION_ID = 77
    }
}
