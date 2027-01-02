package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.domain.lock.AppLock
import com.lumi.domain.lock.PinLock
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the lock has been opened for this session.
 *
 * Held for the life of the process, not the screen: opening the journal and coming back should not
 * ask for the PIN again. Leaving the app, or the neutral screen's own back, does not lock it -
 * only a fresh process does, which is the behaviour a phone in a pocket actually needs.
 */
@Singleton
class AppLockSession @Inject constructor() {
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    fun open() { _unlocked.value = true }
    fun close() { _unlocked.value = false }
}

/** What the gate needs to draw itself. */
data class LockUiState(
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val lock: AppLock = AppLock(),
    val unlocked: Boolean = false,
    val wrongTries: Int = 0,
    val waitSecondsLeft: Int = 0,
    /** The signed-in account, when there is one. It is the fallback proof when the phone has none. */
    val accountEmail: String? = null,
    /** Seconds left before the account password can be tried again. */
    val accountWaitSecondsLeft: Int = 0,
    /** The account could not be reached, which is not the same as a wrong password. */
    val accountOffline: Boolean = false
) {
    val accountAvailable: Boolean get() = accountEmail != null

    /** The lock is in the way right now. */
    val locked: Boolean get() = lock.active && !unlocked
}

@HiltViewModel
class LockGateViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val preferences: PreferencesRepository,
    private val session: AppLockSession,
    private val authRepository: com.lumi.domain.auth.AuthRepository
) : ViewModel() {

    private val wrong = MutableStateFlow(0)
    private val waitLeft = MutableStateFlow(0)
    private val accountTries = MutableStateFlow(0)
    private val accountWait = MutableStateFlow(0)
    private val offline = MutableStateFlow(false)

    private val base: kotlinx.coroutines.flow.Flow<LockUiState> = kotlinx.coroutines.flow.combine(
        preferences.observe(),
        preferences.observeAppLock(),
        session.unlocked,
        wrong,
        waitLeft
    ) { prefs, lock, unlocked, wrongTries, waitSecondsLeft ->
        LockUiState(
            language = prefs.language,
            lock = lock,
            unlocked = unlocked,
            wrongTries = wrongTries,
            waitSecondsLeft = waitSecondsLeft
        )
    }

    val state: StateFlow<LockUiState> = kotlinx.coroutines.flow.combine(
        base,
        authRepository.currentUser,
        accountWait,
        offline
    ) { state, user, waitSeconds, isOffline ->
        state.copy(
            accountEmail = user?.email,
            accountWaitSecondsLeft = waitSeconds,
            accountOffline = isOffline
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LockUiState())

    fun tryPin(pin: String, onWrong: () -> Unit) {
        if (waitLeft.value > 0) return
        viewModelScope.launch {
            if (preferences.verifyAppLockPin(pin)) {
                wrong.value = 0
                waitLeft.value = 0
                session.open()
            } else {
                val tries = wrong.value + 1
                wrong.value = tries
                onWrong()
                val wait = PinLock.waitSecondsAfter(tries).toInt()
                if (wait > 0) {
                    waitLeft.value = wait
                    while (waitLeft.value > 0) {
                        delay(1_000)
                        waitLeft.value = waitLeft.value - 1
                    }
                }
            }
        }
    }

    /**
     * Forgetting the PIN is not a reason to lose anything. This clears the lock and keeps every
     * record: the entries were never encrypted with the PIN, so there is nothing to lose.
     */
    /**
     * The account is the proof when the phone has no screen lock: signing in again is the one thing
     * someone who picked up the phone cannot do.
     */
    fun confirmWithAccount(email: String, password: String, onWrong: () -> Unit) {
        if (accountWait.value > 0) return
        viewModelScope.launch {
            if (!isOnline()) {
                // Offline is not a wrong password. Saying so is the difference between "try again"
                // and "you typed it wrong" when she did not.
                offline.value = true
                return@launch
            }
            offline.value = false
            val ok = runCatching { authRepository.signIn(email, password) }.isSuccess
            if (ok) {
                forgotPin()
            } else {
                onWrong()
                // The same slow-down the PIN gets: a password form that answers instantly is a
                // password form that can be guessed all afternoon.
                val tries = accountTries.value + 1
                accountTries.value = tries
                val wait = PinLock.waitSecondsAfter(tries).toInt()
                if (wait > 0) {
                    accountWait.value = wait
                    while (accountWait.value > 0) {
                        delay(1_000)
                        accountWait.value = accountWait.value - 1
                    }
                }
            }
        }
    }

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return true
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun forgotPin() {
        viewModelScope.launch {
            preferences.disableAppLock()
            wrong.value = 0
            waitLeft.value = 0
            session.open()
        }
    }
}

@Composable
fun LockScreen(
    viewModel: LockGateViewModel = hiltViewModel(),
    // Last, so callers can write `LockScreen { JournalScreen(...) }`: a trailing lambda binds to
    // the final parameter, and putting the content first silently passed it as the view model.
    lockedContent: @Composable () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.locked) {
        lockedContent()
        return
    }
    // Removing the lock is the one action that has to prove it is her, or the lock protects her
    // from nobody: anyone holding the unlocked phone would tap "I forgot" and read the journal.
    val context = androidx.compose.ui.platform.LocalContext.current
    var askingForAccount by remember { mutableStateOf(false) }
    val canConfirm = remember(context) {
        (context.getSystemService(android.content.Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager)
            ?.isDeviceSecure == true
    }
    val confirmItIsHer = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (com.lumi.domain.lock.AppLockRules.canRemoveLock(
                deviceSecure = canConfirm,
                confirmedByDevice = result.resultCode == android.app.Activity.RESULT_OK
            )
        ) {
            viewModel.forgotPin()
        }
    }
    LockContent(
        language = state.language,
        waitSecondsLeft = state.waitSecondsLeft,
        deviceCredentialAvailable = canConfirm,
        onTryPin = { pin, onWrong -> viewModel.tryPin(pin, onWrong) },
        accountAvailable = state.accountAvailable,
        onForgotPin = {
            val keyguard = context.getSystemService(android.content.Context.KEYGUARD_SERVICE)
                as? android.app.KeyguardManager
            val intent = if (canConfirm) keyguard?.createConfirmDeviceCredentialIntent(
                if (state.language == Language.ARABIC) "افتحي القفل" else "Unlock Lumi",
                if (state.language == Language.ARABIC) {
                    "أكدي إنه إنتي برقم التليفون نفسه."
                } else {
                    "Confirm it is you with your phone's own lock."
                }
            ) else null
            when {
                intent != null -> runCatching { confirmItIsHer.launch(intent) }
                // No screen lock on the phone, but she has an account: ask for that, because
                // someone who picked the phone up cannot sign in as her.
                state.accountEmail != null -> askingForAccount = true
                // Neither exists. The dialog she just confirmed already said the lock cannot be
                // enforced on this phone, so there is nothing to pretend to check.
                else -> viewModel.forgotPin()
            }
        }
    )

    if (askingForAccount) {
        AccountConfirmDialog(
            language = state.language,
            email = state.accountEmail.orEmpty(),
            waitSecondsLeft = state.accountWaitSecondsLeft,
            offline = state.accountOffline,
            onConfirm = { password, onWrong ->
                viewModel.confirmWithAccount(state.accountEmail.orEmpty(), password, onWrong)
            },
            onDismiss = { askingForAccount = false }
        )
    }
}

