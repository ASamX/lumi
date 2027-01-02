package com.lumi.domain.insights

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import java.time.LocalDate

/** How much evidence an observation rests on, said plainly instead of implied. */
enum class Evidence { THIN, SOME, STRONG }

/**
 * One thing Lumi noticed, with the receipts.
 *
 * Every observation carries what it was built from, how many entries or days it used, the date
 * range it covers and how strong the evidence is. A thin one is labelled thin and never phrased
 * as a fact about her.
 */
data class Observation(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val usedEntries: Int,
    val usedDays: Int,
    val from: LocalDate,
    val to: LocalDate,
    val evidence: Evidence
)

object PersonalInsights {

    fun observations(
        checkIns: List<CheckIn>,
        today: LocalDate,
        dismissed: Set<String> = emptySet()
    ): List<Observation> {
        if (checkIns.isEmpty()) return emptyList()
        val inside = checkIns.filter { !it.date.isAfter(today) }.sortedBy { it.date }
        if (inside.isEmpty()) return emptyList()
        val from = inside.first().date
        val to = inside.last().date
        val result = mutableListOf<Observation>()

        val symptomDays = mutableMapOf<Symptom, MutableSet<LocalDate>>()
        inside.forEach { checkIn ->
            checkIn.symptoms.forEach { entry ->
                symptomDays.getOrPut(entry.symptom) { mutableSetOf() }.add(checkIn.date)
            }
        }
        symptomDays.maxByOrNull { it.value.size }?.let { (symptom, days) ->
            if (days.size >= 2) {
                result += Observation(
                    id = "symptom:" + symptom.name,
                    titleAr = "أكتر حاجة سجلتيها",
                    titleEn = "What you logged most",
                    bodyAr = "ظهر في ${days.size} يوم من اللي سجلتيه.",
                    bodyEn = "It came up on ${days.size} of the days you logged.",
                    usedEntries = inside.size,
                    usedDays = days.size,
                    from = from,
                    to = to,
                    evidence = when {
                        days.size >= 5 -> Evidence.STRONG
                        days.size >= 3 -> Evidence.SOME
                        else -> Evidence.THIN
                    }
                )
            }
        }

        inside.groupBy { it.mood }.maxByOrNull { it.value.size }?.let { (mood, entries) ->
            if (entries.size >= 3) {
                result += Observation(
                    id = "mood:" + mood.id,
                    titleAr = "المزاج اللي بيتكرر",
                    titleEn = "The mood that keeps coming back",
                    bodyAr = "سجلتي ${moodAr(mood)} في ${entries.size} مرة.",
                    bodyEn = "You logged ${moodEn(mood)} ${entries.size} times.",
                    usedEntries = entries.size,
                    usedDays = entries.map { it.date }.distinct().size,
                    from = from,
                    to = to,
                    evidence = when {
                        entries.size >= 8 -> Evidence.STRONG
                        entries.size >= 5 -> Evidence.SOME
                        else -> Evidence.THIN
                    }
                )
            }
        }

        val sleep = inside.mapNotNull { it.sleep }
        if (sleep.size >= 4) {
            val average = sleep.average()
            result += Observation(
                id = "sleep",
                titleAr = "نومك في المتوسط",
                titleEn = "Your sleep on average",
                bodyAr = "متوسط نومك ${"%.1f".format(average)} من ٥، في ${sleep.size} يوم جاوبتي فيهم.",
                bodyEn = "Your sleep averages ${"%.1f".format(average)} out of 5, across ${sleep.size} days you answered.",
                usedEntries = sleep.size,
                usedDays = sleep.size,
                from = from,
                to = to,
                evidence = if (sleep.size >= 10) Evidence.STRONG else Evidence.SOME
            )
        }

        return result.filter { it.id !in dismissed }
    }

    private fun moodAr(mood: Mood): String = when (mood) {
        Mood.CALM -> "هادية"
        Mood.TIRED -> "تعبانة"
        Mood.LOW -> "مكتئبة"
        Mood.IRRITABLE -> "متنرفزة"
        Mood.BRIGHT -> "منورة"
    }

    private fun moodEn(mood: Mood): String = when (mood) {
        Mood.CALM -> "calm"
        Mood.TIRED -> "tired"
        Mood.LOW -> "low"
        Mood.IRRITABLE -> "irritable"
        Mood.BRIGHT -> "bright"
    }
}
