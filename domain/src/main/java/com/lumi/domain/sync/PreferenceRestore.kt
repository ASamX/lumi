package com.lumi.domain.sync

/**
 * What an account already knows about her answers, and what this phone should take from it.
 *
 * The rule is the one the rest of the restore follows: the phone is never overwritten. A value
 * she gave on this phone wins, even if the account says something else, and only the gaps are
 * filled. Without that, signing in could undo an answer she just gave.
 *
 * The second rule is the one the app got wrong: an answer she has already given is never asked
 * for again. If the account holds her onboarding answers, this phone finishes onboarding from
 * them instead of showing her the same questions a second time.
 */
data class RestorableAnswers(
    val onboardingComplete: Boolean = false,
    val language: String? = null,
    val favourites: Set<String> = emptySet(),
    val dislikes: Set<String> = emptySet(),
    val dietary: Set<String> = emptySet(),
    val allergies: String = "",
    val personality: String? = null,
    val checkInSchedule: String? = null,
    val cycleLength: Int? = null,
    val periodLength: Int? = null,
    val regularity: String? = null,
    val lastPeriodStart: String? = null
) {
    /** True when there is at least one answer here worth restoring. */
    val hasAnyAnswer: Boolean
        get() = favourites.isNotEmpty() || dislikes.isNotEmpty() || dietary.isNotEmpty() ||
            allergies.isNotBlank() || personality != null || checkInSchedule != null ||
            cycleLength != null || periodLength != null || lastPeriodStart != null
}

/** The writes to make on this phone. Null means "leave what is here". */
data class RestoreWrites(
    val language: String? = null,
    val favourites: Set<String>? = null,
    val dislikes: Set<String>? = null,
    val dietary: Set<String>? = null,
    val allergies: String? = null,
    val personality: String? = null,
    val checkInSchedule: String? = null,
    val cycleLength: Int? = null,
    val periodLength: Int? = null,
    val regularity: String? = null,
    val lastPeriodStart: String? = null,
    /** True when this phone should stop asking her the onboarding questions. */
    val finishOnboarding: Boolean = false
) {
    val isEmpty: Boolean
        get() = language == null && favourites == null && dislikes == null && dietary == null &&
            allergies == null && personality == null && checkInSchedule == null &&
            cycleLength == null && periodLength == null && regularity == null &&
            lastPeriodStart == null && !finishOnboarding
}

object PreferenceRestore {

    fun plan(local: RestorableAnswers, remote: RestorableAnswers): RestoreWrites {
        // A phone that already finished onboarding is not touched: it is not missing anything,
        // and a second phone's answers must not rewrite the first one's.
        if (local.onboardingComplete) return RestoreWrites()
        if (!remote.hasAnyAnswer) return RestoreWrites()

        val favourites = remote.favourites.takeIf { local.favourites.isEmpty() && it.isNotEmpty() }
        val dislikes = remote.dislikes.takeIf { local.dislikes.isEmpty() && it.isNotEmpty() }
        val dietary = remote.dietary.takeIf { local.dietary.isEmpty() && it.isNotEmpty() }
        val allergies = remote.allergies.takeIf { local.allergies.isBlank() && it.isNotBlank() }
        val language = remote.language?.takeIf { local.language == null }
        val personality = remote.personality?.takeIf { local.personality == null }
        val schedule = remote.checkInSchedule?.takeIf { local.checkInSchedule == null }

        // The cycle answers travel together: a phone with any of them is a phone she already
        // answered on, so the account copy must not fill the rest and mix two sets.
        val localCycleEmpty = local.cycleLength == null && local.periodLength == null &&
            local.lastPeriodStart == null &&
            (local.regularity == null || local.regularity == "UNSURE")
        val cycleLength = remote.cycleLength.takeIf { localCycleEmpty }
        val periodLength = remote.periodLength.takeIf { localCycleEmpty }
        val lastPeriodStart = remote.lastPeriodStart?.takeIf { localCycleEmpty }
        val regularity = remote.regularity?.takeIf { localCycleEmpty && it != "UNSURE" }

        val fillsAnything = favourites != null || dislikes != null || dietary != null ||
            allergies != null || personality != null || schedule != null || cycleLength != null ||
            periodLength != null || lastPeriodStart != null

        return RestoreWrites(
            language = language,
            favourites = favourites,
            dislikes = dislikes,
            dietary = dietary,
            allergies = allergies,
            personality = personality,
            checkInSchedule = schedule,
            cycleLength = cycleLength,
            periodLength = periodLength,
            regularity = regularity,
            lastPeriodStart = lastPeriodStart,
            // She finished onboarding on the account, and this phone now holds her answers: the
            // questions are answered, so they are not asked again.
            finishOnboarding = remote.onboardingComplete && fillsAnything
        )
    }
}
