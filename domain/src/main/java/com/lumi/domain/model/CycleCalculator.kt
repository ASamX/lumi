package com.lumi.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Turns the logged period starts into a clearly-labelled estimate.
 * It never invents data: with no logged start there is no estimate at all.
 */
object CycleCalculator {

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
                cycleLengthUsed = settings.averageCycleLength,
                lastPeriodStart = null
            )

        val gaps = sorted.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.startDate, b.startDate) }
            .filter { it in 15..60 }
            .takeLast(6)

        val confidence = if (gaps.size >= 2) EstimateConfidence.BASED_ON_HISTORY else EstimateConfidence.ROUGH
        val cycleLength = if (gaps.isNotEmpty()) {
            gaps.average().roundToInt().coerceIn(18, 60)
        } else {
            settings.averageCycleLength.coerceIn(18, 60)
        }

        val rawNext = lastStart.plusDays(cycleLength.toLong())
        val isLate = rawNext.isBefore(today)
        val next = if (isLate) rawNext.plusDays(cycleLength.toLong()) else rawNext
        val daysUntil = ChronoUnit.DAYS.between(today, next)

        val elapsed = ChronoUnit.DAYS.between(lastStart, today)
        val cycleDay = Math.floorMod(elapsed, cycleLength.toLong()).toInt() + 1
        val phase = phaseFor(cycleDay, cycleLength, settings.periodLength)

        return CycleEstimate(
            nextPeriodStart = next,
            daysUntilNext = daysUntil,
            phase = phase,
            pmsWindowStart = next.minusDays(5),
            confidence = confidence,
            cycleLengthUsed = cycleLength,
            lastPeriodStart = lastStart,
            isLate = isLate
        )
    }

    fun phaseFor(cycleDay: Int, cycleLength: Int, periodLength: Int): CyclePhase {
        if (cycleDay <= 0) return CyclePhase.UNKNOWN
        val period = periodLength.coerceIn(1, 12)
        val ovulationDay = (cycleLength / 2).coerceAtLeast(period + 1)
        return when {
            cycleDay <= period -> CyclePhase.MENSTRUAL
            cycleDay < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            cycleDay <= ovulationDay + 1 -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
    }
}
