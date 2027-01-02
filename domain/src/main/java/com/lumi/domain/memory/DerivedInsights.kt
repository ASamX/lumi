package com.lumi.domain.memory

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.Symptom
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A symptom she reported on several distinct days, counted, not turned into a trait. */
data class RecurringSymptom(val symptom: Symptom, val days: Int)

/**
 * Counts over a rolling window, computed when she asks and never written down.
 *
 * This is the only derived thing the memory layer knows, and it is deliberately narrow: it counts
 * days, it never names a cause, it never mentions a cycle phase, and nothing here is stored or
 * phrased as something she is.
 */
object DerivedInsights {

    const val WINDOW_DAYS = 90
    const val MINIMUM_DAYS = 3

    fun recurringSymptomDays(
        checkIns: List<CheckIn>,
        today: LocalDate,
        windowDays: Int = WINDOW_DAYS,
        minimumDays: Int = MINIMUM_DAYS
    ): List<RecurringSymptom> {
        val from = today.minusDays(windowDays.toLong() - 1)
        val daysBySymptom = mutableMapOf<Symptom, MutableSet<LocalDate>>()
        checkIns.forEach { checkIn ->
            if (checkIn.date.isBefore(from) || checkIn.date.isAfter(today)) return@forEach
            checkIn.symptoms.forEach { entry ->
                // One day counts once, however many times it was reported that day.
                daysBySymptom.getOrPut(entry.symptom) { mutableSetOf() }.add(checkIn.date)
            }
        }
        return daysBySymptom
            .map { (symptom, days) -> RecurringSymptom(symptom, days.size) }
            .filter { it.days >= minimumDays }
            .sortedByDescending { it.days }
    }

    /** How long the window is, in words the screen can use without inventing a number. */
    fun windowDaysBetween(today: LocalDate, earliest: LocalDate): Int =
        ChronoUnit.DAYS.between(earliest, today).toInt() + 1
}
