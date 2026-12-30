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
    UNKNOWN
}

class AuthException(val error: AuthError, cause: Throwable? = null) : Exception(error.name, cause)

interface AuthRepository {
    val currentUser: Flow<AuthUser?>
    suspend fun signUp(email: String, password: String, name: String)
    suspend fun signIn(email: String, password: String)
    suspend fun sendPasswordReset(email: String)
    suspend fun sendVerificationEmail()
    suspend fun signOut()
    suspend fun deleteAccount()
}
