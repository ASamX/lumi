package com.lumi.app.cycle

import com.lumi.domain.model.CycleCalculator
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Her own cycle length beats a gap in her records.
 *
 * He set the last period to 8 December and was shown 19 January: exactly 42 days, which is the gap
 * between two records. A single gap is one observation, and it was overriding what she said.
 */
class CycleLengthPrecedenceTest {

    private fun entry(date: String, id: Long = 1) =
        CycleEntry(id = id, startDate = LocalDate.parse(date), createdAtMillis = 0)

    private val today = LocalDate.of(2026, 12, 20)

    @Test
    fun theStatedLengthWinsOverASingleGap() {
        val entries = listOf(entry("2026-10-27", 1), entry("2026-12-08", 2))
        val estimate = CycleCalculator.estimate(
            entries,
            CycleSettings(averageCycleLength = 28, periodLength = 5),
            today
        )
        assertEquals("her answer is the length used", 28, estimate.cycleLengthUsed)
        // 8 December + 28 days.
        assertEquals(LocalDate.of(2027, 1, 5), estimate.nextPeriodStart)
    }

    @Test
    fun withoutHerAnswerASingleGapIsUsedButCalledRough() {
        val entries = listOf(entry("2026-10-27", 1), entry("2026-12-08", 2))
        val estimate = CycleCalculator.estimate(entries, CycleSettings(periodLength = 5), today)
        assertEquals(42, estimate.cycleLengthUsed)
        assertTrue("one gap is not history", estimate.confidence == com.lumi.domain.model.EstimateConfidence.ROUGH)
    }

    @Test
    fun twoGapsUseTheMiddleOneNotTheAverage() {
        // 27, 27 and 45 days: the average would be 33, the middle is 27.
        val entries = listOf(
            entry("2026-09-01", 1), entry("2026-09-28", 2), entry("2026-10-25", 3), entry("2026-12-09", 4)
        )
        val estimate = CycleCalculator.estimate(entries, CycleSettings(periodLength = 5), today)
        assertEquals(27, estimate.cycleLengthUsed)
        assertTrue(estimate.confidence == com.lumi.domain.model.EstimateConfidence.BASED_ON_HISTORY)
    }
}
