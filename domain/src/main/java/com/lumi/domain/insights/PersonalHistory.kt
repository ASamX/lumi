package com.lumi.domain.insights

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One thing that happened on a day, in her own record. */
enum class TimelineKind { PERIOD_STARTED, PERIOD_ENDED, CHECK_IN }

data class TimelineEntry(
    val date: LocalDate,
    val kind: TimelineKind,
    val labelAr: String,
    val labelEn: String,
    /** The mood or flow she picked that day, when there was one. */
    val detailAr: String? = null,
    val detailEn: String? = null
)

/** One week of the history: how many days inside it she logged the thing. */
data class HistoryPoint(val weekStart: LocalDate, val days: Int)

/**
 * A short history of one thing she logged, with the evidence it rests on.
 *
 * The bars are counts of days, never a score, and the card says how many days the whole picture
 * came from. A week with nothing in it is drawn as nothing, because a gap is not a zero.
 */
data class HistorySeries(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val points: List<HistoryPoint>,
    val usedDays: Int,
    val evidence: Evidence
) {
    val maxDays: Int get() = points.maxOfOrNull { it.days } ?: 0
}

/**
 * Personal understanding: the timeline of what she recorded, and the mood and symptom history
 * drawn from it.
 *
 * Nothing here is a conclusion. Every card counts days she wrote down herself, says how many, and
 * labels how thin the evidence is. The journal is not read: it is not a record of days, and it is
 * not this screen's business.
 */
object PersonalHistory {

    /** Weeks shown in the bars. Eight is long enough to see a shape and short enough to read. */
    const val WEEKS = 8

    fun timeline(
        entries: List<CycleEntry>,
        checkIns: List<CheckIn>,
        today: LocalDate,
        limit: Int = 30,
        moodName: (Mood) -> String = { it.name.lowercase() }
    ): List<TimelineEntry> {
        val items = mutableListOf<TimelineEntry>()
        entries.filter { !it.startDate.isAfter(today) }.forEach { entry ->
            items += TimelineEntry(
                date = entry.startDate,
                kind = TimelineKind.PERIOD_STARTED,
                labelAr = "بدأت الدورة",
                labelEn = "A period started"
            )
            entry.endDate?.takeIf { !it.isAfter(today) }?.let { end ->
                items += TimelineEntry(
                    date = end,
                    kind = TimelineKind.PERIOD_ENDED,
                    labelAr = "خلصت الدورة",
                    labelEn = "The period ended"
                )
            }
        }
        checkIns.filter { !it.date.isAfter(today) }.forEach { checkIn ->
            items += TimelineEntry(
                date = checkIn.date,
                kind = TimelineKind.CHECK_IN,
                labelAr = "سجلتي يومك",
                labelEn = "You logged your day",
                detailAr = moodName(checkIn.mood),
                detailEn = moodName(checkIn.mood)
            )
        }
        return items
            .sortedWith(compareByDescending<TimelineEntry> { it.date }.thenBy { it.kind.ordinal })
            .take(limit)
    }

    fun moodHistory(
        checkIns: List<CheckIn>,
        today: LocalDate = LocalDate.now(),
        moodName: (Mood) -> String = { it.name.lowercase() }
    ): HistorySeries? {
        val inside = checkIns.filter { !it.date.isAfter(today) }
        if (inside.isEmpty()) return null
        val top = inside.groupBy { it.mood }.maxByOrNull { it.value.size }?.key ?: return null
        val points = weekly(inside.filter { it.mood == top }.map { it.date }, today)
        return HistorySeries(
            id = "history:mood:" + top.id,
            titleAr = "مزاجك: " + moodName(top),
            titleEn = "Your mood: " + moodName(top),
            points = points,
            usedDays = points.sumOf { it.days },
            evidence = evidenceFor(points.sumOf { it.days })
        )
    }

    fun symptomHistory(
        checkIns: List<CheckIn>,
        today: LocalDate = LocalDate.now(),
        symptomName: (Symptom) -> String = { it.name.lowercase() }
    ): HistorySeries? {
        val inside = checkIns.filter { !it.date.isAfter(today) }
        if (inside.isEmpty()) return null
        val counts = mutableMapOf<Symptom, MutableSet<LocalDate>>()
        inside.forEach { checkIn ->
            checkIn.symptoms.forEach { entry ->
                counts.getOrPut(entry.symptom) { mutableSetOf() }.add(checkIn.date)
            }
        }
        val top = counts.maxByOrNull { it.value.size }?.key ?: return null
        val days = counts.getValue(top).toList()
        val points = weekly(days, today)
        return HistorySeries(
            id = "history:symptom:" + top.id,
            titleAr = "الأعراض: " + symptomName(top),
            titleEn = "Symptoms: " + symptomName(top),
            points = points,
            usedDays = days.size,
            evidence = evidenceFor(days.size)
        )
    }

    /** Days per week, oldest week first, ending with the week that holds today. */
    private fun weekly(days: List<LocalDate>, today: LocalDate): List<HistoryPoint> {
        val thisWeek = weekStart(today)
        val starts = (0 until WEEKS).map { thisWeek.minusWeeks((WEEKS - 1 - it).toLong()) }
        val counted = days.filter { !it.isAfter(today) }
            .map { weekStart(it) }
            .groupingBy { it }
            .eachCount()
        return starts.map { start -> HistoryPoint(weekStart = start, days = counted[start] ?: 0) }
    }

    private fun weekStart(date: LocalDate): LocalDate =
        date.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun evidenceFor(days: Int): Evidence = when {
        days >= 10 -> Evidence.STRONG
        days >= 4 -> Evidence.SOME
        else -> Evidence.THIN
    }

    /** How far back the whole picture reaches, in days, for the line under the bars. */
    fun spanDays(points: List<HistoryPoint>): Long {
        val first = points.firstOrNull()?.weekStart ?: return 0
        val last = points.lastOrNull()?.weekStart ?: return 0
        return ChronoUnit.DAYS.between(first, last.plusWeeks(1))
    }
}
