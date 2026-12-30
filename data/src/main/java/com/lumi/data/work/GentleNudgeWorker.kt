package com.lumi.data.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lumi.domain.model.Language
import com.lumi.domain.model.TalkPreference
import com.lumi.domain.repository.PreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * One gentle daily nudge, only when she asked for nudges in her Lumi settings.
 */
@HiltWorker
class GentleNudgeWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferencesRepository: PreferencesRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = preferencesRepository.observe().first()
        if (!preferences.onboardingComplete) return Result.success()
        if (preferences.talkPreference != TalkPreference.GENTLE_NUDGES) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Lumi",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }

        val arabic = preferences.language == Language.ARABIC
        val title = if (arabic) "لومي" else "Lumi"
        val body = if (arabic) "عاملة إيه النهاردة؟ لو حبيتي نعمل متابعة صغيرة." else
            "How are you today? A small check-in whenever you like."

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    private companion object {
        const val CHANNEL_ID = "lumi_nudges"
        const val NOTIFICATION_ID = 1001
    }
}
