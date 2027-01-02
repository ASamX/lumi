package com.lumi.app.care

import com.lumi.domain.care.VisitPrepCodec
import com.lumi.domain.care.VisitPrepRules
import com.lumi.domain.care.VisitQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The list she takes to a visit: what it accepts, what it refuses, and that what she wrote comes
 * back exactly as she wrote it.
 */
class VisitPrepTest {

    @Test
    fun whatSheWroteComesBackTheSame() {
        val questions = listOf(
            VisitQuestion(1L, "Ask about the pain on the first day", asked = true),
            VisitQuestion(2L, "Does the blood test need fasting?", asked = false)
        )
        assertEquals(questions, VisitPrepCodec.decode(VisitPrepCodec.encode(questions)))
    }

    @Test
    fun anEmptyStoreIsAnEmptyList() {
        assertEquals(emptyList<VisitQuestion>(), VisitPrepCodec.decode(""))
    }

    @Test
    fun aQuestionCannotBreakTheFormatWithALineBreak() {
        val saved = VisitPrepCodec.encode(
            listOf(VisitQuestion(1L, VisitPrepRules.clean("first line\nsecond line")))
        )
        val read = VisitPrepCodec.decode(saved)
        assertEquals(1, read.size)
        assertEquals("first line second line", read.first().text)
    }

    @Test
    fun aTapThatIsNotAQuestionIsNotKept() {
        assertFalse(VisitPrepRules.canAdd("ok", currentCount = 0))
        assertTrue(VisitPrepRules.canAdd("Ask about the iron tablets", currentCount = 0))
    }

    @Test
    fun theListStopsAtTwenty() {
        assertFalse(VisitPrepRules.canAdd("Ask about the iron tablets", currentCount = 20))
    }

    @Test
    fun aLongQuestionIsCutToTheLengthTheStoreKeeps() {
        val long = "a".repeat(500)
        assertEquals(VisitPrepRules.MAX_LENGTH, VisitPrepRules.clean(long).length)
    }

    @Test
    fun tickingOneLeavesTheOthersAlone() {
        val questions = listOf(
            VisitQuestion(1L, "one"),
            VisitQuestion(2L, "two")
        )
        val ticked = VisitPrepRules.toggleAsked(questions, 1L)
        assertTrue(ticked.first { it.id == 1L }.asked)
        assertFalse(ticked.first { it.id == 2L }.asked)
        assertEquals(1, VisitPrepRules.stillToAsk(ticked))
    }

    @Test
    fun deletingTakesOnlyThatQuestion() {
        val questions = listOf(VisitQuestion(1L, "one"), VisitQuestion(2L, "two"))
        assertEquals(listOf(2L), VisitPrepRules.remove(questions, 1L).map { it.id })
    }
}
