package com.lumi.features.care

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The breathing exercise's sound choice, kept where it survives the screen.
 *
 * It is a preference, not screen state: she sets it once, and it is still what she chose the next
 * time she opens the exercise, after the app is closed, and after the phone restarts.
 */
@HiltViewModel
class BreathingSettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val soundOn: StateFlow<Boolean> = preferencesRepository.observe()
        .map { it.breathingSound }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setSound(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBreathingSound(enabled) }
    }
}
