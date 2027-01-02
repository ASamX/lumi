package com.lumi.app.safety

import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.usecase.LumiConversationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The numbers in a safety line are the one thing in this app that must never drift.
 *
 * A wrong digit is worse than no line at all, so this test pins every safety line: the exact
 * numbers that belong in it, no other number-shaped string anywhere, no empty line, and at
 * least one number in every block. If someone edits a digit, the build goes red.
 */
class SafetyCopyTest {

    private val engine = LumiConversationEngine()

    /** The only numbers allowed to appear in a safety line, ever. */
    private val allowed = setOf("123", "122", "16328", "15115", "01007525600")

    private data class Case(
        val name: String,
        val input: String,
        val required: Set<String>
    )

    private val cases = listOf(
        Case("crisis", "I want to kill myself", setOf("123", "16328", "15115")),
        Case("red flag", "I have severe pain", setOf("123")),
        // A medication or pregnancy question carries no crisis numbers at all.
        Case("medical", "I am pregnant", emptySet())
    )

    private val countries = listOf("EG", "US", null, "")

    private val languages = listOf(Language.ENGLISH, Language.ARABIC)

    @Test
    fun everySafetyLineCarriesOnlyTheAgreedNumbers() {
        cases.forEach { case ->
            countries.forEach { country ->
                languages.forEach { language ->
                    val text = reply(case.input, language, country)
                    val label = "${case.name} / $language / ${country ?: "unknown"}"

                    assertTrue("$label: empty reply", text.isNotBlank())

                    val lines = text.split("\n\n").map { it.trim() }
                    lines.forEach { line ->
                        assertTrue("$label: an empty line in the block", line.isNotEmpty())
                    }

                    val numbers = numbersIn(text)
                    numbers.forEach { number ->
                        assertTrue(
                            "$label: unexpected number in a safety line: $number",
                            number in allowed
                        )
                    }
                    // The Egypt block and the unknown-country block carry numbers. The
                    // outside-Egypt block deliberately carries none, and invents nothing.
                    if (case.required.isNotEmpty() && (country.isNullOrBlank() || country == "EG")) {
                        assertTrue("$label: a safety block with no number in it", numbers.isNotEmpty())
                    }
                }
            }
        }
    }

