package com.lumi.app.auth

import com.lumi.data.auth.authErrorFor
import com.lumi.domain.auth.AuthError
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The codes Firebase actually sends.
 *
 * A delete that needs a fresh sign-in was reported as an unknown failure because the comparison
 * used hyphens and lower case while Firebase sends ERROR_REQUIRES_RECENT_LOGIN. The screen said
 * "the deletion stopped" forever, so the button could never finish.
 */
class AuthErrorMappingTest {

    @Test
    fun aStaleSignInIsReadAsOne() {
        assertEquals(AuthError.REAUTH_REQUIRED, authErrorFor("ERROR_REQUIRES_RECENT_LOGIN"))
        assertEquals(AuthError.REAUTH_REQUIRED, authErrorFor("requires-recent-login"))
    }

    @Test
    fun theOtherCodesStillLand() {
        assertEquals(AuthError.TOO_MANY_ATTEMPTS, authErrorFor("ERROR_TOO_MANY_REQUESTS"))
        assertEquals(AuthError.INVALID_EMAIL, authErrorFor("ERROR_INVALID_EMAIL"))
        assertEquals(AuthError.UNKNOWN, authErrorFor("ERROR_SOMETHING_ELSE"))
        assertEquals(AuthError.UNKNOWN, authErrorFor(null))
    }
}
