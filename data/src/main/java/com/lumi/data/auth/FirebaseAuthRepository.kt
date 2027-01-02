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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val localWipe: com.lumi.data.local.LocalDataWiper
) : AuthRepository {

    /** Bumped when we ask the server again, so the flow re-reads the account. */
    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private companion object {
        /** Every subcollection under users/{uid} this app writes, emptied before the profile goes. */
        val SERVER_COLLECTIONS = listOf("cycles", "checkIns")
    }

    override val currentUser: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { instance ->
            trySend(instance.currentUser?.toDomain())
        }
        auth.addAuthStateListener(listener)
        // A reload does not always reach the auth-state listener, so the refresh pushes the
        // fresh account through the same flow itself. Without this an email confirmed in the
        // mail app would leave her looking at the same screen until she restarted the app.
        val refresher = launch { refreshTrigger.collect { trySend(auth.currentUser?.toDomain()) } }
        awaitClose {
            refresher.cancel()
            auth.removeAuthStateListener(listener)
        }
    }

    override suspend fun refreshUser() {
        runAuth { auth.currentUser?.reload()?.await() }
        refreshTrigger.tryEmit(Unit)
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
        // No signed-in user means the identity has to be established again before anything can
        // be removed, which is the same instruction as a stale sign-in, not an unknown failure.
        val user = auth.currentUser ?: throw AuthException(AuthError.REAUTH_REQUIRED)
        val uid = user.uid
        // The server records go first, while the sign-in still exists. The rules only let the
        // owner delete them, and deleting the identity signs the client out, so a cleanup that
        // ran after the auth delete was refused with PERMISSION_DENIED every single time: the
        // account disappeared and the phone was told the deletion had failed. Removing the
        // records here is also what makes "deleted means deleted" true on the server.
        //
        // Nothing is touched until the sign-in is confirmed fresh, so a refusal at this point
        // still leaves the account whole.
        runAuth {
            val userDoc = firestore.collection("users").document(uid)
            // Firestore does not cascade: deleting the profile document leaves every subcollection
            // behind, so each one is emptied first.
            for (name in SERVER_COLLECTIONS) {
                userDoc.collection(name).get().await().documents.forEach { it.reference.delete().await() }
            }
            userDoc.delete().await()
        }
        // The identity is removed last, once there is nothing left to orphan.
        runAuth { user.delete().await() }
        // And then it is checked, rather than assumed: an account that still signs in after a
        // delete that looked like it worked is the worst thing this button could do. If the
        // identity survived, say so instead of telling her it is gone.
        if (auth.currentUser != null) {
            throw AuthException(AuthError.DELETION_INCOMPLETE)
        }
        // From here the identity is gone, so what is left is this phone. A failure here is
        // reported as incomplete, never as "unchanged".
        runCatching { localWipe.clearEverything() }
            .onFailure { throw AuthException(AuthError.DELETION_INCOMPLETE, it) }
    }

    override suspend fun reauthenticate(password: String) {
        val user = auth.currentUser ?: throw AuthException(AuthError.REAUTH_REQUIRED)
        val email = user.email ?: throw AuthException(AuthError.REAUTH_REQUIRED)
        val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, password)
        runAuth { user.reauthenticate(credential).await() }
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
            throw AuthException(authErrorFor(e.errorCode), e)
        }
    }

    private fun FirebaseUser.toDomain(): AuthUser = AuthUser(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName,
        emailVerified = isEmailVerified
    )
}

/**
 * The app's own error for a Firebase auth code.
 *
 * Firebase reports codes like ERROR_REQUIRES_RECENT_LOGIN: upper case, with underscores. They used
 * to be compared against "requires-recent-login", which never matched, so a delete that needed a
 * fresh sign-in was reported as an unknown failure and could never finish. The code is normalised
 * before it is matched, and this is a plain function so the mapping can be tested without Firebase.
 */
fun authErrorFor(code: String?): AuthError {
    val normalised = code.orEmpty().lowercase().replace('_', '-')
    return when {
        normalised.contains("too-many-requests") -> AuthError.TOO_MANY_ATTEMPTS
        // The SDK says ERROR_REQUIRES_RECENT_LOGIN and the server behind it says
        // CREDENTIAL_TOO_OLD_LOGIN_AGAIN for the same refusal. Both are the same instruction:
        // confirm it is her, then finish the delete.
        normalised.contains("requires-recent-login") -> AuthError.REAUTH_REQUIRED
        normalised.contains("credential-too-old") || normalised.contains("too-old-login") ->
            AuthError.REAUTH_REQUIRED
        normalised.contains("email") -> AuthError.INVALID_EMAIL
        else -> AuthError.UNKNOWN
    }
}
