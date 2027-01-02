package com.lumi.app.care

import com.lumi.domain.care.CareNeed
import com.lumi.domain.care.TakeCarePlans
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every plan explains itself, and nothing in it makes a medical claim. */
class TakeCarePlanTest {

    @Test
    fun everyNeedGetsTwoOrThreeActions() {
        CareNeed.entries.forEach { need ->
            val plan = TakeCarePlans.plan(need)
            assertTrue("$need has no plan", plan.isNotEmpty())
            assertTrue("$need has too many steps", plan.size <= 3)
            assertTrue("$need has one step, which is not a plan", plan.size >= 2)
        }
    }

    @Test
    fun everyActionSaysWhyHowLongAndWhatInstead() {
        CareNeed.entries.forEach { need ->
            TakeCarePlans.plan(need).forEach { action ->
                assertTrue("${action.id} has no reason", action.whyAr.isNotBlank() && action.whyEn.isNotBlank())
                assertTrue("${action.id} has no how", action.howAr.isNotBlank() && action.howEn.isNotBlank())
                assertTrue("${action.id} has no alternative", action.alternativeAr.isNotBlank() && action.alternativeEn.isNotBlank())
                assertTrue("${action.id} has no time", action.minutes in 1..30)
            }
        }
    }

    @Test
    fun askingForDifferentSuggestionsActuallyChangesThem() {
        val first = TakeCarePlans.plan(CareNeed.STRESSED, variant = 0)
        val second = TakeCarePlans.plan(CareNeed.STRESSED, variant = 1)
        assertNotEquals(first.map { it.id }, second.map { it.id })
    }

    @Test
    fun noActionClaimsToTreatAnything() {
        // «مش علاج» is allowed and honest; claiming something is a treatment is not.
        val forbidden = listOf("بيعالج", "cure", "treats", "heals")
        CareNeed.entries.forEach { need ->
            TakeCarePlans.plan(need).forEach { action ->
                val text = action.whyAr + action.howAr + action.titleAr + action.whyEn + action.howEn + action.titleEn
                forbidden.forEach { word ->
                    assertTrue("${action.id} claims too much: $word", !text.contains(word, ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun theSameNeedAlwaysReturnsTheSameFirstPlan() {
        assertEquals(
            TakeCarePlans.plan(CareNeed.PAIN, variant = 0).map { it.id },
            TakeCarePlans.plan(CareNeed.PAIN, variant = 0).map { it.id }
        )
    }
}
