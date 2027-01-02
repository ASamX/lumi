package com.lumi.app.summary

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.summary.SummaryRange
import com.lumi.domain.summary.SummarySection
import com.lumi.domain.summary.VisitSummary
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The summary is what she hands to someone else, so the test that matters most is the one that
 * proves her journal and her own words are not in it.
 */
class VisitSummaryTest {

    private val today = LocalDate.of(2027, 1, 1)

    private fun entry(date: String, id: Long = 1) =
        CycleEntry(id = id, startDate = LocalDate.parse(date), createdAtMillis = 0)

    private fun checkIn(date: String, note: String?) = CheckIn(
        id = 1,
        date = LocalDate.parse(date),
        mood = Mood.TIRED,
        note = note,
        createdAtMillis = 0,
        symptoms = listOf(SymptomSeverity(symptom = com.lumi.domain.model.Symptom.CRAMPS, severity = 2))
    )

    private fun build(checkIns: List<CheckIn>, entries: List<CycleEntry> = listOf(entry("2026-12-08"))) =
        VisitSummary.build(
            entries = entries,
            checkIns = checkIns,
            settings = CycleSettings(averageCycleLength = 28, periodLength = 5),
            language = Language.ENGLISH,
            today = today,
            symptomName = { it },
            moodName = { it }
        )

    @Test
    fun theNumbersSheRecordedAreInIt() {
        val text = build(listOf(checkIn("2026-12-20", null), checkIn("2026-12-21", null)))
        assertTrue(text.contains("Periods recorded: 1"))
        assertTrue(text.contains("Cycle length I entered: 28 days"))
        assertTrue(text.contains("Daily check-ins in this period: 2"))
        assertTrue(text.contains("cramps"))
    }

    @Test
    fun herOwnWordsAreNotInIt() {
        val text = build(listOf(checkIn("2026-12-20", "I could not stop crying today.")))
        assertFalse("a check-in note must never leave the phone", text.contains("could not stop crying"))
    }

    @Test
    fun itSaysItIsNotADiagnosis() {
        val text = build(emptyList())
        assertTrue(text.contains("not a diagnosis"))
        assertTrue(text.contains("stay on my phone"))
    }

    @Test
    fun anEmptyRecordStillMakesAPage() {
        val text = build(emptyList(), entries = emptyList())
        assertTrue(text.contains("No periods recorded"))
        assertTrue(text.contains("No daily check-ins"))
    }

    @Test
    fun thePeriodSheChoseIsTheOnlyOneCovered() {
        val wide = build(listOf(checkIn("2026-12-20", null)))
        val narrow = VisitSummary.build(
            entries = listOf(entry("2026-12-08")),
            checkIns = listOf(checkIn("2026-12-20", null), checkIn("2026-06-01", null)),
            settings = CycleSettings(averageCycleLength = 28, periodLength = 5),
            language = Language.ENGLISH,
            today = today,
            symptomName = { it },
            moodName = { it },
            range = SummaryRange(from = LocalDate.of(2026, 12, 1), to = today)
        )
        assertTrue(wide.contains("Period covered"))
        assertTrue(narrow.contains("1 Dec 2026"))
        // The June check-in is outside the window, so only one is counted.
        assertTrue(narrow.contains("Daily check-ins in this period: 1"))
    }

    @Test
    fun aSectionSheTurnsOffIsSaidToBeLeftOut() {
        val without = VisitSummary.build(
            entries = listOf(entry("2026-12-08")),
            checkIns = listOf(checkIn("2026-12-20", null)),
            settings = CycleSettings(averageCycleLength = 28, periodLength = 5),
            language = Language.ENGLISH,
            today = today,
            symptomName = { it },
            moodName = { it },
            sections = setOf(SummarySection.SYMPTOMS)
        )
        assertTrue("the page must say the periods were left out", without.contains("Periods: left out"))
        assertTrue(without.contains("Symptoms I logged"))
    }

    @Test
    fun leavingEverythingOutStillLeavesAPageThatSaysSo() {
        val empty = VisitSummary.build(
            entries = emptyList(),
            checkIns = emptyList(),
            settings = CycleSettings(),
            language = Language.ENGLISH,
            today = today,
            symptomName = { it },
            moodName = { it },
            sections = emptySet()
        )
        assertTrue(empty.contains("left out of this summary"))
        assertTrue(empty.contains("not a diagnosis"))
    }

    @Test
    fun theSafetyLinesSurviveAnEditedPreview() {
        // What the screen does: build the editable part without the safety lines, let her change
        // it, then add them back. Editing can never remove the sentence that says what the page is.
        val editable = VisitSummary.build(
            entries = listOf(entry("2026-12-08")),
            checkIns = listOf(checkIn("2026-12-20", null)),
            settings = CycleSettings(averageCycleLength = 28, periodLength = 5),
            language = Language.ENGLISH,
            today = today,
            symptomName = { it },
            moodName = { it },
            includeSafety = false
        )
        assertFalse("the editable part must not carry the safety lines", editable.contains("not a diagnosis"))
        val edited = editable.replace("Periods recorded: 1", "Periods recorded: one")
        val sent = edited + "\n\n" + VisitSummary.safetyLines(Language.ENGLISH)
        assertTrue(sent.contains("Periods recorded: one"))
        assertTrue(sent.contains("not a diagnosis"))
        assertTrue(sent.contains("My journal and my own notes are not here"))
    }
}