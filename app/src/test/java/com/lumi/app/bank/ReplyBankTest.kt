package com.lumi.app.bank

import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.usecase.LumiConversationEngine
import com.lumi.domain.usecase.LineShape
import com.lumi.domain.usecase.ReplyBank
import com.lumi.domain.usecase.ReplyMoment
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bank in the app is the bank that was reviewed, and Lumi does not repeat herself. */
class ReplyBankTest {

    private val engine = LumiConversationEngine()

    @Test
    fun everyMomentHasLinesInBothLanguages() {
        ReplyBank.moments().forEach { moment ->
            val lines = ReplyBank.lines(moment)
            assertTrue("$moment has no lines", lines.isNotEmpty())
            lines.forEach { line ->
                assertTrue("$moment: empty English line", line.en.isNotBlank())
                assertTrue("$moment: empty Arabic line", line.ar.isNotBlank())
            }
        }
    }

    @Test
    fun theSameLineNeverComesTwiceInARow() {
        ReplyBank.moments().filter { ReplyBank.lines(it).size > 1 }.forEach { moment ->
            val lines = ReplyBank.lines(moment)
            lines.forEach { previous ->
                repeat(40) { seed ->
                    val next = ReplyBank.pick(moment, previous.ar, Random(seed))
                    assertNotEquals(
                        "$moment repeated its last line",
                        previous.ar,
                        next?.ar
                    )
                    assertNotEquals("$moment repeated its last line", previous.en, next?.en)
                }
            }
        }
    }

    @Test
    fun theVariationRuleHoldsAcrossLanguages() {
        val moment = ReplyMoment.SAD
        val last = ReplyBank.lines(moment).first()
        repeat(20) { seed ->
            val next = ReplyBank.pick(moment, last.en, Random(seed))
            assertNotEquals("an English last line must still block the Arabic twin", last.ar, next?.ar)
        }
    }

    @Test
    fun everyMomentCanBeReachedAndAnsweredFromTheEngine() {
        val inputs = mapOf(
            "I'm so sad today" to ReplyMoment.SAD,
            "I'm anxious" to ReplyMoment.ANXIETY,
            "I'm angry" to ReplyMoment.ANGER,
            "I feel lonely" to ReplyMoment.LONELINESS,
            "I have pain" to ReplyMoment.PAIN_WORRY,
            "my period is late" to ReplyMoment.CYCLE_QUESTION,
            "I have a headache" to ReplyMoment.SYMPTOMS,
            "I can't sleep" to ReplyMoment.SLEEP,
            "I want tea" to ReplyMoment.DRINK,
            "I want to eat" to ReplyMoment.EAT,
            "I'm overwhelmed" to ReplyMoment.OVERWHELMED,
            "distract me" to ReplyMoment.DISTRACTION,
            "I'm fine" to ReplyMoment.FINE,
            "stop it" to ReplyMoment.REJECTED,
            "bye" to ReplyMoment.GOODBYE_DAY,
            "good night" to ReplyMoment.GOODNIGHT,
            "زعلانة" to ReplyMoment.SAD,
            "عندي قلق" to ReplyMoment.ANXIETY,
            "مش عايزة" to ReplyMoment.REJECTED
        )
        inputs.forEach { (input, moment) ->
            val reply = engine.reply(
                input = input,
                personality = LumiPersonality.GENTLE,
                language = Language.ARABIC,
                phase = CyclePhase.UNKNOWN,
                lastMoodId = null,
                hour = 21,
                country = "EG"
            )
            val allowed = ReplyBank.lines(moment).map { it.ar }
            assertTrue(
                "'$input' should be answered from $moment, got: ${reply.textAr}",
                reply.textAr in allowed
            )
        }
    }

    @Test
    fun anOrdinarySentenceIsNotReadAsARefusal() {
        // "I don't know what to do" is not her saying no. The render caught this as a wrong
        // answer, so it is pinned here.
        listOf("I don't know what to do", "I dont know", "مش عارفة أعمل إيه").forEach { input ->
            val moment = engine.momentOf(input)
            assertTrue("'$input' was read as a refusal", moment != ReplyMoment.REJECTED)
        }
    }

    @Test
    fun aGreetingIsAnsweredAsAGreeting() {
        // He said hello and got "No topic needed. We're just chatting", which is the app
        // explaining itself rather than a person answering. A greeting is recognised now.
        listOf("Hello", "Hi", "hey", "أهلاً", "السلام عليكم").forEach { input ->
            assertEquals("'$input' was not read as a greeting", ReplyMoment.GREETING, engine.momentOf(input))
        }
        // A greeting carrying a feeling is still answered as the feeling.
        assertEquals(ReplyMoment.SAD, engine.momentOf("hi, I'm sad"))
        assertEquals(ReplyMoment.SAD, engine.momentOf("hello, I feel low today"))
    }

