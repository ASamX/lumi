package com.lumi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.app.navigation.MainScaffold
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.LumiState
import com.lumi.features.onboarding.OnboardingScreen
import com.lumi.features.onboarding.SignInScreen

@Composable
fun LumiApp(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LumiTheme(language = state.language) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (state.loading) {
                LumiSplash()
            } else if (!state.signedIn) {
                SignInScreen()
            } else if (!state.onboardingComplete) {
                OnboardingScreen(onFinished = {})
            } else {
                MainScaffold(
                    startRoute = com.lumi.core.common.screenshot.ScreenshotOverrides.startTab
                        ?: state.lastTab,
                    onTabSelected = viewModel::onTabSelected
                )
            }
        }
    }
}

@Composable
fun LumiSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LumiRobot(state = LumiState.IDLE, size = 190.dp)
            Text(
                text = "Lumi",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(top = 12.dp)
            )
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(top = 24.dp)
                    .height(22.dp),
                strokeWidth = 2.dp
            )
        }
    }
}
