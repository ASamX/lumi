package com.lumi.app.insights

import com.lumi.domain.insights.Evidence
import com.lumi.domain.insights.PersonalInsights
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** An observation is only shown with its receipts, and a thin one says it is thin. */
class PersonalInsightsTest {

    private val today = LocalDate.of(2026, 12, 31)

    private fun checkIn(
        day: LocalDate,
        mood: Mood = Mood.CALM,
        sleep: Int? = null,
        vararg symptoms: Symptom
    ) = CheckIn(
        id = day.toEpochDay(),
        date = day,
        mood = mood,
        note = null,
        createdAtMillis = 0,
        symptoms = symptoms.map { SymptomSeverity(it, 3) },
        sleep = sleep
    )

    @Test
    fun noCheckInsMeansNoObservations() {
        assertTrue(PersonalInsights.observations(emptyList(), today).isEmpty())
    }

    @Test
    fun aSymptomOnTwoDaysIsThinAndSaysSo() {
        val result = PersonalInsights.observations(
            listOf(
                checkIn(today.minusDays(1), symptoms = arrayOf(Symptom.HEADACHE)),
                checkIn(today.minusDays(2), symptoms = arrayOf(Symptom.HEADACHE))
            ),
            today
        )
        val symptom = result.first { it.id.startsWith("symptom:") }
        assertEquals(Evidence.THIN, symptom.evidence)
        assertEquals(2, symptom.usedDays)
    }

    @Test
    fun fiveDaysOfTheSameSymptomIsStrongEvidence() {
        val days = (1..5).map { checkIn(today.minusDays(it.toLong()), symptoms = arrayOf(Symptom.CRAMPS)) }
        val result = PersonalInsights.observations(days, today)
        assertEquals(Evidence.STRONG, result.first { it.id.startsWith("symptom:") }.evidence)
    }

    @Test
    fun everyObservationCarriesItsDateRangeAndSampleSize() {
        val days = (1..4).map { checkIn(today.minusDays(it.toLong()), mood = Mood.TIRED, sleep = 3) }
        PersonalInsights.observations(days, today).forEach { observation ->
            assertTrue("${observation.id} has no range", !observation.from.isAfter(observation.to))
            assertTrue("${observation.id} claims no data", observation.usedEntries > 0)
        }
    }

    @Test
    fun aDismissedObservationDoesNotComeBack() {
        val days = (1..4).map { checkIn(today.minusDays(it.toLong()), mood = Mood.LOW, sleep = 4) }
        val all = PersonalInsights.observations(days, today)
        val target = all.first()
        val filtered = PersonalInsights.observations(days, today, dismissed = setOf(target.id))
        assertTrue(filtered.none { it.id == target.id })
    }

    @Test
    fun sleepIsOnlyCountedFromTheDaysSheAnswered() {
        val days = (1..6).map { index ->
            checkIn(today.minusDays(index.toLong()), sleep = if (index <= 4) 3 else null)
        }
        val sleep = PersonalInsights.observations(days, today).firstOrNull { it.id == "sleep" }
        assertEquals(4, sleep?.usedEntries)
    }
}
