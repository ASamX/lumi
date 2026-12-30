package com.lumi.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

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

        val fromHistory = gaps.isNotEmpty()
        val cycleLength = when {
            fromHistory -> gaps.average().roundToInt().coerceIn(18, 60)
            settings.averageCycleLength != null -> settings.averageCycleLength.coerceIn(18, 60)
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

        var next = lastStart.plusDays(cycleLength.toLong())
        var isLate = false
        var guard = 0
        while (next.isBefore(today) && guard < 36) {
            next = next.plusDays(cycleLength.toLong())
            isLate = true
            guard++
        }
        val daysUntil = ChronoUnit.DAYS.between(today, next)

        val confidence = when {
            gaps.size >= HISTORY_FOR_CONFIDENCE && settings.regularity != Regularity.IRREGULAR ->
                EstimateConfidence.BASED_ON_HISTORY
            else -> EstimateConfidence.ROUGH
        }

        return CycleEstimate(
            nextPeriodStart = next,
            daysUntilNext = daysUntil,
            phase = if (onPeriodDay) CyclePhase.MENSTRUAL else CyclePhase.UNKNOWN,
            pmsWindowStart = if (confidence == EstimateConfidence.BASED_ON_HISTORY) next.minusDays(5) else null,
            confidence = confidence,
            cycleLengthUsed = cycleLength,
            lastPeriodStart = lastStart,
            isLate = isLate,
            cyclesUsed = gaps.size,
            onRecordedPeriodDay = onPeriodDay
        )
    }
}
