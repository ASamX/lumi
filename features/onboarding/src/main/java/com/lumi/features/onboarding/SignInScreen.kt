package com.lumi.features.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.auth.AuthError
import com.lumi.domain.model.LumiState

private fun openPrivacyPolicy(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(com.lumi.domain.auth.LumiPolicy.PRIVACY_URL)
            )
        )
    }
}

@Composable
fun SignInScreen(viewModel: SignInViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SignInBody(
        state = state,
        onSignUp = viewModel::signUp,
        onSignIn = viewModel::signIn,
        onReset = viewModel::sendReset,
        onToggle = viewModel::toggleMode
    )
}

/** Renders the account screen from a fixed state, for screenshots and previews. */
@Composable
fun SignInPreview(
    state: SignInState = SignInState(),
    consentTicked: Boolean = false
) {
    SignInBody(
        state = state,
        consentDefault = consentTicked,
        onSignUp = { _, _, _, _ -> },
        onSignIn = { _, _ -> },
        onReset = {},
        onToggle = {}
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SignInBody(
    state: SignInState,
    consentDefault: Boolean = false,
    onSignUp: (String, String, String, Boolean) -> Unit,
    onSignIn: (String, String) -> Unit,
    onReset: (String) -> Unit,
    onToggle: () -> Unit
) {
    val strings = LocalLumiStrings.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(consentDefault) }
    val context = androidx.compose.ui.platform.LocalContext.current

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
            text = if (state.creatingAccount) strings.authCreateTitle else strings.authSignInTitle,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.welcomeBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        LumiCard {
            Column {
                if (state.creatingAccount) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.authName) },
                        placeholder = { Text(strings.authNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.authEmail) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.authPassword) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small
                )
                if (state.creatingAccount) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = consent,
                            onCheckedChange = { consent = it }
                        )
                        // One line, one link: the words "Privacy Policy" inside the sentence
                        // are the coloured, tappable part, and there is no second link below.
                        androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.authConsentBefore,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = strings.authPrivacyLink,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { openPrivacyPolicy(context) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                LumiPrimaryButton(
                    text = if (state.creatingAccount) strings.authSignUp else strings.authSignIn,
                    onClick = {
                        if (state.creatingAccount) onSignUp(email, password, name, consent)
                        else onSignIn(email, password)
                    },
                    enabled = !state.working && (!state.creatingAccount || consent),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!state.creatingAccount) {
                    LumiTextButton(
                        text = strings.authForgot,
                        onClick = { onReset(email) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(4.dp))
                LumiTextButton(
                    text = if (state.creatingAccount) strings.authSwitchToSignIn else strings.authSwitchToSignUp,
                    onClick = onToggle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        state.message?.let { key ->
            val message = when (key) {
                "verify" -> strings.authVerifyNotice
                "reset" -> strings.authResetSent
                "email", "invalidEmail" -> strings.authErrorInvalidEmail
                "password", "weakPassword" -> strings.authErrorWeakPassword
                "emailInUse" -> strings.authErrorEmailInUse
                "wrongPassword" -> strings.authErrorWrongPassword
                "network" -> strings.authErrorNetwork
                "consent" -> strings.authConsentRequired
                else -> strings.authErrorGeneric
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = strings.privacyLine,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
    }
}

fun AuthError.message(strings: com.lumi.core.designsystem.text.LumiStrings): String = when (this) {
    AuthError.INVALID_EMAIL -> strings.authErrorInvalidEmail
    AuthError.WRONG_PASSWORD -> strings.authErrorWrongPassword
    AuthError.EMAIL_IN_USE -> strings.authErrorEmailInUse
    AuthError.WEAK_PASSWORD -> strings.authErrorWeakPassword
    AuthError.NETWORK -> strings.authErrorNetwork
    AuthError.TOO_MANY_ATTEMPTS -> strings.authErrorGeneric
    // Signing in again is exactly what a stale session needs, so it is not an error here.
    AuthError.REAUTH_REQUIRED -> strings.authErrorGeneric
    AuthError.DELETION_INCOMPLETE -> strings.authErrorGeneric
    AuthError.UNKNOWN -> strings.authErrorGeneric
}
