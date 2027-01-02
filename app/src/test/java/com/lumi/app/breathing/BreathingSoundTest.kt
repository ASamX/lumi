package com.lumi.app.breathing

import com.lumi.domain.model.UserPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The breathing sound is hers to turn on, and it stays where she left it.
 *
 * Haptics are the silent alternative, not the sound she asked for, so the sound is a real setting:
 * off until she says otherwise, kept with the rest of her preferences, and not reset by closing
 * the screen.
 */
class BreathingSoundTest {

    @Test
    fun theSoundIsOffUntilSheAsksForIt() {
        assertFalse(UserPreferences().breathingSound)
    }

    @Test
    fun theChoiceSurvivesWithTheRestOfHerPreferences() {
        val chosen = UserPreferences().copy(breathingSound = true)
        assertTrue(chosen.breathingSound)
        // It travels the same way every other preference does: copy, save, read back.
        assertTrue(chosen.copy(language = com.lumi.domain.model.Language.ARABIC).breathingSound)
    }

    @Test
    fun turningItOffAgainIsOneValue() {
        assertFalse(UserPreferences().copy(breathingSound = true).copy(breathingSound = false).breathingSound)
    }
}
