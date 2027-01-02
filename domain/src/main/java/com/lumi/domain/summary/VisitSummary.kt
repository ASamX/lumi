package com.lumi.domain.summary

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Language
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * A one-page summary she can hand to a doctor.
 *
 * It is built on the phone from what she already recorded: how many periods, how far apart, the
 * symptoms she logged and how often, her sleep and her energy. It deliberately leaves out her
 * journal and the notes she wrote with a check-in: a page she hands to someone else must not carry
 * the things the app promises stay on her phone. Everything in it is something she chose to record
 * in a numbered answer, and the page says what it left out.
 */
/** The window the summary covers. Her choice, because a visit is about a period of time. */
data class SummaryRange(val from: LocalDate, val to: LocalDate) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(from) && !date.isAfter(to)

    companion object {
        fun lastDays(days: Long, today: LocalDate = LocalDate.now()): SummaryRange =
            SummaryRange(from = today.minusDays(days), to = today)
    }
}

/**
 * What goes on the page. Each one is hers to leave out: a summary she hands over should carry what
 * she meant to show and nothing else.
 */
enum class SummarySection { PERIODS, SYMPTOMS, MOODS, SLEEP_ENERGY }

object VisitSummary {

    private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun build(
        entries: List<CycleEntry>,
        checkIns: List<CheckIn>,
        settings: CycleSettings,
        language: Language,
        today: LocalDate = LocalDate.now(),
        symptomName: (String) -> String,
        moodName: (String) -> String,
        range: SummaryRange = SummaryRange.lastDays(180, today),
        sections: Set<SummarySection> = SummarySection.entries.toSet(),
        /**
         * Whether the two safety lines are appended. The screen builds the editable part without
         * them and adds them back itself, so the preview can change the content but never the
         * sentence that says what the page is and what it left out.
         */
        includeSafety: Boolean = true
    ): String {
        val arabic = language == Language.ARABIC
        val sorted = entries.filter { range.contains(it.startDate) }.sortedBy { it.startDate }
        val lines = mutableListOf<String>()

        lines += if (arabic) "ملخص لزيارة الدكتورة" else "Summary for a doctor's visit"
        lines += if (arabic) "التاريخ: ${today.format(dateFormat)}" else "Date: ${today.format(dateFormat)}"
        lines += if (arabic) {
            "الفترة: من ${range.from.format(dateFormat)} لـ ${range.to.format(dateFormat)}"
        } else {
            "Period covered: ${range.from.format(dateFormat)} to ${range.to.format(dateFormat)}"
        }
        lines += ""

        if (SummarySection.PERIODS !in sections) {
            // Left out on purpose, and the page says so rather than looking empty by accident.
            lines += if (arabic) "الدورات: مش موجودة في الملخص ده." else "Periods: left out of this summary."
        } else if (sorted.isEmpty()) {
            lines += if (arabic) "مفيش دورات مسجلة." else "No periods recorded."
        } else {
            val gaps = sorted.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.startDate, b.startDate) }
                .filter { it in 15..60 }
            lines += if (arabic) {
                "عدد الدورات المسجلة: ${sorted.size}"
            } else {
                "Periods recorded: ${sorted.size}"
            }
            lines += if (arabic) {
                "آخر دورة بدأت: ${sorted.last().startDate.format(dateFormat)}"
            } else {
                "Last period started: ${sorted.last().startDate.format(dateFormat)}"
            }
            if (gaps.isNotEmpty()) {
                lines += if (arabic) {
                    "المدة بين الدورات: من ${gaps.min()} لـ ${gaps.max()} يوم"
                } else {
                    "Days between periods: ${gaps.min()} to ${gaps.max()}"
                }
            }
            settings.averageCycleLength?.let { length ->
                lines += if (arabic) {
                    "طول الدورة اللي أنا كتبته: $length يوم"
                } else {
                    "Cycle length I entered: $length days"
                }
            }
            settings.periodLength?.let { length ->
                lines += if (arabic) {
                    "مدة الدورة نفسها: $length يوم"
                } else {
                    "Bleeding usually lasts: $length days"
                }
            }
        }

        lines += ""
        val wanted = sections - SummarySection.PERIODS
        val recent = checkIns.filter { range.contains(it.date) }
        if (wanted.isEmpty()) {
            lines += if (arabic) "التسجيلات اليومية: مش موجودة في الملخص ده." else "Daily check-ins: left out of this summary."
        } else if (recent.isEmpty()) {
            lines += if (arabic) {
                "مفيش تسجيلات يومية في الفترة دي. لو حبيتي، سجّلي يوم واحد وهو هيبان هنا."
            } else {
                "No daily check-ins in this period. One logged day is enough to show up here."
            }
        } else {
            lines += if (arabic) {
                "التسجيلات اليومية في الفترة: ${recent.size}"
            } else {
                "Daily check-ins in this period: ${recent.size}"
            }
            val symptomCounts = recent
                .flatMap { it.symptoms }
                .groupingBy { it.symptom.id }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
            if (symptomCounts.isNotEmpty() && SummarySection.SYMPTOMS in sections) {
                lines += if (arabic) "الأعراض اللي سجلتها:" else "Symptoms I logged:"
                symptomCounts.forEach { (symptom, count) ->
                    lines += "  - ${symptomName(symptom)}: $count"
                }
            }
            val moods = recent.groupingBy { it.mood.id }.eachCount().entries.sortedByDescending { it.value }
            if (moods.isNotEmpty() && SummarySection.MOODS in sections) {
                lines += if (arabic) "الحالة اللي سجلتها:" else "Moods I logged:"
                moods.forEach { (mood, count) ->
                    lines += "  - ${moodName(mood)}: $count"
                }
            }
            recent.mapNotNull { it.sleep }.takeIf { it.isNotEmpty() && SummarySection.SLEEP_ENERGY in sections }?.let { values ->
                lines += if (arabic) {
                    "متوسط النوم: ${"%.1f".format(values.average())} من ٥"
                } else {
                    "Average sleep: ${"%.1f".format(values.average())} out of 5"
                }
            }
            recent.mapNotNull { it.energy }.takeIf { it.isNotEmpty() && SummarySection.SLEEP_ENERGY in sections }?.let { values ->
                lines += if (arabic) {
                    "متوسط الطاقة: ${"%.1f".format(values.average())} من ٥"
                } else {
                    "Average energy: ${"%.1f".format(values.average())} out of 5"
                }
            }
        }

        if (includeSafety) {
            lines += ""
            lines += safetyLines(language)
        }
        return lines.joinToString("\n")
    }

    /**
     * The two lines that make the page honest. They are not part of what she can edit: a summary
     * that says it is not a diagnosis only while nobody has deleted the line is not saying it.
     */
    fun safetyLines(language: Language): String {
        val arabic = language == Language.ARABIC
        return if (arabic) {
            "الملخص ده مش تشخيص، وهو مبني على اللي أنا سجلته بنفسي. " +
                "يومياتي وملاحظاتي مش موجودة هنا، لأنها بتفضل على تليفوني."
        } else {
            "This summary is not a diagnosis, and it is built only from what I recorded myself. " +
                "My journal and my own notes are not here, because they stay on my phone."
        }
    }
}
