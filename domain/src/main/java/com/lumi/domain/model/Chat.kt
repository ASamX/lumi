package com.lumi.domain.model

/** One turn in the conversation between her and Lumi. */
data class ChatMessage(
    val id: Long = 0,
    val fromLumi: Boolean,
    val text: String,
    val atMillis: Long,
    val state: LumiState = LumiState.IDLE
)

/** What Lumi offers under her reply: things she can tap instead of typing. */
data class ChatReply(
    val textEn: String,
    val textAr: String,
    val state: LumiState = LumiState.COMFORTING,
    val quickRepliesEn: List<String> = emptyList(),
    val quickRepliesAr: List<String> = emptyList()
) {
    fun text(language: Language): String = if (language == Language.ARABIC) textAr else textEn
    fun quickReplies(language: Language): List<String> =
        if (language == Language.ARABIC) quickRepliesAr else quickRepliesEn
}

/** When Lumi is allowed to start a conversation herself. */
enum class CheckInTime(val hour: Int) {
    MORNING(9),
    AFTERNOON(14),
    EVENING(20);

    companion object {
        fun forHour(hour: Int): CheckInTime = when {
            hour < 12 -> MORNING
            hour < 18 -> AFTERNOON
            else -> EVENING
        }
    }
}
