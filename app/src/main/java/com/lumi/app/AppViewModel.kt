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
    val language: Language = com.lumi.core.common.AppLanguage.current,
    val onboardingComplete: Boolean = false,
    val signedIn: Boolean = false,
    val displayName: String? = null,
    val lastTab: String? = null,
    /** The previous run died before it settled, so this launch goes somewhere known-good. */
    val crashedLastLaunch: Boolean = false,
    val email: String? = null,
    val emailVerified: Boolean = true,
    val theme: com.lumi.domain.model.ThemeChoice = com.lumi.domain.model.ThemeChoice.LIGHT
) {
    /**
     * An account whose email is not confirmed does not get into the app. It was asked for as
     * part of accounts, and a half-made account holding her cycle data is the wrong trade.
     */
    val needsEmailConfirmation: Boolean get() = signedIn && !emailVerified
}

@HiltViewModel
class AppViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
    private val cloudRestore: com.lumi.data.sync.CloudRestore
) : ViewModel() {

    /**
     * Bring this account's records onto a phone that has none. Offline or signed out this
     * does nothing, and the app runs on what is already here.
     */
    fun restoreFromAccount() {
        viewModelScope.launch { cloudRestore.restoreIfLocalEmpty() }
    }

    fun onTabSelected(route: String) {
        viewModelScope.launch { preferencesRepository.setLastTab(route) }
    }

    // Read once per process. It used to run inside the state transform, which meant two file
    // reads every time a preference or the signed-in user changed, on the main dispatcher.
    private val crashedLastLaunch: Boolean by lazy { com.lumi.app.CrashLog.previousLaunchCrashed(context) }

    val state: StateFlow<AppState> = combine(
        preferencesRepository.observe(),
        authRepository.currentUser
    ) { prefs, user ->
        // Keep the launch-time value current, so a screen created later in the session seeds from
        // the language she is actually in rather than from the one the app started with.
        com.lumi.core.common.AppLanguage.current = prefs.language
        val override = com.lumi.core.common.screenshot.ScreenshotOverrides
        AppState(
            loading = false,
            language = override.language ?: prefs.language,
            onboardingComplete = override.onboardingComplete ?: prefs.onboardingComplete,
            signedIn = override.onboardingComplete != null || user != null,
            displayName = user?.displayName,
            lastTab = prefs.lastTab,
            crashedLastLaunch = crashedLastLaunch,
            email = user?.email,
            emailVerified = user?.emailVerified ?: true,
            theme = prefs.theme
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())
}
