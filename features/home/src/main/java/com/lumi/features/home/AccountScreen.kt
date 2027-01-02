package com.lumi.features.home

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.auth.LumiPolicy
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.ThemeChoice
import com.lumi.domain.overlay.OverlayController
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountState(
    val name: String? = null,
    val email: String = "",
    val photoThumb: String? = null,
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val personality: LumiPersonality = LumiPersonality.GENTLE,
    val theme: ThemeChoice = ThemeChoice.LIGHT,
    val overlayEnabled: Boolean = false,
    /** Which build this is, so a stale install cannot be mistaken for a new one. */
    val versionName: String = "",
    val versionCode: Int = 0,
    /** What went wrong the last time she asked to delete, so the screen can say it. */
    val deleteProblem: DeleteProblem? = null
)

/** Why an account deletion did not happen, in words she can act on. */
enum class DeleteProblem { REAUTH, NETWORK, UNKNOWN, DELETION_INCOMPLETE }

/**
 * My account: who she is, how Lumi talks to her, how the app looks, the bubble outside the app,
 * and the two things that end an account.
 *
 * Everything here is a real setting that the rest of the app reads. Nothing on this screen is a
 * decoration.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val authRepository: AuthRepository,
    private val overlay: OverlayController
) : ViewModel() {

    private val deleteProblem = MutableStateFlow<DeleteProblem?>(null)

    private val baseState: StateFlow<AccountState> = combine(
        preferencesRepository.observe(),
        authRepository.currentUser,
        overlay.enabled
    ) { prefs, user, overlayOn ->
        AccountState(
            name = user?.displayName,
            email = user?.email.orEmpty(),
            photoThumb = prefs.photoThumb,
            language = prefs.language,
            personality = prefs.personality,
            theme = prefs.theme,
            overlayEnabled = overlayOn
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AccountState()
    )

    val state: StateFlow<AccountState> = combine(baseState, deleteProblem) { state, problem ->
        state.copy(deleteProblem = problem)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountState())

    fun setLanguage(language: Language) = launch { preferencesRepository.setLanguage(language) }

    fun setPersonality(personality: LumiPersonality) =
        launch { preferencesRepository.setPersonality(personality) }

    fun setTheme(theme: ThemeChoice) = launch { preferencesRepository.setTheme(theme) }

    fun setPhoto(base64Jpeg: String?) = launch { preferencesRepository.setPhotoThumb(base64Jpeg) }

    fun setOverlay(enabled: Boolean) = launch { overlay.setEnabled(enabled) }

    fun signOut() = launch { runCatching { authRepository.signOut() } }

    /**
     * Delete the account, and finish the job.
     *
     * The password is the confirmation, and it is asked for before anything is touched: the
     * server records have to be removed while the sign-in still exists, and a delete also needs a
     * sign-in from a moment ago. Confirming first means a refused delete costs nothing, and the
     * button finishes the job instead of stopping at a guard and asking her to sign out and back in.
     */
    fun deleteAccount(password: String? = null) = launch {
        deleteProblem.value = null
        if (password.isNullOrBlank()) {
            deleteProblem.value = DeleteProblem.REAUTH
            return@launch
        }
        val reauth = runCatching { authRepository.reauthenticate(password) }
        reauth.exceptionOrNull()?.let { error ->
            deleteProblem.value = problemOf(error)
            return@launch
        }
        deleteProblem.value = runCatching { authRepository.deleteAccount() }
            .exceptionOrNull()
            ?.let { problemOf(it) }
    }

    private fun problemOf(error: Throwable): DeleteProblem {
        val auth = error as? com.lumi.domain.auth.AuthException
        return when (auth?.error) {
            com.lumi.domain.auth.AuthError.REAUTH_REQUIRED -> DeleteProblem.REAUTH
            com.lumi.domain.auth.AuthError.NETWORK -> DeleteProblem.NETWORK
            com.lumi.domain.auth.AuthError.DELETION_INCOMPLETE -> DeleteProblem.DELETION_INCOMPLETE
            else -> DeleteProblem.UNKNOWN
        }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    versionName: String,
    versionCode: Int,
    onOpenMemory: () -> Unit = {},
    onOpenRobotLook: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountBody(
        state = state.copy(versionName = versionName, versionCode = versionCode),
        onBack = onBack,
        onLanguage = viewModel::setLanguage,
        onPersonality = viewModel::setPersonality,
        onTheme = viewModel::setTheme,
        onPhoto = viewModel::setPhoto,
        onOverlay = viewModel::setOverlay,
        onSignOut = viewModel::signOut,
        onDelete = { password -> viewModel.deleteAccount(password) },
        onOpenMemory = onOpenMemory,
        onOpenRobotLook = onOpenRobotLook,
        onOpenInsights = onOpenInsights,
        onOpenPrivacy = onOpenPrivacy
    )
}

