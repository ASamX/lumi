package com.lumi.domain.model

import java.time.LocalDate

enum class Language(val code: String) {
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(code: String?): Language =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class Regularity { REGULAR, IRREGULAR, UNSURE }

enum class LumiPersonality { GENTLE, PLAYFUL, BALANCED }

enum class CheckInSchedule { MORNING, AFTERNOON, EVENING, CUSTOM, NONE }

enum class CyclePhase { MENSTRUAL, FOLLICULAR, OVULATION, LUTEAL, UNKNOWN }

enum class EstimateConfidence { NONE, ROUGH, BASED_ON_HISTORY }

enum class Mood(val id: String) {
    CALM("calm"),
    TIRED("tired"),
    LOW("low"),
    IRRITABLE("irritable"),
    BRIGHT("bright");

    companion object {
        fun fromId(id: String?): Mood? = entries.firstOrNull { it.id == id }
    }
}

enum class LumiState { IDLE, GREETING, THINKING, COMFORTING }

enum class NourishKind { DRINK, FOOD }

/** How heavy a period day was, when she chooses to say. */
enum class FlowLevel(val id: String) {
    LIGHT("light"),
    MEDIUM("medium"),
    HEAVY("heavy");

    companion object {
        fun fromId(id: String?): FlowLevel? = entries.firstOrNull { it.id == id }
    }
}

/**
 * The symptoms a check-in can record.
 *
 * A fixed list, so the calendar markers, the insights counts and a saved entry all read the
 * same thing back. Nothing here is a diagnosis.
 */
enum class Symptom(val id: String) {
    CRAMPS("cramps"),
    HEADACHE("headache"),
    BACK_PAIN("back_pain"),
    BLOATING("bloating"),
    TENDER_BREASTS("tender_breasts"),
    NAUSEA("nausea"),
    FATIGUE("fatigue"),
    ACNE("acne"),
    CRAVINGS("cravings"),
    DIZZINESS("dizziness"),
    INSOMNIA("insomnia");

    companion object {
        fun fromId(id: String?): Symptom? = entries.firstOrNull { it.id == id }
    }
}

/** One symptom and how strong it felt, from 1 to 5. */
data class SymptomSeverity(val symptom: Symptom, val severity: Int) {

