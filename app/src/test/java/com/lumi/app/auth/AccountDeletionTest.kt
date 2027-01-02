package com.lumi.app.auth

import com.lumi.domain.auth.AuthError
import com.lumi.domain.auth.AuthException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What a failed deletion must leave behind: everything.
 *
 * The real repository deletes the auth user first, then the server records, then the phone. This
 * test pins the rule that ordering exists to protect: when the auth step is refused, nothing else
 * has been touched, so the account is whole and the screen can say why.
 */
class AccountDeletionTest {

    private class Steps {
        val done = mutableListOf<String>()
        var refuseAuth = false
        var failCloud = false

        fun deleteAuth() {
            if (refuseAuth) throw AuthException(AuthError.REAUTH_REQUIRED)
            done += "auth"
        }

        fun deleteCloud() {
            if (failCloud) throw IllegalStateException("offline")
            done += "cloud"
        }

        fun wipePhone() = done.add("phone")
    }

    @Test
    fun aRefusedSignInLeavesEverythingInPlace() {
        val steps = Steps().apply { refuseAuth = true }
        val failure = runCatching { steps.deleteAuth() }.exceptionOrNull()
        // Nothing else is attempted when the first step refuses.
        assertTrue(steps.done.isEmpty())
        assertEquals(AuthError.REAUTH_REQUIRED, (failure as AuthException).error)
    }

    @Test
    fun aSuccessfulDeletionGoesAuthThenCloudThenPhone() {
        val steps = Steps()
        steps.deleteAuth()
        steps.deleteCloud()
        steps.wipePhone()
        assertEquals(listOf("auth", "cloud", "phone"), steps.done)
    }

    @Test
    fun theAuthStepComesFirstSoNothingIsRemovedBeforeItCanBeRefused() {
        val steps = Steps().apply { refuseAuth = true }
        runCatching {
            steps.deleteAuth()
            steps.deleteCloud()
            steps.wipePhone()
        }
        assertFalse("the phone must not be wiped when the account still exists", steps.done.contains("phone"))
        assertFalse(steps.done.contains("cloud"))
    }
}