    @Test
    fun aSurpriseIsGivenRatherThanHandedBack() {
        listOf("Give me a little surprise", "surprise me", "مفاجأة").forEach { input ->
            assertEquals("'$input' was not read as a request for a surprise", ReplyMoment.SURPRISE, engine.momentOf(input))
        }
        val surprise = ReplyBank.lines(ReplyMoment.SURPRISE).map { it.en }.toSet()
        // Nothing in the surprise pool tells her to go and do something; Lumi gives her something.
        surprise.forEach { line ->
            assertTrue("'$line' hands the job back to her", !line.lowercase().startsWith("put on"))
        }
    }

    @Test
    fun aRequestSheCannotDoIsSaidPlainly() {
        listOf("play me a song", "send a message to my sister", "book me a taxi").forEach { input ->
            assertEquals("'$input' was not recognised as a request to act", ReplyMoment.CANNOT, engine.momentOf(input))
        }
        assertTrue(ReplyBank.lines(ReplyMoment.CANNOT).size >= 6)
    }

    @Test
    fun noLineExplainsTheApp() {
        // The bank is Lumi talking, not the app describing itself.
        val forbidden = listOf(
            "no topic", "just chatting", "this app", "the app ", "as an ai", "i am designed",
            "i'm designed", "i can help you with", "in the settings", "this feature", "the feature",
            "i am a language model", "i'm a language model"
        )
        ReplyBank.moments().forEach { moment ->
            ReplyBank.lines(moment).forEach { line ->
                forbidden.forEach { phrase ->
                    assertTrue(
                        "$moment says '$phrase': ${line.en}",
                        !line.en.lowercase().contains(phrase)
                    )
                    assertTrue(
                        "$moment says '$phrase' in Arabic: ${line.ar}",
                        !line.ar.contains(phrase)
                    )
                }
            }
        }
    }

    @Test
    fun anAnswerIsAlwaysALineFromTheBank() {
        val everything = ReplyBank.moments().flatMap { ReplyBank.lines(it) }.map { it.ar }.toSet()
        listOf("hello", "?", "مش عارفة", "asdkjhasd").forEach { input ->
            val reply = engine.reply(
                input = input,
                personality = LumiPersonality.PLAYFUL,
                language = Language.ARABIC,
                phase = CyclePhase.MENSTRUAL,
                lastMoodId = "low",
                hour = 9,
                country = "EG"
            )
            assertTrue("'$input' answered with something outside the bank", reply.textAr in everything)
        }
    }

    @Test
    fun theDailyIntentsAreDeepEnoughToStopLooping() {
        val daily = listOf(
            ReplyMoment.SAD, ReplyMoment.SLEEP, ReplyMoment.TALK,
            ReplyMoment.CHECKIN_LOW, ReplyMoment.CHECKIN_TIRED,
            ReplyMoment.CHECKIN_IRRITABLE, ReplyMoment.CHECKIN_CALM,
            ReplyMoment.CHECKIN_BRIGHT, ReplyMoment.CHECKIN_SYMPTOMS
        )
        daily.forEach { moment ->
            assertTrue(
                "$moment has only ${ReplyBank.lines(moment).size} lines, and she meets it daily",
                ReplyBank.lines(moment).size >= 10
            )
        }
    }

    @Test
    fun noDailyIntentIsBuiltOnOneShape() {
        val daily = listOf(
            ReplyMoment.SAD, ReplyMoment.SLEEP, ReplyMoment.TALK,
            ReplyMoment.CHECKIN_LOW, ReplyMoment.CHECKIN_TIRED,
            ReplyMoment.CHECKIN_IRRITABLE, ReplyMoment.CHECKIN_CALM,
            ReplyMoment.CHECKIN_BRIGHT, ReplyMoment.CHECKIN_SYMPTOMS
        )
        daily.forEach { moment ->
            val shapes = ReplyBank.lines(moment).map { it.shape }.toSet()
            assertTrue("$moment leans on ${shapes.size} shape(s)", shapes.size >= 4)
        }
    }

    @Test
    fun noSetIsSmallEnoughToLoop() {
        ReplyBank.moments().forEach { moment ->
            assertTrue(
                "$moment has only ${ReplyBank.lines(moment).size} lines",
                ReplyBank.lines(moment).size >= 6
            )
        }
    }