    companion object {
        const val MIN = 1
        const val MAX = 5

        fun clamp(value: Int): Int = value.coerceIn(MIN, MAX)
    }
}

data class CycleEntry(
    val id: Long,
    val startDate: LocalDate,
    val createdAtMillis: Long,
    /** The day she says it ended. Null while it is open, or when she did not say. */
    val endDate: LocalDate? = null,
    val flow: FlowLevel? = null,
    val spotting: Boolean = false,
    /** Her own words about this period. Encrypted on the phone and never uploaded. */
    val notes: String? = null
) {
    /**
     * The days this period covers on the calendar.
     *
     * An end date she gave wins. Without one, the period length she answered is used, and with
     * neither, only the start day is marked — the calendar never draws days she did not record.
     */
    fun recordedDays(periodLength: Int?): List<LocalDate> {
        val last = endDate
            ?: periodLength?.let { startDate.plusDays((it - 1).coerceAtLeast(0).toLong()) }
            ?: startDate
        if (last.isBefore(startDate)) return listOf(startDate)
        val days = ArrayList<LocalDate>()
        var day = startDate
        while (!day.isAfter(last) && days.size < 15) {
            days.add(day)
            day = day.plusDays(1)
        }
        return days
    }
}

data class CycleSettings(
    val averageCycleLength: Int? = null,
    val periodLength: Int? = null,
    val regularity: Regularity = Regularity.UNSURE,
    val lastPeriodStart: LocalDate? = null
)

data class CycleEstimate(
    val nextPeriodStart: LocalDate?,
    val daysUntilNext: Long?,
    val phase: CyclePhase,
    val pmsWindowStart: LocalDate?,
    val confidence: EstimateConfidence,
    val cycleLengthUsed: Int?,
    val lastPeriodStart: LocalDate?,
    val isLate: Boolean = false,
    val cyclesUsed: Int = 0,
    val onRecordedPeriodDay: Boolean = false,
    /**
     * Her last record is old enough that the date is a guess rolled forward, not a prediction.
     * The screen says so instead of showing a confident-looking date.
     */
    val staleRecord: Boolean = false,
    /**
     * When her recorded cycles disagree by more than a few days, the estimate is a window and not
     * a single date. A single date built on an irregular history reads as precision she does not
     * have, and she plans around it.
     */
    val windowStart: LocalDate? = null,
    val windowEnd: LocalDate? = null
) {
    val hasData: Boolean get() = nextPeriodStart != null
}

data class CheckIn(
    val id: Long,
    val date: LocalDate,
    val mood: Mood,
    val note: String?,
    val createdAtMillis: Long,
    val symptoms: List<SymptomSeverity> = emptyList(),
    /** 1 to 5, or null when she skipped the question. */
    val energy: Int? = null,
    /** 1 to 5, or null when she skipped the question. */
    val sleep: Int? = null
)

/** What the check-in screen is about to save. Only the mood is required. */
data class CheckInDraft(
    val date: LocalDate,
    val mood: Mood,
    val symptoms: List<SymptomSeverity> = emptyList(),
    val energy: Int? = null,
    val sleep: Int? = null,
    val note: String? = null
)

data class JournalEntry(
    val id: Long,
    val createdAtMillis: Long,
    val title: String,
    val body: String,
    /** How she felt when she wrote it, if she picked one. */
    val mood: Mood? = null,
    /** Free tags she typed, kept as she wrote them. */
    val tags: List<String> = emptyList(),
    /** A note only she reads, encrypted like the rest of the entry. */
    val privateNote: String? = null
)

data class NourishItem(
    val id: String,
    val kind: NourishKind,
    val nameEn: String,
    val nameAr: String,
    val whyEn: String,
    val whyAr: String,
    val quantityEn: String,
    val quantityAr: String
) {
    fun name(language: Language): String = if (language == Language.ARABIC) nameAr else nameEn
    fun why(language: Language): String = if (language == Language.ARABIC) whyAr else whyEn
    fun quantity(language: Language): String = if (language == Language.ARABIC) quantityAr else quantityEn
}

/** Light, dark, or whatever the phone is doing. Light is the default. */
enum class ThemeChoice { LIGHT, DARK, SYSTEM }

data class UserPreferences(
    val language: Language = Language.ENGLISH,
    val favouriteIds: Set<String> = emptySet(),
    val dislikedIds: Set<String> = emptySet(),
    val dietary: Set<String> = emptySet(),
    val allergies: String = "",
    val personality: LumiPersonality = LumiPersonality.GENTLE,
    val checkInSchedule: CheckInSchedule = CheckInSchedule.NONE,
    val onboardingComplete: Boolean = false,
    val lastTab: String? = null,
    /** Small JPEG of her chosen photo, base64. Null when she has not picked one. */
    val photoThumb: String? = null,
    val checkInsEnabled: Boolean = true,
    /** Which of morning, afternoon and evening Lumi is allowed to start a conversation. */
    val checkInSlots: Set<CheckInTime> = setOf(CheckInTime.MORNING, CheckInTime.EVENING),
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 8,
    /** Keep cycle and symptom words out of the lock-screen preview. */
    val lockScreenPrivate: Boolean = true,
    val adaptiveCheckIns: Boolean = true,
    /** Optional AI replies; Lumi's own script always answers when this is off. */
    val aiRepliesEnabled: Boolean = false,
    /**
     * Whether the search box also looks inside her journal. Off by default: a search field is the
     * one place someone else might type, and her diary should not answer a stranger's query.
     */
    val searchIncludesJournal: Boolean = false,
    /**
     * The last few things she searched for, so the box can offer them back. Queries only: never a
     * result, never a snippet, and never anything from the journal. It stays on the phone.
     */
    val searchHistory: List<String> = emptyList(),
    /**
     * Whether the breathing exercise plays its soft tone. Off by default: a wellness app that
     * starts making noise in a quiet room is a problem, not a feature. Kept here so it survives
     * leaving the screen and the phone being restarted.
     */
    val breathingSound: Boolean = false,
    /**
     * Quiet mode: the robot stays, and stops speaking on its own. Her screens, her buttons and
     * anything she asks for still answer; what goes quiet is the unprompted line.
     */
    val quietMode: Boolean = false,
    val theme: ThemeChoice = ThemeChoice.LIGHT,
    /** Recipe ids she saved. Separate from [favouriteIds], which belong to the older items. */
    val favouriteRecipes: Set<String> = emptySet(),
    /** What she has at home, by ingredient id, for the kitchen assistant. */
    val pantry: Set<String> = emptySet(),
    /** Her comfort kit, each item as "category|label", in the words she chose. */
    val comfortKit: Set<String> = emptySet(),
    /** The robot's look: colour, backdrop and how it greets her. Shape never changes. */
    val robotColor: String = "default",
    val robotBackground: String = "cream",
    val robotGreeting: String = "gentle",
    /** What she calls the robot. Empty means Lumi. */
    val robotName: String = "",
    /** The small extra on the robot: none, flower, bow, scarf or star. */
    val robotAccessory: String = "none",
    /** What Lumi is wearing: none, an apron, a collar or a belt. Drawn on the body, not a new shape. */
    val robotOutfit: String = "none",
    /**
     * Whether the account keeps a copy of her records. Off means nothing new is copied; what is
     * already there stays until she deletes her account.
     */
    val backupEnabled: Boolean = true
)

data class LumiMessage(
    val textEn: String,
    val textAr: String,
    val state: LumiState
) {
    fun text(language: Language): String = if (language == Language.ARABIC) textAr else textEn
}
