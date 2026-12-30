package com.lumi.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.auth.AuthError
import com.lumi.domain.auth.AuthException
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SignInState(
    val creatingAccount: Boolean = true,
    val working: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    @Suppress("unused") private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SignInState())
    val state = _state.asStateFlow()

    fun toggleMode() {
        _state.update { it.copy(creatingAccount = !it.creatingAccount, message = null) }
    }

    fun signUp(email: String, password: String, name: String, consentGiven: Boolean) {
        if (!looksLikeEmail(email) || password.length < 6) {
            _state.update {
                it.copy(
                    message = if (!looksLikeEmail(email)) "email" else "password",
                    isError = true
                )
            }
            return
        }
        if (!consentGiven) {
            _state.update { it.copy(message = "consent", isError = true) }
            return
        }
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            runCatching { authRepository.signUp(email, password, name, com.lumi.domain.auth.LumiPolicy.VERSION) }
                .onSuccess {
                    _state.update { s -> s.copy(working = false, message = "verify", isError = false) }
                }
                .onFailure { error -> fail(error) }
        }
    }

    fun signIn(email: String, password: String) {
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            runCatching { authRepository.signIn(email, password) }
                .onSuccess { _state.update { s -> s.copy(working = false) } }
                .onFailure { error -> fail(error) }
        }
    }

    fun sendReset(email: String) {
        if (!looksLikeEmail(email)) {
            _state.update { it.copy(message = "email", isError = true) }
            return
        }
        viewModelScope.launch {
            runCatching { authRepository.sendPasswordReset(email) }
                .onSuccess { _state.update { it.copy(message = "reset", isError = false) } }
                .onFailure { error -> fail(error) }
        }
    }

    private fun fail(error: Throwable) {
        val key = when ((error as? AuthException)?.error) {
            AuthError.INVALID_EMAIL -> "invalidEmail"
            AuthError.WRONG_PASSWORD -> "wrongPassword"
            AuthError.EMAIL_IN_USE -> "emailInUse"
            AuthError.WEAK_PASSWORD -> "weakPassword"
            AuthError.NETWORK -> "network"
            else -> "generic"
        }
        _state.update { it.copy(working = false, message = key, isError = true) }
    }

    private fun looksLikeEmail(value: String): Boolean =
        value.contains("@") && value.substringAfter("@").contains(".")
}
