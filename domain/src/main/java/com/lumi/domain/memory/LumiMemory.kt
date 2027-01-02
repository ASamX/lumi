package com.lumi.domain.memory

/**
 * What Lumi may remember, and the only way a memory can come to exist.
 *
 * Nothing is promoted from free text. A memory is a record she was shown, in exact words, and
 * tapped to keep. If there is no tap, there is no memory, and Lumi does not ask twice.
 */
enum class MemoryType {
    /** A food she said she likes, saved through the card. */
    FOOD_PREFERENCE,
    /** An ingredient she said she does not want. */
    DISLIKED_INGREDIENT,
    /** Safety data, not conversation material: never used as a callback. */
    ALLERGY,
    /** An activity she picked or rated herself. */
    RELAXATION_ACTIVITY,
    /** A suggestion she marked helpful. */
    HELPFUL_SUGGESTION,
    /** A suggestion she marked not helpful, kept with the same weight as a helpful one. */
    NOT_HELPFUL_SUGGESTION,
    /** Something she asked Lumi to remember, in wording she approved. */
    PINNED_FACT,
    /** A short label she confirmed, so a conversation can be resumed. */
    TOPIC_BOOKMARK
}

/** Where a memory came from, shown on its row in the memory screen. */
enum class MemorySource {
    SETTINGS,
    PINNED_BY_HER,
    RATED_BY_HER,
    CONFIRMED_IN_CHAT
}

/** Safety data follows the safety rules, so it is marked and kept out of conversation. */
enum class MemorySensitivity { ORDINARY, SAFETY }

/** One stored memory. Its label is the exact wording she approved. */
data class MemoryRecord(
    val id: String,
    val type: MemoryType,
    val label: String,
    val source: MemorySource,
    val sensitivity: MemorySensitivity = MemorySensitivity.ORDINARY,
    val createdAt: Long,
    val lastConfirmedAt: Long,
    /** Bookmarks live fourteen days; preferences have no expiry and are reconfirmed instead. */
    val expiresAt: Long? = null
) {
    /** Allergies and safety records are never conversation material. */
    val callbackAllowed: Boolean
        get() = sensitivity == MemorySensitivity.ORDINARY && type != MemoryType.ALLERGY
}

/**
 * A card waiting for her tap: the exact words, where they came from, and whether it is safety
 * data. A draft is not a memory and cannot be read as one.
 */
data class MemoryDraft(
    val id: String,
    val type: MemoryType,
    val label: String,
    val source: MemorySource,
    val sensitivity: MemorySensitivity = MemorySensitivity.ORDINARY,
    /** Extra line the card shows when the fact came out of a safety turn. */
    val needsPlainWarning: Boolean = sensitivity == MemorySensitivity.SAFETY
)

/** Where memories live, with the tombstones that stop a deleted one coming back. */
interface MemoryStore {
    suspend fun all(): List<MemoryRecord>

    /** Stores exactly one record, because she tapped the card. */
    suspend fun confirm(draft: MemoryDraft, at: Long): MemoryRecord?

    suspend fun forget(id: String, at: Long)

    /** Clears memories only: cycle records and the conversation stay where they are. */
    suspend fun forgetAll(at: Long)

    suspend fun isForgotten(id: String): Boolean
}
