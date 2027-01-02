package com.lumi.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.auth.LumiPolicy
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.model.Language
import com.lumi.domain.privacy.DataControl
import com.lumi.domain.privacy.ExportLabels
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** What the screen says happened after a button was pressed, so nothing is silent. */
enum class PrivacyNote { EXPORTED, EXPORT_FAILED, WIPED, WIPE_FAILED }

data class PrivacyState(
    val language: Language = Language.ENGLISH,
    val periods: Int = 0,
    val checkIns: Int = 0,
    val journal: List<JournalEntry> = emptyList(),
    val aiEnabled: Boolean = false,
    val backupEnabled: Boolean = true,
    val signedIn: Boolean = false,
    val note: PrivacyNote? = null,
    /** The lock is on and has not been opened, so the export has to ask for the PIN first. */
    val locked: Boolean = false
)

@HiltViewModel
class PrivacyViewModel @Inject constructor(
    private val dataControl: DataControl,
    private val preferencesRepository: PreferencesRepository,
    private val journalRepository: JournalRepository,
    authRepository: AuthRepository,
    private val lockSession: com.lumi.features.home.AppLockSession
) : ViewModel() {

    private val note = MutableStateFlow<PrivacyNote?>(null)

    private val base = combine(
        dataControl.observeSummary(),
        journalRepository.observeAll(),
        preferencesRepository.observe(),
        authRepository.currentUser
    ) { summary, journal, prefs, user ->
        PrivacyState(
            language = prefs.language,
            periods = summary.periods,
            checkIns = summary.checkIns,
            journal = journal,
            aiEnabled = prefs.aiRepliesEnabled,
            backupEnabled = prefs.backupEnabled,
            signedIn = user != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacyState())

    val state: StateFlow<PrivacyState> = combine(base, note, preferencesRepository.observeAppLock(), lockSession.unlocked) { state, current, lock, unlocked ->
        state.copy(note = current, locked = !com.lumi.domain.lock.AppLockRules.exportAllowed(lock, unlocked))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacyState())

    /**
     * The export puts her whole record in a file, so it is behind the lock with the journal.
     * This checks the PIN and opens the lock; it never runs the export itself.
     */
    fun tryPin(pin: String, onWrong: () -> Unit, onOpened: () -> Unit) {
        viewModelScope.launch {
            if (preferencesRepository.verifyAppLockPin(pin)) {
                lockSession.open()
                onOpened()
            } else {
                onWrong()
            }
        }
    }

    fun setAi(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAiRepliesEnabled(enabled)
    }

    fun setBackup(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBackupEnabled(enabled)
    }

    fun deleteEntry(id: Long) = viewModelScope.launch {
        journalRepository.delete(id)
    }

    /** The file's words, built from the real records. Null means it could not be built. */
    suspend fun buildExport(labels: ExportLabels): String? =
        runCatching { dataControl.export(labels) }.getOrNull()

    fun reportExport(worked: Boolean) {
        note.value = if (worked) PrivacyNote.EXPORTED else PrivacyNote.EXPORT_FAILED
    }

    fun deleteAllLocalData() = viewModelScope.launch {
        note.value = runCatching { dataControl.deleteLocalData() }
            .fold(
                onSuccess = { PrivacyNote.WIPED },
                onFailure = { PrivacyNote.WIPE_FAILED }
            )
    }
}

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    viewModel: PrivacyViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalLumiStrings.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var askingForPin by remember { mutableStateOf(false) }

    val runExport: () -> Unit = {
        scope.launch {
            val text = viewModel.buildExport(
                ExportLabels(
                    language = state.language,
                    mood = strings::moodName,
                    symptom = strings::symptomName
                )
            )
            val shared = text != null && shareExport(context, text)
            viewModel.reportExport(shared)
        }
    }

    PrivacyBody(
        state = state,
        onBack = onBack,
        onAi = viewModel::setAi,
        onBackup = viewModel::setBackup,
        onDeleteEntry = viewModel::deleteEntry,
        onExport = {
            // Behind the lock: the file carries her whole record, so it asks for the PIN first.
            if (state.locked) askingForPin = true else runExport()
        },
        onWipe = viewModel::deleteAllLocalData,
        onOpenPolicy = {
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

    if (askingForPin) {
        ExportLockDialog(
            language = state.language,
            onDismiss = { askingForPin = false },
            onTryPin = { pin, onWrong ->
                viewModel.tryPin(pin, onWrong) {
                    askingForPin = false
                    runExport()
                }
            }
        )
    }
}

/** Renders the screen from a fixed state, for screenshots and previews. */
@Composable
fun PrivacyPreview(state: PrivacyState = PrivacyState()) {
    PrivacyBody(
        state = state,
        onBack = {},
        onAi = {},
        onBackup = {},
        onDeleteEntry = {},
        onExport = {},
        onWipe = {},
        onOpenPolicy = {}
    )
}

@Composable
private fun PrivacyBody(
    state: PrivacyState,
    onBack: () -> Unit,
    onAi: (Boolean) -> Unit,
    onBackup: (Boolean) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onExport: () -> Unit,
    onWipe: () -> Unit,
    onOpenPolicy: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val arabic = state.language == com.lumi.domain.model.Language.ARABIC
    // Nothing destructive happens on one tap.
    var deletingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var confirmingWipe by remember { mutableStateOf(false) }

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
                text = strings.privacyTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))

        // What is on the phone, counted, not claimed.
        LumiCard {
            Column {
                Text(strings.privacyLocalTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyLocalBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.privacyOnPhone(state.periods, state.checkIns, state.journal.size),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        // A promise she can check, row by row, instead of a sentence she has to trust. Every row
        // here is the same fact the code enforces: the journal and her own words never leave the
        // phone, and the account copy is periods, check-ins and settings only.
        LumiCard {
            Column {
                Text(
                    text = if (arabic) "إيه اللي بيروح فين" else "What goes where",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    listOf(
                        if (arabic) "التليفون" else "Phone",
                        if (arabic) "الحساب" else "Account",
                        if (arabic) "التصدير" else "Export"
                    ).forEach { header ->
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.width(64.dp)
                        )
                    }
                }
                PrivacyRow(
                    label = if (arabic) "الدورة" else "Periods",
                    onPhone = true, inAccount = true, inExport = true, arabic = arabic
                )
                PrivacyRow(
                    label = if (arabic) "التسجيلات اليومية" else "Check-ins",
                    onPhone = true, inAccount = true, inExport = true, arabic = arabic
                )
                PrivacyRow(
                    label = if (arabic) "الجورنال وملاحظاتك" else "Journal + notes",
                    onPhone = true, inAccount = false, inExport = false, arabic = arabic
                )
                PrivacyRow(
                    label = if (arabic) "الذكريات" else "Memories",
                    onPhone = true, inAccount = false, inExport = false, arabic = arabic
                )
                PrivacyRow(
                    label = if (arabic) "الإعدادات" else "Settings",
                    onPhone = true, inAccount = true, inExport = true, arabic = arabic
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(strings.privacyAccountTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyAccountBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.privacyAiTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.privacyAiBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = state.aiEnabled, onCheckedChange = onAi)
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.privacyBackupTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.signedIn) strings.privacyBackupBody else strings.privacyBackupNoAccount,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = state.signedIn && state.backupEnabled,
                    onCheckedChange = onBackup,
                    enabled = state.signedIn
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(strings.privacyExportTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyExportBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LumiPrimaryButton(
                    text = strings.privacyExportAction,
                    onClick = onExport,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(strings.privacyJournalTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyJournalBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                if (state.journal.isEmpty()) {
                    Text(
                        text = strings.privacyJournalEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.journal.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title.ifBlank { entry.body.take(40) },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = shortDate(entry.createdAtMillis, state.language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { deletingEntry = entry }) {
                                Text(
                                    text = strings.privacyDeleteEntry,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column {
                Text(
                    text = strings.privacyWipeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyWipeBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LumiPrimaryButton(
                    text = strings.privacyWipeAction,
                    onClick = { confirmingWipe = true },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            }
        }

        state.note?.let { note ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = when (note) {
                    PrivacyNote.EXPORTED -> strings.privacyExportDone
                    PrivacyNote.EXPORT_FAILED -> strings.privacyExportFailed
                    PrivacyNote.WIPED -> strings.privacyWipeDone
                    PrivacyNote.WIPE_FAILED -> strings.privacyWipeFailed
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (note == PrivacyNote.EXPORTED || note == PrivacyNote.WIPED) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }

        Spacer(Modifier.height(16.dp))
        LumiTextButton(text = strings.authPrivacyLink, onClick = onOpenPolicy)
        Spacer(Modifier.height(24.dp))
    }

    deletingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deletingEntry = null },
            title = { Text(strings.privacyDeleteEntryTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(strings.privacyDeleteEntryBody, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingEntry = null
                        onDeleteEntry(entry.id)
                    }
                ) {
                    Text(strings.privacyDeleteEntry, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEntry = null }) {
                    Text(strings.periodCancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (confirmingWipe) {
        AlertDialog(
            onDismissRequest = { confirmingWipe = false },
            title = { Text(strings.privacyWipeDialogTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(strings.privacyWipeDialogBody, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmingWipe = false
                        onWipe()
                    }
                ) {
                    Text(strings.privacyWipeConfirm, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingWipe = false }) {
                    Text(strings.periodCancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

private fun shortDate(millis: Long, language: Language): String {
    val locale = if (language == Language.ARABIC) Locale("ar", "EG") else Locale.ENGLISH
    return DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

/**
 * Writes the export into the app's own cache and opens the share sheet, so the file can be kept
 * or sent. Returns false when the file could not be written or nothing can open it.
 */
private fun shareExport(context: android.content.Context, text: String): Boolean = runCatching {
    val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
    val day = DateTimeFormatter.ofPattern("yyyy-MM-dd").format(java.time.LocalDate.now())
    val file = java.io.File(dir, "lumi-records-$day.txt")
    file.writeText(text, Charsets.UTF_8)
    val uri = androidx.core.content.FileProvider.getUriForFile(
        context,
        context.packageName + ".files",
        file
    )
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        putExtra(android.content.Intent.EXTRA_SUBJECT, file.name)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        android.content.Intent.createChooser(send, file.name).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
    true
}.getOrDefault(false)

/** One line of the what-goes-where table: yes or no, never a maybe. */
@Composable
private fun PrivacyRow(
    label: String,
    onPhone: Boolean,
    inAccount: Boolean,
    inExport: Boolean,
    arabic: Boolean
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        listOf(onPhone, inAccount, inExport).forEach { present ->
            Text(
                text = if (present) "✓" else "—",
                style = MaterialTheme.typography.bodySmall,
                color = if (present) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.width(64.dp)
            )
        }
    }
}

/**
 * The PIN prompt in front of the export, as a dialog rather than a whole screen: she was already
 * on the privacy page, and being thrown to another screen to prove it is her would lose her place.
 */
@Composable
fun ExportLockDialog(
    language: Language,
    onDismiss: () -> Unit,
    onTryPin: (String, () -> Unit) -> Unit
) {
    val arabic = language == Language.ARABIC
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (arabic) "التصدير مقفول" else "The export is locked") },
        text = {
            Column {
                Text(
                    if (arabic) {
                        "الملف فيه سجلاتك كلها، فمحتاج الرقم السري الأول."
                    } else {
                        "The file holds your whole record, so it needs your PIN first."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        if (value.length <= com.lumi.domain.lock.PinLock.MAX_DIGITS && value.all { it.isDigit() }) {
                            pin = value
                            wrong = false
                        }
                    },
                    label = { Text(if (arabic) "الرقم السري" else "PIN") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    singleLine = true
                )
                if (wrong) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (arabic) "الرقم مش صح." else "That PIN is not right.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onTryPin(pin) { wrong = true; pin = "" } }
            ) { Text(if (arabic) "افتحي" else "Open") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text(if (arabic) "لأ" else "No") }
        }
    )
}
