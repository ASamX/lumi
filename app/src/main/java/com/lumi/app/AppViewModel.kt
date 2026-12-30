package com.lumi.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.model.Language
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AppState(
    val loading: Boolean = true,
    val language: Language = Language.ENGLISH,
    val onboardingComplete: Boolean = false
)

@HiltViewModel
class AppViewModel @Inject constructor(
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<AppState> = preferencesRepository.observe()
        .map { prefs ->
            val override = com.lumi.core.common.screenshot.ScreenshotOverrides
            AppState(
                loading = false,
                language = override.language ?: prefs.language,
                onboardingComplete = override.onboardingComplete ?: prefs.onboardingComplete
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())
}
