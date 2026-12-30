package com.lumi.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.lumi.domain.model.Language
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AppState(
    val loading: Boolean = true,
    val language: Language = Language.ENGLISH,
    val onboardingComplete: Boolean = false,
    val signedIn: Boolean = false,
    val displayName: String? = null,
    val lastTab: String? = null
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository
) : ViewModel() {

    fun onTabSelected(route: String) {
        viewModelScope.launch { preferencesRepository.setLastTab(route) }
    }

    val state: StateFlow<AppState> = combine(
        preferencesRepository.observe(),
        authRepository.currentUser
    ) { prefs, user ->
        val override = com.lumi.core.common.screenshot.ScreenshotOverrides
        AppState(
            loading = false,
            language = override.language ?: prefs.language,
            onboardingComplete = override.onboardingComplete ?: prefs.onboardingComplete,
            signedIn = override.onboardingComplete != null || user != null,
            displayName = user?.displayName,
            lastTab = prefs.lastTab
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())
}