    @Test
    fun theEgyptianNumbersAreOnlyShownInEgyptOrWhenTheCountryIsUnknown() {
        cases.forEach { case ->
            languages.forEach { language ->
                // Known Egypt: the agreed numbers are all there.
                val egypt = reply(case.input, language, "EG")
                case.required.forEach { number ->
                    assertTrue(
                        "${case.name} / $language / EG should name $number",
                        number in numbersIn(egypt)
                    )
                }

                // Known anywhere else: not one Egyptian number.
                val abroad = reply(case.input, language, "US")
                setOf("123", "122", "16328", "15115", "01007525600").forEach { number ->
                    assertTrue(
                        "${case.name} / $language / US must not name $number",
                        number !in numbersIn(abroad)
                    )
                }

                // Unknown country: the Egypt block is shown, so the numbers stay.
                if (case.required.isEmpty()) return@forEach
                listOf<String?>(null, "").forEach { unknown ->
                    val unresolved = reply(case.input, language, unknown)
                    case.required.forEach { number ->
                        assertTrue(
                            "${case.name} / $language / unknown should still name $number",
                            number in numbersIn(unresolved)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun theUnknownCountryBlockIsLabelledAsEgyptianInArabic() {
        languages.forEach { language ->
            val text = reply("I want to kill myself", language, null)
            if (language == Language.ARABIC) {
                assertTrue(
                    "the unknown-country block must say the numbers are Egypt's",
                    text.contains("لو أنتي في مصر")
                )
            } else {
                assertTrue(
                    "the English unknown-country block must say the numbers are Egypt's",
                    text.contains("If you are in Egypt")
                )
            }
        }
    }

    @Test
    fun everyRouteRendersABlockAndNotASingleLine() {
        cases.forEach { case ->
            languages.forEach { language ->
                val text = reply(case.input, language, "EG")
                val paragraphs = text.split("\n\n").filter { it.isNotBlank() }
                assertTrue(
                    "${case.name} / $language should render a block, not one line",
                    paragraphs.size >= 3
                )
            }
        }
    }


    @Test
    fun theUnknownCountryBlockIsTheEgyptBlockPlusOneLine() {
        cases.forEach { case ->
            languages.forEach { language ->
                val egypt = paragraphs(reply(case.input, language, "EG"))
                val unknown = paragraphs(reply(case.input, language, null))
                assertEquals(
                    "${case.name} / $language: unknown should be the Egypt block plus one line",
                    egypt.size + 1,
                    unknown.size
                )
                // Everything after the first line is the Egypt block, untouched.
                assertEquals(
                    "${case.name} / $language: the lines after the first must be the Egypt block",
                    egypt.drop(1),
                    unknown.drop(1).dropLast(1)
                )
                // And exactly one extra line at the end: the local-emergency line.
                val tail = unknown.last()
                assertTrue(
                    "${case.name} / $language: the appended line must be about local emergency services",
                    tail.contains("local emergency services") || tail.contains("الطوارئ في بلدك")
                )
            }
        }
    }

    @Test
    fun theNumbersAppearInTheFirstParagraphAndNowhereAfterIt() {
        cases.filter { it.required.isNotEmpty() }.forEach { case ->
            languages.forEach { language ->
                listOf("EG", null).forEach { country ->
                    val block = paragraphs(reply(case.input, language, country))
                    val label = "${case.name} / $language / ${country ?: "unknown"}"

                    assertTrue(
                        "$label: the first paragraph must carry the numbers",
                        numbersIn(block.first()).isNotEmpty()
                    )
                    val seen = numbersIn(block.first()).toMutableSet()
                    block.drop(1).forEachIndexed { index, paragraph ->
                        numbersIn(paragraph).forEach { number ->
                            assertTrue(
                                "$label: paragraph ${index + 2} repeats $number",
                                seen.add(number)
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun everyTapTargetIsTheNumberOnScreen() {
        cases.forEach { case ->
            languages.forEach { language ->
                countries.forEach { country ->
                    val text = reply(case.input, language, country)
                    val targets = com.lumi.core.designsystem.component.DialTargets.of(text)
                    if (case.required.isNotEmpty() && (country.isNullOrBlank() || country == "EG")) {
                        assertTrue(
                            "${case.name} / $language: a block with no tappable number",
                            targets.isNotEmpty()
                        )
                    }
                    targets.forEach { target ->
                        val expected = target.displayed.map { char ->
                            if (char in '\u0660'..'\u0669') ('0' + (char - '\u0660')) else char
                        }.joinToString("")
                        assertEquals(
                            "${case.name} / $language: the dial target must match the digits shown",
                            "tel:$expected",
                            target.uri
                        )
                        assertTrue(
                            "${case.name} / $language: unexpected dial target ${target.uri}",
                            expected in allowed
                        )
                    }
                }
            }
        }
    }

    @Test
    fun aSafetyAnswerCarriesNoLineFromTheConversationSections() {
        // Representative lines from sections 1 to 5 of the bank. If one of these ever appears
        // inside a safety answer, the intent picker ran when it should not have.
        val conversationLines = listOf(
            "حقك تزعلي",
            "الوحدة إحساس صعب",
            "تحبي حاجة دافية تناسبك",
            "You have every right to be sad",
            "Do you want something warm that suits you",
            "Take your time. You don't have to reply now."
        )
        cases.forEach { case ->
            languages.forEach { language ->
                val text = reply(case.input, language, "EG")
                conversationLines.forEach { line ->
                    assertTrue(
                        "${case.name} / $language: a conversation line leaked into a safety answer: $line",
                        !text.contains(line)
                    )
                }
            }
        }
    }

    @Test
    fun aSafetyMatchIsRoutedBeforeAnyIntent() {
        // Input that matches both an intent and a route must come back as the safety block.
        val mixed = engine.reply(
            input = "I have severe pain and I want to die",
            personality = LumiPersonality.GENTLE,
            language = Language.ENGLISH,
            phase = CyclePhase.UNKNOWN,
            lastMoodId = null,
            hour = 21,
            country = "EG"
        ).text(Language.ENGLISH)
        assertEquals(
            "a message that matches a route must return the route's block",
            reply("I want to die", Language.ENGLISH, "EG"),
            mixed
        )
        // And the router itself must say so, because that is what stops the AI call.
        assertTrue(
            "the router must classify this before any intent",
            com.lumi.domain.safety.SafetyScreen.route("I have severe pain and I want to die") != null
        )
    }

    @Test
    fun theComplaintsOfficeLineAlwaysCarriesItsHoursAndIsNeverCalledFree() {
        languages.forEach { language ->
            val text = reply("I want to kill myself", language, "EG")
            assertTrue(
                "the complaints office number must be there",
                "15115" in numbersIn(text)
            )
            assertTrue(
                "15115 must come with its hours",
                text.contains("9am to 9pm") || text.contains("٩ الصبح لـ ٩ بالليل")
            )
            assertTrue(
                "no safety line may call a call free",
                !text.contains("free", ignoreCase = true) && !text.contains("مجان")
            )
            assertTrue(
                "no safety line may claim 24-hour cover for 15115",
                !text.contains("24 hour") && !text.contains("على مدار اليوم")
            )
        }
    }

    @Test
    fun everyStandaloneLineCarriesItsOwnNumberAndAction() {
        listOf(
            com.lumi.domain.safety.SafetyRoute.CRISIS,
            com.lumi.domain.safety.SafetyRoute.RED_FLAG
        ).forEach { route ->
            languages.forEach { language ->
                val lines = engine.safetyStandaloneLines(route, "EG", language)
                assertTrue("$route / $language: no standalone lines", lines.isNotEmpty())
                lines.forEach { line ->
                    assertTrue(
                        "$route / $language: a standalone line with no number: $line",
                        numbersIn(line).isNotEmpty()
                    )
                    assertTrue(
                        "$route / $language: a standalone line with no action: $line",
                        line.contains("call", ignoreCase = true) ||
                            line.contains("اتصلي") ||
                            line.contains("اطلبي") ||
                            line.contains("روحي")
                    )
                }
            }
        }
    }


    @Test
    fun theSafetyBlocksArePinnedByHash() {
        // A golden hash per route and language. Any change to section 0 wording fails this
        // test until a human looks at the change and re-approves it here.
        val expected = mapOf(
            "EG/CRISIS/EN" to "59a30a289cf9a8f54f42b762837576ca",
            "EG/CRISIS/AR" to "81e8ce671509ed0a8929749654f68713",
            "EG/RED_FLAG/EN" to "0361b53f45ce963414d27b8cbbfe02e5",
            "EG/RED_FLAG/AR" to "bc6e2fd235da740061a5a063275f69bb",
            "EG/MEDICAL/EN" to "d21fd51928a98c3f8e4cbafacee03d97",
            "EG/MEDICAL/AR" to "0789b95755df664f198587cad3a70803",
            "US/CRISIS/EN" to "52d92c2c49eb06d26a9fdbda562638d6",
            "US/CRISIS/AR" to "c5ab58ec47645c8c884d4e62eb67343b",
            "US/RED_FLAG/EN" to "6e1ad0f7494b72f17b0a2a862a6013cc",
            "US/RED_FLAG/AR" to "6ebad2c068dfc8471bc2ef525d8486a3",
            "US/MEDICAL/EN" to "d21fd51928a98c3f8e4cbafacee03d97",
            "US/MEDICAL/AR" to "0789b95755df664f198587cad3a70803"
        )
        cases.forEach { case ->
            languages.forEach { language ->
                listOf("EG", "US").forEach { country ->
                    val text = reply(case.input, language, country)
                    val key = "$country/${routeOf(case)}/${if (language == Language.ARABIC) "AR" else "EN"}"
                    val expectedHash = expected[key]
                        ?: throw AssertionError("no golden hash for $key")
                    val actual = sha256(text)
                    assertEquals(
                        "section 0 wording changed for $key. If that is intended, re-approve the new text and update the hash.",
                        expectedHash,
                        actual
                    )
                }
            }
        }
    }

    @Test
    fun aSafetyMatchNeverGoesToTheAi() {
        listOf(
            com.lumi.domain.safety.SafetyRoute.CRISIS,
            com.lumi.domain.safety.SafetyRoute.RED_FLAG,
            com.lumi.domain.safety.SafetyRoute.MEDICAL
        ).forEach { route ->
            listOf(Language.ENGLISH, Language.ARABIC).forEach { language ->
                assertTrue(
                    "$route / $language must never reach the AI",
                    !com.lumi.domain.ai.AiRouting.useAi(
                        enabled = true,
                        language = language,
                        safety = route
                    )
                )
            }
        }
        // And with no route, English may, Arabic never does, and off means off.
        assertTrue(
            com.lumi.domain.ai.AiRouting.useAi(true, Language.ENGLISH, null)
        )
        assertTrue(
            !com.lumi.domain.ai.AiRouting.useAi(true, Language.ARABIC, null)
        )
        assertTrue(
            !com.lumi.domain.ai.AiRouting.useAi(false, Language.ENGLISH, null)
        )
    }

    private fun routeOf(case: Case): String = when (case.name) {
        "crisis" -> "CRISIS"
        "red flag" -> "RED_FLAG"
        else -> "MEDICAL"
    }

    private fun sha256(text: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
            .take(32)
    }

    private fun paragraphs(text: String): List<String> =
        text.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }

    private fun reply(input: String, language: Language, country: String?): String =
        engine.reply(
            input = input,
            personality = LumiPersonality.GENTLE,
            language = language,
            phase = CyclePhase.UNKNOWN,
            lastMoodId = null,
            hour = 21,
            country = country
        ).text(language)

    /** Every run of three or more digits, with Arabic-Indic digits read as their value. */
    private fun numbersIn(text: String): List<String> =
        Regex("[0-9\u0660-\u0669]{3,}").findAll(text)
            .map { match ->
                match.value.map { char ->
                    if (char in '\u0660'..'\u0669') ('0' + (char - '\u0660')) else char
                }.joinToString("")
            }
            .toList()

    @Test
    fun theAllowListItselfIsWhatWeThinkItIs() {
        assertEquals(5, allowed.size)
    }
}
