package com.lumi.app.memory

import com.lumi.domain.memory.DerivedInsights
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The counts are counted, not inferred, and never become a trait. */
class DerivedInsightsTest {

    private val today = LocalDate.of(2026, 12, 31)

    private fun checkIn(day: LocalDate, vararg symptoms: Symptom) = CheckIn(
        id = day.toEpochDay(),
        date = day,
        mood = Mood.CALM,
        note = null,
        createdAtMillis = 0,
        symptoms = symptoms.map { SymptomSeverity(it, 3) }
    )

    @Test
    fun threeDistinctDaysMakeARecurringSymptom() {
        val result = DerivedInsights.recurringSymptomDays(
            listOf(
                checkIn(today.minusDays(1), Symptom.HEADACHE),
                checkIn(today.minusDays(10), Symptom.HEADACHE),
                checkIn(today.minusDays(20), Symptom.HEADACHE)
            ),
            today = today
        )
        assertEquals(1, result.size)
        assertEquals(Symptom.HEADACHE, result.first().symptom)
        assertEquals(3, result.first().days)
    }

    @Test
    fun twoDaysAreNotEnoughToSayItRecurs() {
        val result = DerivedInsights.recurringSymptomDays(
            listOf(
                checkIn(today.minusDays(1), Symptom.CRAMPS),
                checkIn(today.minusDays(5), Symptom.CRAMPS)
            ),
            today = today
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun theSameDayReportedTwiceCountsOnce() {
        val result = DerivedInsights.recurringSymptomDays(
            listOf(
                checkIn(today.minusDays(2), Symptom.FATIGUE),
                checkIn(today.minusDays(2), Symptom.FATIGUE),
                checkIn(today.minusDays(3), Symptom.FATIGUE),
                checkIn(today.minusDays(4), Symptom.FATIGUE)
            ),
            today = today
        )
        assertEquals(3, result.first().days)
    }

    @Test
    fun anythingOlderThanTheWindowIsLeftOut() {
        val result = DerivedInsights.recurringSymptomDays(
            listOf(
                checkIn(today.minusDays(1), Symptom.BLOATING),
                checkIn(today.minusDays(2), Symptom.BLOATING),
                checkIn(today.minusDays(200), Symptom.BLOATING),
                checkIn(today.minusDays(300), Symptom.BLOATING)
            ),
            today = today
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun theResultIsOrderedByHowOftenItCameUp() {
        val result = DerivedInsights.recurringSymptomDays(
            listOf(
                checkIn(today.minusDays(1), Symptom.HEADACHE, Symptom.CRAMPS),
                checkIn(today.minusDays(2), Symptom.CRAMPS),
                checkIn(today.minusDays(3), Symptom.CRAMPS),
                checkIn(today.minusDays(4), Symptom.HEADACHE)
            ),
            today = today
        )
        assertEquals(Symptom.CRAMPS, result.first().symptom)
        assertEquals(3, result.first().days)
        assertTrue("headache only reached two days", result.none { it.symptom == Symptom.HEADACHE })
    }
}
