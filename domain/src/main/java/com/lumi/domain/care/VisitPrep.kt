package com.lumi.domain.care

/**
 * The questions she wants to ask, and the notes she writes down afterwards.
 *
 * A visit to a doctor is over in minutes and the things she meant to ask are the first thing to
 * go. This is a list she builds in the waiting room, not a form and not a record: nothing here is
 * scored, nothing is interpreted, and it never leaves the phone. It is stored with the same care
 * as the journal, and it is not part of the doctor summary unless she writes it there herself.
 */
data class VisitQuestion(
    val id: Long,
    val text: String,
    /** Ticked once she has asked it, so the list can be read at a glance. */
    val asked: Boolean = false
)

object VisitPrepRules {

    /** More than this is not a list she can read in a waiting room. */
    const val MAX_QUESTIONS = 20

    /** Long enough for a real question, short enough to stay a note. */
    const val MAX_LENGTH = 200

    private const val MIN_LENGTH = 3

    fun clean(text: String): String =
        text.replace("\n", " ").replace("\r", " ").trim().take(MAX_LENGTH)

    fun canAdd(text: String, currentCount: Int): Boolean =
        clean(text).length >= MIN_LENGTH && currentCount < MAX_QUESTIONS

    fun add(questions: List<VisitQuestion>, text: String, id: Long): List<VisitQuestion> {
        if (!canAdd(text, questions.size)) return questions
        return questions + VisitQuestion(id = id, text = clean(text))
    }

    fun toggleAsked(questions: List<VisitQuestion>, id: Long): List<VisitQuestion> =
        questions.map { if (it.id == id) it.copy(asked = !it.asked) else it }

    fun remove(questions: List<VisitQuestion>, id: Long): List<VisitQuestion> =
        questions.filterNot { it.id == id }

    /** How many are still to ask, for the line on the card. */
    fun stillToAsk(questions: List<VisitQuestion>): Int = questions.count { !it.asked }
}

/**
 * How the list is kept on the phone.
 *
 * One question per line, three fields, and the text cannot contain a line break, so the format
 * cannot be broken by anything she types. The whole string is encrypted before it is stored.
 */
object VisitPrepCodec {

    private const val FIELD = "\u001F"

    fun encode(questions: List<VisitQuestion>): String = questions.joinToString("\n") { question ->
        listOf(question.id.toString(), if (question.asked) "1" else "0", question.text)
            .joinToString(FIELD)
    }

    fun decode(stored: String): List<VisitQuestion> {
        if (stored.isBlank()) return emptyList()
        return stored.split("\n").mapNotNull { line ->
            val parts = line.split(FIELD)
            if (parts.size != 3) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val text = parts[2]
            if (text.isBlank()) return@mapNotNull null
            VisitQuestion(id = id, text = text, asked = parts[1] == "1")
        }
    }
}
