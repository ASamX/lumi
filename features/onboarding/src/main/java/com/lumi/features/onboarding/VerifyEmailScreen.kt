package com.lumi.features.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.model.LumiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifyEmailState(
    val sending: Boolean = false,
    /** "sent", "still" or "error". Null until something has happened. */
    val message: String? = null
)

/**
 * The account exists, but the email behind it is not confirmed yet. Nothing of the app opens
 * until it is: no cycle data, no conversation, no journal.
 *
 * The check runs by itself when she comes back from the mail app, so she never has to hunt for
 * a button after tapping the link.
 */
@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(VerifyEmailState())
    val state = _state.asStateFlow()

    /** Silent check, used when the screen comes back to the foreground. */
    fun refresh() {
        viewModelScope.launch {
            runCatching { authRepository.refreshUser() }
        }
    }

    /** The button: ask again, and say plainly what happened. */
    fun checkNow() {
        viewModelScope.launch {
            runCatching { authRepository.refreshUser() }
                .onSuccess { _state.update { it.copy(message = "still") } }
                .onFailure { _state.update { it.copy(message = "error") } }
        }
    }

    /** Never blocked behind anything: if the mail did not arrive, she can ask again at once. */
    fun resend() {
        if (_state.value.sending) return
        _state.update { it.copy(sending = true, message = null) }
        viewModelScope.launch {
            runCatching { authRepository.sendVerificationEmail() }
                .onSuccess { _state.update { it.copy(sending = false, message = "sent") } }
                .onFailure { _state.update { it.copy(sending = false, message = "error") } }
        }
    }

    fun signOut() {
        viewModelScope.launch { runCatching { authRepository.signOut() } }
    }
}

@Composable
fun VerifyEmailScreen(
    email: String,
    viewModel: VerifyEmailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Coming back from the mail app is exactly the moment to ask the server again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    VerifyEmailBody(
        state = state,
        email = email,
        onResend = viewModel::resend,
        onCheck = viewModel::checkNow,
        onSignOut = viewModel::signOut
    )
}

/** Renders the screen from a fixed state, for screenshots and previews. */
@Composable
fun VerifyEmailPreview(
    state: VerifyEmailState = VerifyEmailState(),
    email: String = "lumi@example.com"
) {
    VerifyEmailBody(state = state, email = email, onResend = {}, onCheck = {}, onSignOut = {})
}

@Composable
private fun VerifyEmailBody(
    state: VerifyEmailState,
    email: String,
    onResend: () -> Unit,
    onCheck: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalLumiStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LumiRobot(state = LumiState.GREETING, size = 170.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = strings.authVerifyTitle,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.authVerifyBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))

        LumiCard {
            Text(
                text = email,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(20.dp))

        LumiPrimaryButton(
            text = strings.authVerifyResend,
            onClick = onResend,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.sending
        )
        Spacer(Modifier.height(4.dp))
        LumiTextButton(text = strings.authVerifyCheck, onClick = onCheck)
        LumiTextButton(text = strings.authVerifySignOut, onClick = onSignOut)

        if (state.message != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = when (state.message) {
                    "sent" -> strings.authVerifyResent
                    "still" -> strings.authVerifyStillUnconfirmed
                    else -> strings.authErrorNetwork
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
