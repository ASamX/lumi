package com.lumi.app.auth

import com.lumi.app.AppState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * An account whose email is not confirmed does not get into the app.
 *
 * He asked for email confirmation as part of accounts, and the build let him in without it.
 * This pins the gate so it cannot open again.
 */
class EmailConfirmationGateTest {

    @Test
    fun anUnconfirmedAccountIsStopped() {
        val state = AppState(
            loading = false,
            onboardingComplete = true,
            signedIn = true,
            email = "lumi@example.com",
            emailVerified = false
        )
        assertTrue(state.needsEmailConfirmation)
    }

    @Test
    fun aConfirmedAccountGoesThrough() {
        val state = AppState(
            loading = false,
            onboardingComplete = true,
            signedIn = true,
            email = "lumi@example.com",
            emailVerified = true
        )
        assertFalse(state.needsEmailConfirmation)
    }

    @Test
    fun signedOutIsNotTheConfirmationScreen() {
        val state = AppState(loading = false, signedIn = false, emailVerified = false)
        assertFalse("a signed-out app belongs on the account screen", state.needsEmailConfirmation)
    }

    @Test
    fun anAccountWithNoKnownVerificationStateIsNotLockedOut() {
        // The default is true, so a restore that cannot read the flag never locks a real user
        // out of her own data. The gate only closes when the server says unconfirmed.
        val state = AppState(loading = false, signedIn = true, onboardingComplete = true)
        assertFalse(state.needsEmailConfirmation)
    }
}