/** Renders the screen from a fixed state, for screenshots and previews. */
@Composable
fun AccountPreview(state: AccountState = AccountState()) {
    AccountBody(
        state = state,
        onBack = {},
        onLanguage = {},
        onPersonality = {},
        onTheme = {},
        onPhoto = {},
        onOverlay = {},
        onSignOut = {},
        onDelete = {},
        onOpenMemory = {},
        onOpenRobotLook = {},
        onOpenInsights = {},
        onOpenPrivacy = {}
    )
}

@Composable
private fun AccountBody(
    state: AccountState,
    onBack: () -> Unit,
    onLanguage: (Language) -> Unit,
    onPersonality: (LumiPersonality) -> Unit,
    onTheme: (ThemeChoice) -> Unit,
    onPhoto: (String?) -> Unit,
    onOverlay: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDelete: (String?) -> Unit,
    onOpenMemory: () -> Unit = {},
    onOpenRobotLook: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    accountPhotoToBase64(context, uri)
                }
                if (encoded != null) onPhoto(encoded)
            }
        }
    }
    var askOverlay by remember { mutableStateOf(false) }
    // Nothing destructive happens on one tap.
    var confirming by remember { mutableStateOf<String?>(null) }
    var overlayFailed by remember { mutableStateOf(false) }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        if (askOverlay && android.provider.Settings.canDrawOverlays(context)) {
            askOverlay = false
            overlayFailed = false
            onOverlay(true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = strings.backLabel, onClick = onBack)
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.accountTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))

        // Who she is.
        Row(verticalAlignment = Alignment.CenterVertically) {
            val photo = remember(state.photoThumb) { decodePhoto(state.photoThumb) }
            if (photo != null) {
                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
            } else {
                LumiRobot(state = LumiState.GREETING, size = 72.dp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = state.name?.takeIf { it.isNotBlank() } ?: strings.authName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = state.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LumiTextButton(
                text = strings.changePhoto,
                onClick = {
                    picker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            )
            if (state.photoThumb != null) {
                LumiTextButton(text = strings.removePhoto, onClick = { onPhoto(null) })
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(strings.accountLanguage)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.language == Language.ENGLISH,
                onClick = { onLanguage(Language.ENGLISH) },
                label = { Text("English") }
            )
            FilterChip(
                selected = state.language == Language.ARABIC,
                onClick = { onLanguage(Language.ARABIC) },
                label = { Text("العربية") }
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(strings.accountStyle)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.personality == LumiPersonality.GENTLE,
                onClick = { onPersonality(LumiPersonality.GENTLE) },
                label = { Text(strings.styleGentle) }
            )
            FilterChip(
                selected = state.personality == LumiPersonality.PLAYFUL,
                onClick = { onPersonality(LumiPersonality.PLAYFUL) },
                label = { Text(strings.stylePlayful) }
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(strings.accountTheme)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.theme == ThemeChoice.LIGHT,
                onClick = { onTheme(ThemeChoice.LIGHT) },
                label = { Text(strings.themeLight) }
            )
            FilterChip(
                selected = state.theme == ThemeChoice.DARK,
                onClick = { onTheme(ThemeChoice.DARK) },
                label = { Text(strings.themeDark) }
            )
            FilterChip(
                selected = state.theme == ThemeChoice.SYSTEM,
                onClick = { onTheme(ThemeChoice.SYSTEM) },
                label = { Text(strings.themeSystem) }
            )
        }

        Spacer(Modifier.height(20.dp))
        LumiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = strings.overlayTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.overlayBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.overlayEnabled,
                    onCheckedChange = { want ->
                        if (want && !android.provider.Settings.canDrawOverlays(context)) {
                            overlayFailed = false
                            askOverlay = true
                            if (!OverlayPermission.open(context)) overlayFailed = true
                        } else {
                            onOverlay(want)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        // What she noticed over time, with its evidence on each row.
        com.lumi.core.designsystem.component.LumiLinkRow(
            title = if (strings.languageName == "العربية") "حاجات لاحظتها" else "Things I noticed",
            onClick = onOpenInsights
        )

        Spacer(Modifier.height(12.dp))
        // How Lumi looks, on its own screen.
        com.lumi.core.designsystem.component.LumiLinkRow(
            title = if (strings.languageName == "العربية") "شكل لومي" else "How Lumi looks",
            onClick = onOpenRobotLook
        )

        Spacer(Modifier.height(12.dp))
        // What Lumi remembers, hers to read and hers to delete.
        com.lumi.core.designsystem.component.LumiLinkRow(
            title = strings.memoryTitle,
            onClick = onOpenMemory
        )

        Spacer(Modifier.height(12.dp))
        // What is on this phone, what goes to the account, and how to take it or delete it.
        com.lumi.core.designsystem.component.LumiLinkRow(
            title = strings.privacyTitle,
            onClick = onOpenPrivacy
        )

        Spacer(Modifier.height(20.dp))
        LumiTextButton(
            text = strings.authPrivacyLink,
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(LumiPolicy.PRIVACY_URL)
                        )
                    )
                }
            }
        )

        Spacer(Modifier.height(8.dp))
        LumiSecondaryButton(
            text = strings.authSignOut,
            onClick = { confirming = "signout" },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LumiTextButton(
            text = strings.authDeleteAccount,
            onClick = { confirming = "delete" },
            modifier = Modifier.fillMaxWidth()
        )
        state.deleteProblem?.let { problem ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (problem) {
                    DeleteProblem.REAUTH -> if (state.language == Language.ARABIC) {
                        "المسح محتاج يتأكد إنك إنتي. اضغطي «امسحي حسابي» تاني واكتبي كلمة السر، والمسح هيكمل."
                    } else {
                        "Deleting needs to confirm it is you. Press delete again and type your password, and it will finish."
                    }
                    DeleteProblem.NETWORK -> if (state.language == Language.ARABIC) {
                        "مفيش نت. الحساب زي ما هو، وجرّبي تاني لما النت يرجع."
                    } else {
                        "No connection. Your account is unchanged; try again when you are online."
                    }
                    // Nothing was removed: Firebase refuses before it deletes anything, so this
                    // one can honestly say the account is whole.
                    DeleteProblem.UNKNOWN -> if (state.language == Language.ARABIC) {
                        "المسح وقف قبل ما يشيل أي حاجة. حسابك زي ما هو، وجرّبي تاني."
                    } else {
                        "The deletion stopped before anything was removed. Your account is whole; try again."
                    }
                    // The opposite case, and the reason this message exists: the account is gone
                    // and something was left behind. Saying "unchanged" here would be a lie.
                    DeleteProblem.DELETION_INCOMPLETE -> if (state.language == Language.ARABIC) {
                        "حسابك اتشال خلاص. بس في حاجة على التليفون ما اتمسحتش. اقفلي التطبيق وافتحيه، ولو لقيتي أي بيانات استعملي «امسحي بياناتي»."
                    } else {
                        "Your account is deleted. Something on this phone did not clear, though. Close and reopen Lumi, and if anything is still there, use erase my data."
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (state.versionName.isBlank()) "" else "Lumi ${state.versionName} (${state.versionCode})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
    }

    if (confirming != null) {
        val deleting = confirming == "delete"
        // The password is the confirmation for a delete. It is asked for every time, because the
        // delete needs a sign-in from a moment ago and because nothing is removed until it is
        // given: a refused delete then costs nothing at all.
        val needsPassword = deleting
        var password by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirming = null },
            title = {
                Text(
                    text = if (deleting) strings.accountDeleteTitle else strings.accountSignOutTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = if (deleting) strings.accountDeleteBody else strings.accountSignOutBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (needsPassword) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (state.language == Language.ARABIC) {
                                "اكتبي كلمة السر عشان نأكد إنك إنتي، وبعدها المسح يكمل."
                            } else {
                                "Type your password to confirm it is you, and the delete will finish."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        androidx.compose.material3.OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            label = {
                                Text(
                                    if (state.language == Language.ARABIC) "كلمة السر" else "Password"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val typed = password
                        confirming = null
                        if (deleting) onDelete(typed.ifBlank { null }) else onSignOut()
                    },
                    // A delete cannot go ahead without the confirmation, so it stays disabled
                    // rather than being pressable and then refused.
                    enabled = !deleting || password.isNotBlank()
                ) {
                    Text(
                        text = if (deleting) strings.accountConfirmDelete else strings.accountConfirmSignOut,
                        // A destructive action is red, and it says what it will do.
                        color = if (deleting) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirming = null }) {
                    Text(strings.periodCancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (askOverlay) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askOverlay = false },
            title = { Text(strings.overlayPermissionTitle) },
            text = {
                Text(
                    if (overlayFailed) strings.overlayPermissionCannotOpen
                    else strings.overlayPermissionBody
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { overlayFailed = !OverlayPermission.open(context) }
                ) {
                    Text(strings.overlayPermissionOpen)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { askOverlay = false }) {
                    Text(strings.periodCancel)
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        // Explicit, so a dark theme cannot leave the section titles black on near-black.
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 8.dp),
        textAlign = TextAlign.Start
    )
}

/** Shrinks the chosen photo to a small square JPEG, so the account copy stays tiny. */
private fun accountPhotoToBase64(context: android.content.Context, uri: android.net.Uri): String? =
    runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(input) ?: return null
        val side = minOf(original.width, original.height).coerceAtLeast(1)
        val scale = 128f / side
        val width = (original.width * scale).toInt().coerceAtLeast(1)
        val height = (original.height * scale).toInt().coerceAtLeast(1)
        val scaled = android.graphics.Bitmap.createScaledBitmap(original, width, height, true)
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

private fun decodePhoto(thumb: String?): android.graphics.Bitmap? {
    if (thumb.isNullOrBlank()) return null
    return runCatching {
        val bytes = Base64.decode(thumb, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
