package com.lumi.app.nourish

import com.lumi.data.nourish.NourishLibrary
import com.lumi.features.nourish.minutesInStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The timer reads the step's own words, and stays quiet when the step names no time. */
class StepTimerTest {

    @Test
    fun arabicMinutesAreRead() {
        assertEquals(10, minutesInStep("اسيبيها 10 دقايق على النار الهادية."))
        assertEquals(5, minutesInStep("سيبيه 5 دقايق وبعدين صفّيه."))
        assertEquals(3, minutesInStep("سيبيه 3 دقيقة."))
    }

    @Test
    fun englishMinutesAreRead() {
        assertEquals(15, minutesInStep("Simmer for 15 minutes."))
        assertEquals(2, minutesInStep("2 min on each side."))
    }

    @Test
    fun aStepWithNoTimeGetsNoTimer() {
        assertNull(minutesInStep("قلّبي لحد ما يبقى لونه دهبي."))
        assertNull(minutesInStep("Mix everything together."))
        assertNull("a number with no unit is not a time", minutesInStep("Two handfuls of oats, 3 spoons of honey."))
    }

    @Test
    fun timesWrittenInWordsAreRead() {
        // The library writes its times in words, which is why digits alone found nothing.
        assertEquals(5, minutesInStep("Pour boiling water over it and cover the cup for five minutes."))
        // The number attached to the unit is the one that counts: "three or four minutes" is a
        // range, and the timer takes the upper end rather than guessing the lower one.
        assertEquals(4, minutesInStep("Leave it three or four minutes, then take the leaves out."))
        assertEquals(10, minutesInStep("Steep the hibiscus in hot water for ten minutes, then let it cool."))
        assertEquals(5, minutesInStep("صبّي عليها مية مغلية وغطّي الكوب خمس دقايق."))
        assertEquals(4, minutesInStep("سيبه تلات أو أربع دقايق، وبعدين شيلتي ورق الشاي."))
    }

    @Test
    fun theLibrarysOwnStepsAreReadTheSameWay() {
        // At least one real step names minutes, so the timer is not dead code in the shipped data.
        val anyTimed = NourishLibrary.recipes.any { recipe ->
            (recipe.stepsEn + recipe.stepsAr).any { minutesInStep(it) != null }
        }
        assertEquals(true, anyTimed)
    }
}
