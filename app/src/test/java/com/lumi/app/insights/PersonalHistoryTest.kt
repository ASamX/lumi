package com.lumi.app.insights

import com.lumi.domain.insights.Evidence
import com.lumi.domain.insights.PersonalHistory
import com.lumi.domain.insights.TimelineKind
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Personal understanding is drawn from what she recorded, and every card says how much of it
 * there is. Nothing here draws a conclusion about her health, and nothing counts a day she never
 * logged as a zero.
 */
class PersonalHistoryTest {

    private val today = LocalDate.of(2027, 1, 1) // a Friday

    private fun checkIn(
        daysAgo: Long,
        mood: Mood = Mood.CALM,
        symptoms: List<Symptom> = emptyList()
    ) = CheckIn(
        id = daysAgo,
        date = today.minusDays(daysAgo),
        mood = mood,
        note = null,
        createdAtMillis = 0L,
        symptoms = symptoms.map { SymptomSeverity(it, 3) }
    )

    @Test
    fun theTimelinePutsTheNewestDayFirst() {
        val timeline = PersonalHistory.timeline(
            entries = listOf(CycleEntry(1L, today.minusDays(20), 0L, endDate = today.minusDays(16))),
            checkIns = listOf(checkIn(2), checkIn(9)),
            today = today
        )
        assertEquals(today.minusDays(2), timeline.first().date)
        assertEquals(today.minusDays(20), timeline.last().date)
        assertTrue(timeline.any { it.kind == TimelineKind.PERIOD_ENDED })
    }

    @Test
    fun aDayInTheFutureIsNotOnTheTimeline() {
        val timeline = PersonalHistory.timeline(
            entries = listOf(CycleEntry(1L, today.plusDays(5), 0L)),
            checkIns = listOf(checkIn(-3)),
            today = today
        )
        assertTrue(timeline.isEmpty())
    }

    @Test
    fun aWeekWithNothingInItIsZeroDaysAndNotAGapInTheRecord() {
        val series = PersonalHistory.moodHistory(listOf(checkIn(0), checkIn(1)), today)
        assertEquals(PersonalHistory.WEEKS, series!!.points.size)
        assertEquals(0, series.points.first().days)
        assertEquals(2, series.points.last().days)
    }

    @Test
    fun theMoodSeriesIsTheMoodSheLoggedMost() {
        val series = PersonalHistory.moodHistory(
            listOf(
                checkIn(1, Mood.TIRED),
                checkIn(2, Mood.TIRED),
                checkIn(3, Mood.CALM)
            ),
            today,
            moodName = { it.name.lowercase() }
        )!!
        assertEquals("history:mood:tired", series.id)
        assertEquals(2, series.usedDays)
        assertEquals(Evidence.THIN, series.evidence)
    }

    @Test
    fun theSymptomSeriesCountsTheDaysNotTheTaps() {
        val series = PersonalHistory.symptomHistory(
            listOf(
                checkIn(1, symptoms = listOf(Symptom.CRAMPS, Symptom.HEADACHE)),
                checkIn(1, symptoms = listOf(Symptom.CRAMPS)),
                checkIn(2, symptoms = listOf(Symptom.CRAMPS)),
                checkIn(3, symptoms = listOf(Symptom.HEADACHE))
            ),
            today
        )!!
        assertEquals("history:symptom:cramps", series.id)
        // Two days had cramps, not three taps.
        assertEquals(2, series.usedDays)
    }

    @Test
    fun withNothingLoggedThereIsNoHistoryToShow() {
        assertNull(PersonalHistory.moodHistory(emptyList(), today))
        assertNull(PersonalHistory.symptomHistory(emptyList(), today))
    }

    @Test
    fun theEvidenceGrowsWithTheDaysBehindIt() {
        val many = (0L until 12L).map { checkIn(it) }
        assertEquals(Evidence.STRONG, PersonalHistory.moodHistory(many, today)!!.evidence)
        val few = (0L until 3L).map { checkIn(it) }
        assertEquals(Evidence.THIN, PersonalHistory.moodHistory(few, today)!!.evidence)
    }
}
