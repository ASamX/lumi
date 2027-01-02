package com.lumi.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Turns the logged period starts into a clearly-labelled estimate.
 *
 * It never invents data: with no logged start there is no estimate, and with no cycle length
 * either from her history or from her own answer there is still no date. A phase is only
 * reported when she is on a recorded period day, and the PMS window only when the estimate
 * rests on at least two recorded cycles.
 */
object CycleCalculator {

    private const val MIN_GAP = 15L
    private const val MAX_GAP = 60L
    private const val HISTORY_FOR_CONFIDENCE = 2

    /** Cycles without a new record after which the date is called out as stale. */
    private const val STALE_AFTER_CYCLES = 3L

    /** A spread wider than this many days turns the estimate into a window. */
    private const val WINDOW_FROM_DAYS = 7

    /** The middle gap, not the average: one unusually long cycle should not move the estimate. */
    private fun median(values: List<Long>): Int {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle].toInt()
        else ((sorted[middle - 1] + sorted[middle]) / 2).toInt()
    }

    fun estimate(
        entries: List<CycleEntry>,
        settings: CycleSettings,
        today: LocalDate
    ): CycleEstimate {
        val sorted = entries.sortedBy { it.startDate }
        val lastStart = sorted.lastOrNull()?.startDate ?: settings.lastPeriodStart
            ?: return CycleEstimate(
                nextPeriodStart = null,
                daysUntilNext = null,
                phase = CyclePhase.UNKNOWN,
                pmsWindowStart = null,
                confidence = EstimateConfidence.NONE,
                cycleLengthUsed = null,
                lastPeriodStart = null
            )

        val gaps = sorted.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.startDate, b.startDate) }
            .filter { it in MIN_GAP..MAX_GAP }
            .takeLast(6)

        // Her own answer wins. It used to lose to a single recorded gap, so a woman who set 28
        // days was shown a date built from one 42-day gap between two records - a gap that may
        // well be a stray entry rather than a cycle. History is the fallback, not the authority.
        val fromHistory = gaps.size >= HISTORY_FOR_CONFIDENCE
        val cycleLength = when {
            settings.averageCycleLength != null -> settings.averageCycleLength.coerceIn(18, 60)
            fromHistory -> median(gaps).coerceIn(18, 60)
            // One gap is one observation, and it is still better than nothing: it is her own two
            // records, so it is used, but the estimate stays rough and says so.
            gaps.isNotEmpty() -> gaps.last().toInt().coerceIn(18, 60)
            else -> null
        }

        val onPeriodDay = settings.periodLength?.let { period ->
            val elapsedDays = ChronoUnit.DAYS.between(lastStart, today)
            elapsedDays in 0 until period.toLong()
        } ?: (lastStart == today)

        if (cycleLength == null) {
            return CycleEstimate(
                nextPeriodStart = null,
                daysUntilNext = null,
                phase = if (onPeriodDay) CyclePhase.MENSTRUAL else CyclePhase.UNKNOWN,
                pmsWindowStart = null,
                confidence = EstimateConfidence.ROUGH,
                cycleLengthUsed = null,
                lastPeriodStart = lastStart,
                cyclesUsed = gaps.size,
                onRecordedPeriodDay = onPeriodDay
            )
        }

        // Arithmetic, not a capped loop. A loop with a guard can stop early and leave the estimate
        // in the past when the last logged period is years old; this cannot.
        val elapsed = ChronoUnit.DAYS.between(lastStart, today)
        val cyclesPassed = if (elapsed <= 0) 0L else elapsed / cycleLength
        val next = when {
            // Today is the day it was due: the estimate is today, and it is late by nothing.
            elapsed > 0 && elapsed % cycleLength == 0L -> today
            else -> lastStart.plusDays((cyclesPassed + 1) * cycleLength)
        }
        // Late means a whole cycle has gone by without a new start, not that a day has passed
        // since the last one. The test caught exactly that: one day after a period is not late.
        val isLate = cyclesPassed > 0
        val daysUntil = ChronoUnit.DAYS.between(today, next)

        // A spread of more than a week between her recorded cycles is a range, not a date.
        val spread = if (gaps.size >= HISTORY_FOR_CONFIDENCE) (gaps.max() - gaps.min()).toInt() else 0
        val window = if (spread > WINDOW_FROM_DAYS) {
            val half = (spread / 2).toLong()
            next.minusDays(half) to next.plusDays(half)
        } else {
            null
        }

        val confidence = when {
            settings.averageCycleLength != null -> EstimateConfidence.ROUGH
            fromHistory && settings.regularity != Regularity.IRREGULAR -> EstimateConfidence.BASED_ON_HISTORY
            else -> EstimateConfidence.ROUGH
        }

        return CycleEstimate(
            nextPeriodStart = next,
            daysUntilNext = daysUntil,
            phase = if (onPeriodDay) CyclePhase.MENSTRUAL else CyclePhase.UNKNOWN,
            // No PMS window on a stale record: pointing at a window in the past is worse than
            // saying there is not enough recent data.
            pmsWindowStart = if (confidence == EstimateConfidence.BASED_ON_HISTORY && cyclesPassed < STALE_AFTER_CYCLES) {
                next.minusDays(5)
            } else {
                null
            },
            confidence = confidence,
            cycleLengthUsed = cycleLength,
            lastPeriodStart = lastStart,
            isLate = isLate,
            cyclesUsed = gaps.size,
            // Three cycles without a record is not a cycle she is on, it is history. Rolling the
            // date forward silently would be the worst version of this: a prediction built on a
            // period she stopped recording in.
            staleRecord = cyclesPassed >= STALE_AFTER_CYCLES,
            windowStart = window?.first,
            windowEnd = window?.second,
            onRecordedPeriodDay = onPeriodDay
        )
    }
}
