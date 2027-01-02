package com.lumi.app.checkin

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lumi.domain.model.CheckInTime
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One daily job per check-in slot she keeps. Each job is scheduled for its own hour and then
 * repeats every 24 hours; the worker itself decides whether the moment is right.
 */
@Singleton
class CheckInScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) : com.lumi.domain.scheduling.CheckInScheduling {

    override fun reschedule(slots: Set<CheckInTime>) {
        val workManager = WorkManager.getInstance(context)
        CheckInTime.entries.forEach { slot ->
            val name = "lumi_checkin_${slot.name.lowercase()}"
            if (slot in slots) {
                val delay = nextOccurrenceOf(slot.hour)
                val request = PeriodicWorkRequestBuilder<CheckInWorker>(24, TimeUnit.HOURS)
                    .setInitialDelay(delay.toMinutes().coerceAtLeast(1), TimeUnit.MINUTES)
                    .addTag(name)
                    .build()
                workManager.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request)
            } else {
                workManager.cancelUniqueWork(name)
            }
        }
    }

    private fun nextOccurrenceOf(hour: Int): Duration {
        val now = LocalDateTime.now()
        var next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