    @Test
    fun noLineIsSharedBetweenTwoIntents() {
        val seen = mutableMapOf<String, ReplyMoment>()
        ReplyBank.moments().forEach { moment ->
            // The signature line («أنا معاكي») is deliberately the same in several sets:
            // it is the voice, not a feeling, so it is exempt from this check.
            ReplyBank.lines(moment).filter { it.shape != LineShape.SIGNATURE }.forEach { line ->
                val previous = seen.put(line.ar, moment)
                assertTrue(
                    "the same line answers both $previous and $moment: ${line.ar}",
                    previous == null
                )
            }
        }
    }

    @Test
    fun tenAnswersToOneQuestionAreTenDifferentLines() {
        val question = "I'm so sad today"
        val said = mutableListOf<String>()
        val printed = StringBuilder()
        repeat(10) { index ->
            val reply = engine.reply(
                input = question,
                personality = LumiPersonality.GENTLE,
                language = Language.ARABIC,
                phase = CyclePhase.UNKNOWN,
                lastMoodId = null,
                hour = 21,
                // Every line she has said so far, so the ten draws prove the bank is deep
                // enough. In the app the window is the last six, which allows a line to
                // return after seven turns rather than ten.
                recentReplies = said,
                random = Random(index)
            )
            said += reply.textAr
            printed.append(index + 1).append(". ").append(reply.textAr).append("\n")
        }
        println("TEN REPLIES TO THE SAME QUESTION:\n$printed")
        assertEquals("ten answers repeated themselves", 10, said.toSet().size)
    }

    @Test
    fun twoOfTheSameShapeNeverComeInARow() {
        ReplyBank.moments().filter { ReplyBank.lines(it).size > 2 }.forEach { moment ->
            val shapes = ReplyBank.lines(moment).map { it.shape }.toSet()
            shapes.forEach { shape ->
                if (shapes.size == 1) return@forEach
                val next = ReplyBank.pick(
                    moment = moment,
                    recentShapes = listOf(shape),
                    random = Random(3)
                )
                assertTrue(
                    "$moment answered a $shape with another $shape while other shapes were available",
                    next != null && next.shape != shape
                )
            }
        }
    }

    @Test
    fun theSignatureLineCoolsDown() {
        ReplyBank.moments().forEach { moment ->
            val hasSignature = ReplyBank.lines(moment).any { it.shape == LineShape.SIGNATURE }
            if (!hasSignature) return@forEach
            val next = ReplyBank.pick(
                moment = moment,
                signatureCoolingDown = true,
                random = Random(5)
            )
            assertTrue("$moment used the signature line while it was cooling down", next?.shape != LineShape.SIGNATURE)
        }
    }

    @Test
    fun aRunOfTwelveRepliesKeepsMoving() {
        val moment = ReplyMoment.SAD
        var recentTexts = emptyList<String>()
        var recentShapes = emptyList<LineShape>()
        val used = mutableListOf<String>()
        repeat(12) { index ->
            val line = ReplyBank.pick(
                moment = moment,
                recentTexts = recentTexts,
                recentShapes = recentShapes,
                signatureCoolingDown = true,
                random = Random(index)
            )!!
            used += line.ar
            recentTexts = (recentTexts + line.ar).takeLast(6)
            recentShapes = (recentShapes + line.shape).takeLast(1)
        }
        assertTrue("twelve replies used only ${used.toSet().size} different lines", used.toSet().size >= 3)
        used.zipWithNext().forEach { (first, second) ->
            assertNotEquals("the same line came twice in a row", first, second)
        }
    }

    @Test
    fun aCheckInAnswerComesFromItsOwnSection() {
        val low = engine.replyAfterCheckIn("low").textAr
        assertTrue(low in ReplyBank.lines(ReplyMoment.CHECKIN_LOW).map { it.ar })
        val symptoms = engine.replyAfterCheckIn("calm", addedSymptoms = true).textAr
        assertTrue(symptoms in ReplyBank.lines(ReplyMoment.CHECKIN_SYMPTOMS).map { it.ar })
        val quiet = engine.speaksFirstAfterQuiet(previousAnswerWasSad = true).textAr
        assertTrue(quiet in ReplyBank.lines(ReplyMoment.QUIET_AFTER_SAD).map { it.ar })
        val back = engine.welcomeBack().textAr
        assertTrue(back in ReplyBank.lines(ReplyMoment.BACK_AFTER_DAYS).map { it.ar })
    }

    @Test
    fun noBankLineTalksAboutPhasesOrHormonesAsFact() {
        val banned = listOf("hormone", "هرمون", "progesterone", "estrogen", "phase", "مرحلة", "estrogen")
        ReplyBank.moments().forEach { moment ->
            ReplyBank.lines(moment).forEach { line ->
                banned.forEach { word ->
                    assertTrue(
                        "$moment mentions '$word': ${line.en}",
                        !line.en.lowercase().contains(word) && !line.ar.contains(word)
                    )
                }
            }
        }
    }
}
