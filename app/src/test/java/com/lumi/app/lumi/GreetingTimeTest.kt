package com.lumi.app.lumi

import com.lumi.domain.model.Language
import com.lumi.domain.usecase.DayBand
import com.lumi.domain.usecase.ReplyBank
import com.lumi.domain.usecase.ReplyMoment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * The greeting has to know what time it is.
 *
 * At 9:47 at night Lumi said "صباح الخير" - good morning - because one greeting line names the
 * morning and nothing in the bank knew the hour. These checks hold that a line which names a part
 * of the day can only be chosen inside it, at every hour of the day, and that a line she already
 * said can be shown in the language she is in now.
 */
class GreetingTimeTest {

    @Test
    fun aMorningLineIsNeverSaidAtNight() {
        val random = Random(7)
        (0..23).forEach { hour ->
            repeat(200) {
                val line = ReplyBank.pick(ReplyMoment.GREETING, random = random, hour = hour)
                    ?: error("no greeting at all at $hour")
                val band = line.band
                if (band != null) {
                    assertEquals(
                        "at $hour:00 a line from $band was chosen: ${line.en}",
                        DayBand.of(hour),
                        band
                    )
                }
            }
        }
    }

    @Test
    fun everyPartOfTheDayHasAGreetingOfItsOwn() {
        val bands = DayBand.entries.toSet()
        val covered = ReplyBank.lines(ReplyMoment.GREETING).mapNotNull { it.band }.toSet()
        assertTrue("these parts of the day have no greeting: ${bands - covered}", covered.containsAll(bands))
    }

    @Test
    fun theNightGreetingIsNotAMorningOne() {
        val random = Random(11)
        val said = (1..60).mapNotNull {
            ReplyBank.pick(ReplyMoment.GREETING, random = random, hour = 22)
        }.map { it.ar }
        assertTrue("a morning line was said at ten at night: $said", said.none { it.startsWith("صباح") })
    }

    @Test
    fun aLineSheAlreadySaidIsShownInTheLanguageSheIsInNow() {
        val english = "You pick: your day, or something you love?"
        assertEquals(
            "إنتي تختاري: نحكي عن يومك، ولا حاجة بتحبيها؟",
            ReplyBank.localised(english, Language.ARABIC)
        )
        assertEquals(english, ReplyBank.localised(english, Language.ENGLISH))
        // Her own words are not in the bank, so they are left exactly as she wrote them.
        assertEquals("hello", ReplyBank.localised("hello", Language.ARABIC))
    }
}
