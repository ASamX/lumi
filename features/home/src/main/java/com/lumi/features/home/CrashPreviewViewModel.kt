package com.lumi.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.diagnostics.CrashRedactor
import com.lumi.domain.diagnostics.CrashStore
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CrashPreviewState(
    val language: Language = Language.ENGLISH,
    /** Already redacted: this is the same text the share sheet will carry. */
    val crashText: String = ""
)

/**
 * The crash file as she will see it.
 *
 * It is read once, redacted before it reaches the screen, and cleared only when she asks. A crash
 * while this screen is open cannot loop: nothing here touches the file while drawing, and the
 * next launch reads a file that is already redacted text on disk.
 */
@HiltViewModel
class CrashPreviewViewModel @Inject constructor(
    private val crashStore: CrashStore,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val cleared = MutableStateFlow(false)

    val state: StateFlow<CrashPreviewState> = combine(preferencesRepository.observe(), cleared) { preferences, isCleared ->
        CrashPreviewState(
            language = preferences.language,
            crashText = if (isCleared) "" else CrashRedactor.redact(crashStore.lastTrace().orEmpty())
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CrashPreviewState())

    fun delete() {
        cleared.value = true
        viewModelScope.launch { crashStore.clear() }
    }
}
