package com.lumi.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.app.navigation.MainScaffold
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.features.onboarding.OnboardingScreen

@Composable
fun LumiApp(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LumiTheme(language = state.language) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (state.loading) {
                Box(modifier = Modifier.fillMaxSize())
            } else if (!state.onboardingComplete) {
                OnboardingScreen(onFinished = {})
            } else {
                MainScaffold()
            }
        }
    }
}
