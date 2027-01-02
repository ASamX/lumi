package com.lumi.domain.memory

/**
 * When a memory may speak, and in what words.
 *
 * Every gate below has to pass. If any one fails, Lumi says the ordinary line for the intent and
 * the memory stays silent, which is the whole design: a memory that makes her feel observed is
 * worse than no memory at all.
 */
object MemoryCallbacks {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /** The situation around this turn. Nothing here is stored about her. */
    data class Context(
        val now: Long,
        /** The current turn matched a safety route, so no memory speaks at all. */
        val safetyRoute: Boolean = false,
        /** Acute distress or panic in this turn. */
        val acuteDistress: Boolean = false,
        /** The category she just raised herself, if any. */
        val raisedCategory: MemoryType? = null,
        /** True only at the opening of a conversation. */
        val conversationOpening: Boolean = false,
        val callbacksThisConversation: Int = 0,
        val callbacksToday: Int = 0,
        /** The memory used last time, so the same one does not come twice in a row. */
        val lastCallbackMemoryId: String? = null,
        /** She asked Lumi to leave something alone. */
        val stopped: Boolean = false,
        val forgottenIds: Set<String> = emptySet()
    )

    /** One line, in both languages, with the memory it came from. */
    data class Callback(val textAr: String, val textEn: String, val memoryId: String, val reconfirms: Boolean)

    /** The memory that may speak now, or null. */
    fun choose(memories: List<MemoryRecord>, context: Context): Callback? {
        if (context.safetyRoute || context.acuteDistress || context.stopped) return null
        if (context.callbacksThisConversation > 0 || context.callbacksToday > 0) return null
        return memories
            .asSequence()
            .filter { it.callbackAllowed }
            .filter { it.id !in context.forgottenIds }
            .filter { it.id != context.lastCallbackMemoryId }
            .filter { fresh(it, context) }
            .filter { sheRaisedItOrItOpens(it, context) }
            .sortedByDescending { it.lastConfirmedAt }
            .firstOrNull()
            ?.let { line(it, context.now) }
    }

    /** Bookmarks live fourteen days. Preferences do not expire, they get reconfirmed. */
    private fun fresh(memory: MemoryRecord, context: Context): Boolean = when (memory.type) {
        MemoryType.TOPIC_BOOKMARK -> {
            val until = memory.expiresAt ?: (memory.createdAt + 14 * DAY_MS)
            context.now <= until
        }
        else -> true
    }

    /** She raised the category first, or the memory opens a conversation as a bookmark. */
    private fun sheRaisedItOrItOpens(memory: MemoryRecord, context: Context): Boolean {
        if (context.raisedCategory == memory.type) return true
        return context.conversationOpening && memory.type == MemoryType.TOPIC_BOOKMARK
    }

    private fun line(memory: MemoryRecord, now: Long): Callback? {
        val stale = memory.type != MemoryType.TOPIC_BOOKMARK && now - memory.lastConfirmedAt > 90 * DAY_MS
        return when (memory.type) {
            MemoryType.FOOD_PREFERENCE -> if (stale) Callback(
                textAr = "لسه بتحبي ${memory.label}، ولا غيّرتي رأيك؟",
                textEn = "Do you still like ${memory.label}, or have you changed your mind?",
                memoryId = memory.id,
                reconfirms = true
            ) else Callback(
                textAr = "قولتيلي إنك بتحبي ${memory.label}. تحبي أشوفلك حاجة دافية فيه النهاردة؟",
                textEn = "You told me you like ${memory.label}. Want me to find you something warm with it today?",
                memoryId = memory.id,
                reconfirms = false
            )
            MemoryType.DISLIKED_INGREDIENT -> Callback(
                textAr = "فاكرة إن ${memory.label} مش بتحبيه. تحبي أبعده عن أي اقتراح؟",
                textEn = "I remember you don't like ${memory.label}. Want me to keep it out of suggestions?",
                memoryId = memory.id,
                reconfirms = false
            )
            MemoryType.RELAXATION_ACTIVITY -> Callback(
                textAr = "${memory.label} من الحاجات اللي بتحبيها. تحبي نعملها النهاردة؟",
                textEn = "${memory.label} is one of the things you like. Shall we do it today?",
                memoryId = memory.id,
                reconfirms = stale
            )
            // She is the one who said it helped. Lumi only remembers that she said so, and the
            // sentence says only that, because "this helped you" is a health claim it cannot make.
            MemoryType.HELPFUL_SUGGESTION -> Callback(
                textAr = "قلتيلي قبل كده إن ${memory.label} ساعدك. تحبي نجربها تاني؟",
                textEn = "You told me ${memory.label} helped before. Want to try it again?",
                memoryId = memory.id,
                reconfirms = false
            )
            MemoryType.NOT_HELPFUL_SUGGESTION -> Callback(
                textAr = "آخر مرة ${memory.label} مكانش مناسب ليكي. تحبي نجرب حاجة تانية؟",
                textEn = "Last time ${memory.label} wasn't right for you. Want to try something else?",
                memoryId = memory.id,
                reconfirms = false
            )
            MemoryType.TOPIC_BOOKMARK -> Callback(
                textAr = "آخر مرة كنا بنتكلم عن ${memory.label}. حابة نكمّل من هناك ولا نسيبها دلوقتي؟",
                textEn = "Last time we were talking about ${memory.label}. Want to pick it up, or leave it?",
                memoryId = memory.id,
                reconfirms = false
            )
            MemoryType.PINNED_FACT -> Callback(
                textAr = "حفظت إن ${memory.label}. تحبي أسيبها كده؟",
                textEn = "I saved that ${memory.label}. Want to leave it like that?",
                memoryId = memory.id,
                reconfirms = true
            )
            // Safety data never speaks in conversation.
            MemoryType.ALLERGY -> null
        }
    }
}
