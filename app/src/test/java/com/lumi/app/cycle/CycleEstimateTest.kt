package com.lumi.app.cycle

import com.lumi.domain.model.CycleCalculator
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The estimate never points backwards, however old the last logged period is. */
class CycleEstimateTest {

    private fun entry(date: String) = CycleEntry(id = 1, startDate = LocalDate.parse(date), createdAtMillis = 0)
    private val today = LocalDate.of(2027, 1, 1)
    private val settings = CycleSettings(averageCycleLength = 28, periodLength = 5)

    @Test
    fun aLastPeriodYearsAgoStillGivesAFutureDate() {
        val estimate = CycleCalculator.estimate(listOf(entry("2022-06-01")), settings, today)
        val next = estimate.nextPeriodStart
        assertNotNull(next)
        assertFalse("the estimate must never be in the past", next!!.isBefore(today))
        assertTrue(estimate.isLate)
    }

    @Test
    fun aLastPeriodYesterdayGivesTheComingCycle() {
        val estimate = CycleCalculator.estimate(listOf(entry("2026-12-31")), settings, today)
        assertTrue(estimate.nextPeriodStart!!.isAfter(today))
        assertFalse(estimate.isLate)
    }

    @Test
    fun theDueDayIsTodayAndNotInThePast() {
        // 28 days before today is the expected start, so the estimate is today, not behind it.
        val estimate = CycleCalculator.estimate(listOf(entry("2026-12-04")), settings, today)
        assertFalse(estimate.nextPeriodStart!!.isBefore(today))
    }

    @Test
    fun noLoggedStartAndNoAnswerMeansNoDate() {
        val estimate = CycleCalculator.estimate(emptyList(), CycleSettings(), today)
        assertNull(estimate.nextPeriodStart)
    }
}
