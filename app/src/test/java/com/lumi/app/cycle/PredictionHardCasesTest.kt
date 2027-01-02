package com.lumi.app.cycle

import com.lumi.domain.model.CycleCalculator
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.EstimateConfidence
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hard cases from round four, each with the behaviour the screen must show.
 *
 * A disclaimer under a wrong date is still a wrong date, so these pin the rule rather than the
 * wording: no date in the past, no phase or PMS window on a stale record, a window when her cycles
 * disagree, and nothing that reads as contraception guidance.
 */
class PredictionHardCasesTest {

    private val today = LocalDate.of(2027, 1, 1)

    private fun entry(date: String, id: Long = 1) =
        CycleEntry(id = id, startDate = LocalDate.parse(date), createdAtMillis = 0)

    private fun estimate(
        entries: List<CycleEntry>,
        settings: CycleSettings = CycleSettings(averageCycleLength = 28, periodLength = 5)
    ) = CycleCalculator.estimate(entries, settings, today)

    @Test
    fun anEntrySeveralCyclesOldGivesNoPhaseAndNoPmsWindow() {
        val stale = estimate(listOf(entry("2026-06-01")))
        assertTrue("the date rolls forward, never back", !stale.nextPeriodStart!!.isBefore(today))
        assertEquals(com.lumi.domain.model.CyclePhase.UNKNOWN, stale.phase)
        assertNull("no PMS window on a record this old", stale.pmsWindowStart)
        assertTrue(stale.staleRecord)
    }

    @Test
    fun aDisagreeingHistoryGivesAWindowAndNotASingleDate() {
        // 21, 35 and 28 days apart: a spread of two weeks.
        val entries = listOf(
            entry("2026-10-01", 1), entry("2026-10-22", 2), entry("2026-11-26", 3), entry("2026-12-24", 4)
        )
        val result = estimate(entries, CycleSettings(periodLength = 5))
        assertNotNull("a spread history is a window", result.windowStart)
        assertNotNull(result.windowEnd)
        assertTrue(result.windowStart!!.isBefore(result.windowEnd!!))
        assertTrue("the single date still sits inside the window", result.nextPeriodStart!! in result.windowStart!!..result.windowEnd!!)
    }

    @Test
    fun aRegularHistoryStaysASingleDate() {
        val entries = listOf(
            entry("2026-11-01", 1), entry("2026-11-29", 2), entry("2026-12-27", 3)
        )
        val result = estimate(entries, CycleSettings(periodLength = 5))
        assertNull("no window when her cycles agree", result.windowStart)
        assertEquals(EstimateConfidence.BASED_ON_HISTORY, result.confidence)
    }

    @Test
    fun theSameEstimateForTheSameInputs() {
        // Home, the cycle screen and anywhere else read one estimate, so the same inputs agree.
        val entries = listOf(entry("2026-12-08", 1))
        val first = estimate(entries)
        val second = estimate(entries)
        assertEquals(first.nextPeriodStart, second.nextPeriodStart)
        assertEquals(first.cycleLengthUsed, second.cycleLengthUsed)
        assertEquals(first.confidence, second.confidence)
    }

    @Test
    fun aFutureEntryCannotProduceAPastDate() {
        // The repository refuses a future start; the calculator must not produce a past one either.
        val result = estimate(listOf(entry("2027-06-01")))
        assertFalse(result.nextPeriodStart!!.isBefore(today))
    }

    @Test
    fun nothingReadsAsContraceptionGuidance() {
        // The estimate is an estimate. Its confidence is never a certainty, whatever the input.
        val result = estimate(listOf(entry("2026-12-08")))
        assertTrue(result.confidence != EstimateConfidence.NONE)
        assertNotNull(result.nextPeriodStart)
        // There is no "safe day" concept anywhere in the model, and this asserts the type has none.
        assertFalse(
            com.lumi.domain.model.CycleEstimate::class.java.methods.any {
                it.name.contains("safe", ignoreCase = true) || it.name.contains("fertile", ignoreCase = true)
            }
        )
    }

    // The four from round four that were still missing, each with the date it must produce.

    @Test
    fun twoEntriesOnTheSameDayDoNotMakeAZeroDayCycle() {
        val doubled = estimate(listOf(entry("2026-12-08", 1), entry("2026-12-08", 2)))
        assertEquals("the same start twice is still one start", LocalDate.parse("2026-12-08"), doubled.lastPeriodStart)
        assertEquals("the 28 days she stated are used", 28, doubled.cycleLengthUsed)
        assertEquals(LocalDate.parse("2027-01-05"), doubled.nextPeriodStart)
        assertEquals("a zero-day gap is not a cycle", 0, doubled.cyclesUsed)
        assertFalse(doubled.isLate)
    }

    @Test
    fun aBackdatedEntryDoesNotMoveTheNextDate() {
        val single = estimate(listOf(entry("2026-12-08")))
        val withHistory = estimate(listOf(entry("2026-11-10", 1), entry("2026-12-08", 2)))
        assertEquals(LocalDate.parse("2027-01-05"), single.nextPeriodStart)
        assertEquals("an older entry must not move the date she plans around", LocalDate.parse("2027-01-05"), withHistory.nextPeriodStart)
        assertEquals("but it does become the history the estimate is built on", 1, withHistory.cyclesUsed)
    }

    @Test
    fun deletingTheLastEntryRecomputesFromTheOneBefore() {
        val both = listOf(entry("2026-11-10", 1), entry("2026-12-08", 2))
        val afterDelete = estimate(both.filterNot { it.startDate == LocalDate.parse("2026-12-08") })
        assertEquals(LocalDate.parse("2026-11-10"), afterDelete.lastPeriodStart)
        assertTrue("a whole cycle has gone by since that start", afterDelete.isLate)
        assertEquals("the date rolls forward, never back", LocalDate.parse("2027-01-05"), afterDelete.nextPeriodStart)
    }

    @Test
    fun overlappingEntriesDoNotInventAShortCycle() {
        // A period she said ran to the 20th, and another start on the 15th: seven days apart, which
        // is not a cycle. The gap is ignored and her stated length is used.
        val overlapping = estimate(
            listOf(
                entry("2026-12-08", 1).copy(endDate = LocalDate.parse("2026-12-20")),
                entry("2026-12-15", 2)
            )
        )
        assertEquals(28, overlapping.cycleLengthUsed)
        assertEquals("the latest start is the one that counts", LocalDate.parse("2026-12-15"), overlapping.lastPeriodStart)
        assertEquals(LocalDate.parse("2027-01-12"), overlapping.nextPeriodStart)
        assertEquals(0, overlapping.cyclesUsed)
    }
}