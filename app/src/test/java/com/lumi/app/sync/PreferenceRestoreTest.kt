package com.lumi.app.sync

import com.lumi.domain.sync.PreferenceRestore
import com.lumi.domain.sync.RestorableAnswers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Signing in must never ask her a question she has already answered, and must never overwrite an
 * answer she gave on this phone with one from the account.
 */
class PreferenceRestoreTest {

    private val accountAnswers = RestorableAnswers(
        onboardingComplete = true,
        language = "ar",
        favourites = setOf("tea", "soup"),
        dislikes = setOf("coffee"),
        dietary = setOf("vegan"),
        allergies = "peanuts",
        personality = "GENTLE",
        checkInSchedule = "EVENING",
        cycleLength = 30,
        periodLength = 5,
        regularity = "REGULAR",
        lastPeriodStart = "2027-01-01"
    )

    private val emptyPhone = RestorableAnswers()

    @Test
    fun aPhoneWithNoAnswersTakesThemFromTheAccount() {
        val writes = PreferenceRestore.plan(emptyPhone, accountAnswers)
        assertEquals(setOf("tea", "soup"), writes.favourites)
        assertEquals(setOf("coffee"), writes.dislikes)
        assertEquals(setOf("vegan"), writes.dietary)
        assertEquals("peanuts", writes.allergies)
        assertEquals("GENTLE", writes.personality)
        assertEquals("EVENING", writes.checkInSchedule)
        assertEquals(30, writes.cycleLength)
        assertEquals(5, writes.periodLength)
        assertEquals("REGULAR", writes.regularity)
        assertEquals("2027-01-01", writes.lastPeriodStart)
    }

    @Test
    fun theSamePhoneStopsAskingTheQuestions() {
        val writes = PreferenceRestore.plan(emptyPhone, accountAnswers)
        assertTrue("the onboarding questions must not be asked twice", writes.finishOnboarding)
    }

    @Test
    fun aPhoneThatAlreadyFinishedOnboardingIsLeftAlone() {
        val local = RestorableAnswers(onboardingComplete = true, favourites = setOf("water"))
        val writes = PreferenceRestore.plan(local, accountAnswers)
        assertTrue("nothing should be written on a phone she already answered on", writes.isEmpty)
    }

    @Test
    fun aLocalAnswerIsNeverReplacedByTheAccountOne() {
        val local = RestorableAnswers(favourites = setOf("water"), allergies = "none")
        val writes = PreferenceRestore.plan(local, accountAnswers)
        assertNull("her own favourites stay", writes.favourites)
        assertNull("her own allergy answer stays", writes.allergies)
        // The gaps it does not have are still filled.
        assertEquals(setOf("vegan"), writes.dietary)
    }

    @Test
    fun cycleAnswersAreNotMixedAcrossTwoPhones() {
        val local = RestorableAnswers(cycleLength = 26)
        val writes = PreferenceRestore.plan(local, accountAnswers)
        assertNull(writes.cycleLength)
        assertNull(writes.periodLength)
        assertNull(writes.lastPeriodStart)
        assertNull(writes.regularity)
    }

    @Test
    fun anAccountWithNoAnswersChangesNothing() {
        val writes = PreferenceRestore.plan(emptyPhone, RestorableAnswers(onboardingComplete = true))
        assertTrue(writes.isEmpty)
        assertFalse(
            "a phone with nothing to restore must still ask the questions",
            writes.finishOnboarding
        )
    }

    @Test
    fun anAccountThatNeverFinishedOnboardingDoesNotFinishThisOne() {
        val writes = PreferenceRestore.plan(
            emptyPhone,
            accountAnswers.copy(onboardingComplete = false)
        )
        assertFalse(writes.finishOnboarding)
        assertEquals(setOf("tea", "soup"), writes.favourites)
    }
}
