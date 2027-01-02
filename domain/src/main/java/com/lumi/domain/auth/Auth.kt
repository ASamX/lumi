package com.lumi.domain.auth

import kotlinx.coroutines.flow.Flow

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String?,
    val emailVerified: Boolean
)

enum class AuthError {
    INVALID_EMAIL,
    WRONG_PASSWORD,
    EMAIL_IN_USE,
    WEAK_PASSWORD,
    TOO_MANY_ATTEMPTS,
    NETWORK,
    /** Deleting an account needs a sign-in from a moment ago; Firebase refuses otherwise. */
    REAUTH_REQUIRED,
    /**
     * The account itself is gone, but something left on the phone or in the database did not
     * clear. This is not the same as a failed deletion, and the screen must not say the account
     * is unchanged when it is not.
     */
    DELETION_INCOMPLETE,
    UNKNOWN
}

/** The privacy policy version recorded against an account when she agrees. */
object LumiPolicy {
    const val VERSION = "2026-12-30"
    const val PRIVACY_URL = "https://lumi.abdulrahman-s-darwish.workers.dev/privacy"
}

class AuthException(val error: AuthError, cause: Throwable? = null) : Exception(error.name, cause)

interface AuthRepository {
    val currentUser: Flow<AuthUser?>
    suspend fun signUp(email: String, password: String, name: String, consentVersion: String)
    suspend fun signIn(email: String, password: String)
    suspend fun sendPasswordReset(email: String)
    suspend fun sendVerificationEmail()

    /** Ask the server for the current account again, so a confirmed email shows up at once. */
    suspend fun refreshUser()
    suspend fun signOut()

    /**
     * Deletes the account, and says what happened.
     *
     * The auth user goes first, because that is the step Firebase can refuse and the step that
     * leaves nothing half-deleted if it does: a refusal there means nothing has been removed yet.
     * Only after it succeeds are the server records and the phone wiped.
     */
    /**
     * Prove the sign-in again, with the password, so a delete can go through. Firebase refuses to
     * delete an account whose sign-in is old, and the only way past that is a fresh credential.
     */
    suspend fun reauthenticate(password: String)

    suspend fun deleteAccount()
}