/**
 * The lock itself: one field, one button, and a way out that does not lose anything.
 *
 * Written as a plain composable so it can be rendered without a view model.
 */
@Composable
fun LockContent(
    language: Language,
    waitSecondsLeft: Int = 0,
    /** True when the phone has its own lock, which is what recovery asks for. */
    deviceCredentialAvailable: Boolean = false,
    accountAvailable: Boolean = false,
    onTryPin: (String, () -> Unit) -> Unit = { _, _ -> },
    onForgotPin: () -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var confirmForgot by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = if (arabic) "المفكرة مقفولة" else "The journal is locked",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "دخّلي الرقم السري بتاعك. لو نسيته، مفيش حاجة هتضيع."
            } else {
                "Enter your PIN. If you've forgotten it, nothing is lost."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = pin,
            onValueChange = { value ->
                if (value.length <= PinLock.MAX_DIGITS && value.all { it.isDigit() }) {
                    pin = value
                    wrong = false
                }
            },
            label = { Text(if (arabic) "الرقم السري" else "PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (waitSecondsLeft > 0) {
            Text(
                text = if (arabic) {
                    "استني $waitSecondsLeft ثانية وجرّبي تاني. مفيش حاجة هتتمسح."
                } else {
                    "Wait $waitSecondsLeft seconds and try again. Nothing is deleted."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (wrong) {
            Text(
                text = if (arabic) "الرقم مش صح. جرّبي تاني." else "That PIN is not right. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        LumiPrimaryButton(
            text = if (arabic) "افتحي" else "Open",
            onClick = {
                if (PinLock.isValid(pin)) {
                    onTryPin(pin) { wrong = true; pin = "" }
                } else {
                    wrong = true
                }
            },
            enabled = waitSecondsLeft == 0,
            modifier = Modifier.fillMaxWidth()
        )
        LumiTextButton(
            text = if (arabic) "نسيت الرقم السري" else "I forgot my PIN",
            onClick = { confirmForgot = true },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (confirmForgot) {
        ForgotPinDialog(
            language = language,
            deviceCredentialAvailable = deviceCredentialAvailable,
            accountAvailable = accountAvailable,
            onConfirm = { confirmForgot = false; onForgotPin() },
            onDismiss = { confirmForgot = false }
        )
    }
}

/** Render entry point: the lock as it looks, with no view model behind it. */
@Composable
fun LockPreview(language: Language) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LockContent(language = language)
    }
}

/** What the settings screen is telling her after a try. */
enum class LockSetupNote { NONE, PIN_TOO_SHORT, PIN_MISMATCH, WRONG_PIN, TURNED_ON, TURNED_OFF }

data class LockSetupState(
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val lock: AppLock = AppLock(),
    val note: LockSetupNote = LockSetupNote.NONE,
    /** The phone has a screen lock of its own, which is what makes this lock mean anything. */
    val deviceSecure: Boolean = true,
    /** Or she has an account, which is the fallback proof when the phone has none. */
    val accountAvailable: Boolean = false
) {
    /** The lock is on, but on this phone it cannot keep anyone out. */
    val cannotBeEnforced: Boolean get() = lock.active && !deviceSecure && !accountAvailable
}

@HiltViewModel
class AppLockSettingsViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val preferences: PreferencesRepository,
    private val session: AppLockSession,
    authRepository: com.lumi.domain.auth.AuthRepository
) : ViewModel() {

    private val note = MutableStateFlow(LockSetupNote.NONE)

    private val deviceSecure = (context.getSystemService(android.content.Context.KEYGUARD_SERVICE)
        as? android.app.KeyguardManager)?.isDeviceSecure == true

    val state: StateFlow<LockSetupState> = kotlinx.coroutines.flow.combine(
        preferences.observe(),
        preferences.observeAppLock(),
        note,
        authRepository.currentUser
    ) { prefs, lock, current, user ->
        LockSetupState(
            language = prefs.language,
            lock = lock,
            note = current,
            deviceSecure = deviceSecure,
            accountAvailable = user != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LockSetupState())

    fun enable(pin: String, confirm: String) {
        note.value = when {
            !PinLock.isValid(pin) -> LockSetupNote.PIN_TOO_SHORT
            pin != confirm -> LockSetupNote.PIN_MISMATCH
            else -> LockSetupNote.TURNED_ON
        }
        if (note.value != LockSetupNote.TURNED_ON) return
        viewModelScope.launch {
            preferences.enableAppLock(pin)
            // She is the one setting it, so she is not locked out of what she just protected.
            session.open()
        }
    }

    fun disable(pin: String) {
        viewModelScope.launch {
            if (preferences.verifyAppLockPin(pin)) {
                preferences.disableAppLock()
                session.open()
                note.value = LockSetupNote.TURNED_OFF
            } else {
                note.value = LockSetupNote.WRONG_PIN
            }
        }
    }

    fun clearNote() { note.value = LockSetupNote.NONE }

    /** Locks the journal, memories and export right now, without touching the PIN. */
    fun lockNow() { session.close() }
}

/**
 * Turning the lock on or off, with the honest sentence about what it costs.
 *
 * The lost-phone limit is on this screen, before the first PIN is chosen, because it is the one
 * fact that changes her decision and it cannot live in a policy page.
 */
@Composable
fun AppLockSettingsScreen(
    onBack: () -> Unit,
    viewModel: AppLockSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppLockSettingsBody(
        state = state,
        onBack = onBack,
        onEnable = { pin, confirm -> viewModel.enable(pin, confirm) },
        onDisable = { pin -> viewModel.disable(pin) },
        onLockNow = { viewModel.lockNow() }
    )
}

/** The settings screen without its view model, so it can be rendered and looked at. */
@Composable
fun AppLockSettingsPreview(
    language: Language = Language.ARABIC,
    active: Boolean = false,
    note: LockSetupNote = LockSetupNote.NONE
) {
    AppLockSettingsBody(
        state = LockSetupState(
            language = language,
            lock = AppLock(enabled = active, pinSet = active),
            note = note
        ),
        onBack = {},
        onEnable = { _, _ -> },
        onDisable = { },
        onLockNow = { }
    )
}

@Composable
private fun AppLockSettingsBody(
    state: LockSetupState,
    onBack: () -> Unit,
    onEnable: (String, String) -> Unit,
    onDisable: (String) -> Unit,
    onLockNow: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val arabic = state.language == Language.ARABIC

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "قفل التطبيق" else "App lock",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        if (state.lock.active && state.deviceSecure) {
            // The account is a fallback for a phone with no lock of its own, not a feature of this
            // one: saying so keeps the lock from reading as something the account provides.
            Text(
                text = if (arabic) {
                    "القفل ده على تليفونك نفسه، والحساب مش هو اللي بيقفله."
                } else {
                    "This lock is your phone's own. The account does not lock Lumi."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.cannotBeEnforced) {
            // The same promise the dialog makes, in the place she turns it on: a lock that cannot
            // keep anyone out must not be described anywhere as if it does.
            Text(
                text = if (arabic) {
                    "القفل ده مش بيتقفل بيه على حاجة على التليفون ده: مفيش رقم للتليفون ولا حساب، " +
                        "فاللي ماسك التليفون يفتح لومي. حطي رقم للتليفون أو اعملي حساب."
                } else {
                    "On this phone the lock cannot keep anyone out: there is no screen lock and no " +
                        "account, so anyone holding the phone can open Lumi. Set a screen lock or make " +
                        "an account."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        LumiCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (arabic) "إيه اللي بيتقفل" else "What gets locked",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (arabic) {
                        "المفكرة، والذكريات اللي لومي فاكرها عنك، وتصدير بياناتك."
                    } else {
                        "The journal, the memories Lumi keeps about you, and exporting your data."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (arabic) {
                        "شاشة المساعدة بتفضل مفتوحة دايمًا. القفل مش هيمنعك من إنك تطلبي حد."
                    } else {
                        "The help screen stays open, always. The lock never stands between you and asking for help."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (arabic) {
                        "لو نسيتي الرقم، مش هتتأقفلي بره حاجاتك: التليفون نفسه بيسألك إنه إنتي " +
                            "(البصمة أو رقم التليفون)، وبعدها القفل يتشال وكل حاجة تفضل زي ما هي. " +
                            "بس لو التليفون ضاع، المفكرة بتضيع معاه، لأنها مش بتطلع من التليفون أبدًا."
                    } else {
                        "If you forget the PIN you are not shut out of your own records: your phone asks you " +
                            "to confirm it is you (fingerprint or the phone's own PIN), then the lock comes off " +
                            "and everything stays. But if the phone is lost, the journal goes with it, because " +
                            "it never leaves the phone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (arabic) {
                        "وقفل لومي ده قفل خصوصية، مش تشفير: بيمنع اللي ماسك تليفونك من إنه يتصفح، " +
                            "بس اللي يعرف رقم التليفون بيفتح."
                    } else {
                        "And Lumi's lock is a privacy screen, not encryption: it stops someone holding your " +
                            "phone from browsing, but anyone who knows your phone's own PIN can open it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!state.lock.active) {
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    if (value.length <= PinLock.MAX_DIGITS && value.all { it.isDigit() }) pin = value
                },
                label = { Text(if (arabic) "رقم سري جديد" else "New PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { value ->
                    if (value.length <= PinLock.MAX_DIGITS && value.all { it.isDigit() }) confirm = value
                },
                label = { Text(if (arabic) "اكتبيه تاني" else "Type it again") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LumiPrimaryButton(
                text = if (arabic) "شغّلي القفل" else "Turn the lock on",
                onClick = { onEnable(pin, confirm) },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    if (value.length <= PinLock.MAX_DIGITS && value.all { it.isDigit() }) pin = value
                },
                label = {
                    Text(if (arabic) "الرقم السري لشيل القفل" else "PIN to remove the lock")
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LumiPrimaryButton(
                text = if (arabic) "اقفلي التطبيق دلوقتي" else "Lock it now",
                // Locking now means the next thing she opens asks for the PIN again.
                onClick = { pin = ""; onLockNow() },
                modifier = Modifier.fillMaxWidth()
            )
            LumiTextButton(
                text = if (arabic) "شيل القفل خالص" else "Remove the lock entirely",
                onClick = { onDisable(pin) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.note.takeIf { it != LockSetupNote.NONE }?.let { current ->
            Text(
                text = when (current) {
                    LockSetupNote.PIN_TOO_SHORT ->
                        if (arabic) "الرقم من ٤ لـ ٨ أرقام." else "The PIN is 4 to 8 digits."
                    LockSetupNote.PIN_MISMATCH ->
                        if (arabic) "الرقمين مش زي بعض." else "The two PINs are not the same."
                    LockSetupNote.WRONG_PIN ->
                        if (arabic) "الرقم مش صح، فالقفل فضل زي ما هو." else "That PIN is not right, so the lock stayed on."
                    LockSetupNote.TURNED_ON ->
                        if (arabic) "القفل اتشغّل." else "The lock is on."
                    LockSetupNote.TURNED_OFF ->
                        if (arabic) "القفل اتشال، وكل حاجة زي ما هي." else "The lock is off, and everything is still here."
                    LockSetupNote.NONE -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The way out of a forgotten PIN, in her words: it removes the lock and keeps every record.
 * Separate from the lock screen so it can be rendered on its own and checked with the eye.
 */
@Composable
fun ForgotPinDialog(
    language: Language,
    deviceCredentialAvailable: Boolean = true,
    accountAvailable: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val arabic = language == Language.ARABIC
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (arabic) "نفتح القفل ونشيل الرقم؟" else "Open the lock and remove the PIN?") },
        text = {
            Column {
                Text(
                    if (arabic) {
                        "قبل ما نشيل القفل، التليفون نفسه هيسألك إنه إنتي (البصمة أو رقم التليفون). " +
                            "بعدها القفل يتشال والمفكرة والذكريات يتفتحوا، وكل حاجة زي ما هي."
                    } else {
                        "Before the lock comes off, your phone will ask you to confirm it is you " +
                            "(your fingerprint or the phone's own PIN). Then the lock comes off and the " +
                            "journal and memories open, with everything still there."
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) {
                        "قفل لومي ده قفل خصوصية، مش تشفير: بيمنع اللي ماسك تليفونك من إنه يتصفح، " +
                            "بس اللي يعرف رقم التليفون بيفتح."
                    } else {
                        "Lumi's lock is a privacy screen, not encryption: it stops someone holding your " +
                            "phone from browsing, but anyone who knows your phone's own PIN can open it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!deviceCredentialAvailable && accountAvailable) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) {
                            "تليفونك مفيهوش رقم أو بصمة، فالسؤال الجاي هو حسابك: هنسألك باسورد الحساب."
                        } else {
                            "Your phone has no PIN or fingerprint, so the next question is your account: " +
                                "we will ask for your account password."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!deviceCredentialAvailable && !accountAvailable) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) {
                            "تليفونك مفيهوش رقم أو بصمة، ومفيش حساب على لومي، فمفيش حاجة نسألها. " +
                                "القفل هنا مش بيتقفل بيه على حاجة: اللي ماسك التليفون يفتحه. " +
                                "حطي رقم للتليفون أو اعملي حساب لو عايزاه يحمي حاجة."
                        } else {
                            "Your phone has no PIN or fingerprint and there is no Lumi account, so there " +
                                "is nothing to ask. On this phone the lock cannot be enforced: anyone " +
                                "holding it can open Lumi. Set a screen lock or make an account if you " +
                                "want it to protect anything."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(if (arabic) "شيل القفل" else "Remove the lock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (arabic) "لأ" else "No") }
        }
    )
}

/**
 * The account is the proof when the phone has no screen lock.
 *
 * It asks for the password rather than a code, because a code would arrive on the phone the person
 * holding it is already holding.
 */
@Composable
fun AccountConfirmDialog(
    language: Language,
    email: String,
    waitSecondsLeft: Int = 0,
    offline: Boolean = false,
    onConfirm: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val arabic = language == Language.ARABIC
    var password by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (arabic) "باسورد الحساب" else "Your account password") },
        text = {
            Column {
                Text(
                    if (arabic) {
                        "قبل ما نشيل القفل، دخّلي باسورد الحساب ($email) عشان نتأكد إنه إنتي."
                    } else {
                        "Before the lock comes off, enter the password for $email so we know it is you."
                    }
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; wrong = false },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (offline) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) {
                            "مش قادرين نوصل للحساب دلوقتي. محتاجة نت عشان نتأكد إنه إنتي."
                        } else {
                            "We cannot reach the account right now. This needs a connection to check it is you."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (waitSecondsLeft > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "استني $waitSecondsLeft ثانية وجرّبي تاني." else "Wait $waitSecondsLeft seconds and try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (wrong) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "الباسورد مش صح. جرّبي تاني." else "That password is not right. Try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (password.isNotBlank()) onConfirm(password) { wrong = true } }) {
                Text(if (arabic) "أكدي" else "Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (arabic) "لأ" else "No") }
        }
    )
}

/** Render entry point: the forgot-PIN dialog on its own. */
@Composable
fun ForgotPinPreview(language: Language) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ForgotPinDialog(language = language, onConfirm = {}, onDismiss = {})
    }
}
