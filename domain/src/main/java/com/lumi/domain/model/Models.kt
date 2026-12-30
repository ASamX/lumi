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

data class CycleEntry(
    val id: Long,
    val startDate: LocalDate,
    val createdAtMillis: Long
)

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
    val onRecordedPeriodDay: Boolean = false
) {
    val hasData: Boolean get() = nextPeriodStart != null
}

data class CheckIn(
    val id: Long,
    val date: LocalDate,
    val mood: Mood,
    val note: String?,
    val createdAtMillis: Long
)

data class JournalEntry(
    val id: Long,
    val createdAtMillis: Long,
    val title: String,
    val body: String
)

data class NourishItem(
    val id: String,
    val kind: NourishKind,
    val nameEn: String,
    val nameAr: String,
    val whyEn: String,
    val whyAr: String,
    val quantityEn: String,
    val quantityAr: String,
    val tags: List<String>
) {
    fun name(language: Language): String = if (language == Language.ARABIC) nameAr else nameEn
    fun why(language: Language): String = if (language == Language.ARABIC) whyAr else whyEn
    fun quantity(language: Language): String = if (language == Language.ARABIC) quantityAr else quantityEn
}

data class UserPreferences(
    val language: Language = Language.ENGLISH,
    val favouriteIds: Set<String> = emptySet(),
    val dislikedIds: Set<String> = emptySet(),
    val dietary: Set<String> = emptySet(),
    val allergies: String = "",
    val personality: LumiPersonality = LumiPersonality.GENTLE,
    val checkInSchedule: CheckInSchedule = CheckInSchedule.NONE,
    val onboardingComplete: Boolean = false,
    val lastTab: String? = null
)

data class LumiMessage(
    val textEn: String,
    val textAr: String,
    val state: LumiState
) {
    fun text(language: Language): String = if (language == Language.ARABIC) textAr else textEn
}
