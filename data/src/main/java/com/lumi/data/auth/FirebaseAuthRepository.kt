package com.lumi.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.lumi.domain.auth.AuthError
import com.lumi.domain.auth.AuthException
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.auth.AuthUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val currentUser: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { instance ->
            trySend(instance.currentUser?.toDomain())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signUp(email: String, password: String, name: String, consentVersion: String) {
        runAuth {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: throw AuthException(AuthError.UNKNOWN)
            val cleanName = name.trim()
            if (cleanName.isNotEmpty()) {
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()).await()
                firestore.collection("users").document(user.uid).set(
                    mapOf(
                        "name" to cleanName,
                        "email" to email.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "privacyConsentVersion" to consentVersion,
                        "privacyConsentAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                firestore.collection("users").document(user.uid).set(
                    mapOf(
                        "email" to email.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "privacyConsentVersion" to consentVersion,
                        "privacyConsentAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            user.sendEmailVerification().await()
        }
    }

    override suspend fun signIn(email: String, password: String) {
        runAuth { auth.signInWithEmailAndPassword(email.trim(), password).await() }
    }

    override suspend fun sendPasswordReset(email: String) {
        runAuth { auth.sendPasswordResetEmail(email.trim()).await() }
    }

    override suspend fun sendVerificationEmail() {
        runAuth { auth.currentUser?.sendEmailVerification()?.await() }
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun deleteAccount() {
        val user = auth.currentUser ?: throw AuthException(AuthError.UNKNOWN)
        runAuth {
            firestore.collection("users").document(user.uid).delete().await()
        }
        runAuth { user.delete().await() }
    }

    private inline fun runAuth(block: () -> Unit) {
        try {
            block()
        } catch (e: FirebaseAuthUserCollisionException) {
            throw AuthException(AuthError.EMAIL_IN_USE, e)
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw AuthException(AuthError.WEAK_PASSWORD, e)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw AuthException(AuthError.WRONG_PASSWORD, e)
        } catch (e: FirebaseAuthInvalidUserException) {
            throw AuthException(AuthError.WRONG_PASSWORD, e)
        } catch (e: IOException) {
            throw AuthException(AuthError.NETWORK, e)
        } catch (e: com.google.firebase.FirebaseNetworkException) {
            throw AuthException(AuthError.NETWORK, e)
        } catch (e: com.google.firebase.auth.FirebaseAuthException) {
            val code = e.errorCode
            throw when {
                code.contains("too-many-requests") -> AuthException(AuthError.TOO_MANY_ATTEMPTS, e)
                code.contains("email") -> AuthException(AuthError.INVALID_EMAIL, e)
                else -> AuthException(AuthError.UNKNOWN, e)
            }
        }
    }

    private fun FirebaseUser.toDomain(): AuthUser = AuthUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName,
        emailVerified = isEmailVerified
    )
}
