package com.lumi.app.privacy

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.privacy.DataExport
import com.lumi.domain.privacy.ExportLabels
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The export is her copy of her own record, so the test is about the things that would make it
 * useless or wrong: a missing section, a date that reads backwards in Arabic, a note that never
 * made it into the file, or the word "null" standing where a value should be.
 */
class DataExportTest {

    private val english = ExportLabels(
        language = Language.ENGLISH,
        mood = { it.name.lowercase() },
        symptom = { it.name.lowercase().replace('_', ' ') }
    )

    private val arabic = english.copy(language = Language.ARABIC)

    private val periods = listOf(
        CycleEntry(
            id = 1,
            startDate = LocalDate.of(2026, 11, 21),
            createdAtMillis = 0,
            endDate = LocalDate.of(2026, 11, 25),
            flow = FlowLevel.MEDIUM,
            spotting = false,
            notes = "أول يوم كان تقيل"
        )
    )

    private val checkIns = listOf(
        CheckIn(
            id = 1,
            date = LocalDate.of(2026, 12, 30),
            mood = Mood.LOW,
            note = "صداع من الصبح",
            createdAtMillis = 0,
            symptoms = listOf(SymptomSeverity(Symptom.HEADACHE, 4)),
            energy = 2,
            sleep = 3
        )
    )

    private val journal = listOf(
        JournalEntry(
            id = 1,
            createdAtMillis = 1_798_000_000_000,
            title = "يوم طويل",
            body = "الشغل كان كتير.",
            mood = Mood.LOW,
            tags = listOf("شغل"),
            privateNote = "حاجة مش عايزة حد يعرفها"
        )
    )

    private fun build(labels: ExportLabels, withData: Boolean = true): String = DataExport.build(
        labels = labels,
        now = Instant.parse("2026-12-31T16:20:00Z"),
        zone = ZoneId.of("Africa/Cairo"),
        name = "Abdulrahman",
        email = "a@example.com",
        periods = if (withData) periods else emptyList(),
        checkIns = if (withData) checkIns else emptyList(),
        memories = if (withData) 4 else 0,
        preferences = UserPreferences(language = labels.language, aiRepliesEnabled = false, backupEnabled = true)
    )

    @Test
    fun englishExportCarriesEverySectionAndHerOwnWords() {
        val text = build(english)
        assertTrue(text.contains("Lumi - my records"))
        assertTrue(text.contains("== Periods (1) =="))
        assertTrue(text.contains("== Daily check-ins (1) =="))
        assertTrue(
            "the journal must not be in the export",
            !text.contains("== Journal") && !text.contains("الشغل كان كتير.") && !text.contains("حاجة مش عايزة حد يعرفها")
        )
        assertTrue(text.contains("Your journal is not in this file"))
        assertTrue(text.contains("== Settings =="))
        assertTrue(text.contains("2026-11-21 - 2026-11-25"))
        assertTrue(text.contains("أول يوم كان تقيل"))
        assertTrue(text.contains("صداع من الصبح"))
        assertTrue(text.contains("Abdulrahman <a@example.com>"))
        assertTrue(text.contains("headache (4/5)"))
        assertTrue(text.contains("what Lumi remembers: 4"))
        assertTrue(text.contains("backup: on"))
        assertTrue(text.contains("AI replies: off"))
    }

    @Test
    fun arabicExportIsInArabicAndDatesStayYearFirst() {
        val text = build(arabic)
        assertTrue(text.contains("لومي — سجلاتي"))
        assertTrue(text.contains("== الدورة (1) =="))
        assertTrue(text.contains("الجورنال مش في الملف ده"))
        // A range written as two ISO dates never flips direction inside Arabic text.
        assertTrue(text.contains("2026-11-21 - 2026-11-25"))
        assertTrue(text.contains("ملاحظة: صداع من الصبح"))
    }

    @Test
    fun emptyRecordsSayNoneRatherThanNothing() {
        val text = build(english, withData = false)
        assertTrue(text.contains("== Periods (0) =="))
        assertEquals(2, Regex("(?m)^none$").findAll(text).count())
    }

    @Test
    fun noStrayNullReachesTheFile() {
        val text = build(english)
        assertTrue("the export printed a null where a value belongs", !text.contains("null"))
        assertTrue(!text.contains("kotlin.Unit"))
    }

    @Test
    fun bothLanguagesHaveTheirOwnHeadings() {
        val en = build(english)
        val ar = build(arabic)
        assertTrue(en != ar)
        assertTrue(!ar.contains("== Periods"))
        assertTrue(!en.contains("== الدورة"))
    }
}
