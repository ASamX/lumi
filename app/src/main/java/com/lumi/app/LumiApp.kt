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
import com.lumi.features.onboarding.VerifyEmailScreen

@Composable
fun LumiApp(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(state.signedIn, state.emailVerified, state.onboardingComplete) {
        // Signed in and confirmed is enough. Waiting for onboarding to be complete meant the one
        // phone that needs the restore, a new one with no answers on it, never asked for it: the
        // account's answers stayed on the server and she was asked every question again.
        if (state.signedIn && state.emailVerified) {
            viewModel.restoreFromAccount()
        }
    }

    // Light unless she chose otherwise: the blueprint's default.
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkTheme = when (state.theme) {
        com.lumi.domain.model.ThemeChoice.DARK -> true
        com.lumi.domain.model.ThemeChoice.SYSTEM -> systemDark
        else -> false
    }

    LumiTheme(language = state.language, darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (state.loading) {
                LumiSplash()
            } else if (!state.signedIn) {
                SignInScreen()
            } else if (state.needsEmailConfirmation) {
                VerifyEmailScreen(email = state.email.orEmpty())
            } else if (!state.onboardingComplete) {
                OnboardingScreen(onFinished = {})
            } else {
                MainScaffold(
                    // If the last run died before it settled, open on Home rather than back on
                    // the tab that killed it: an app she cannot open is worse than a lost tab.
                    startRoute = com.lumi.core.common.screenshot.ScreenshotOverrides.startTab
                        ?: com.lumi.app.navigation.LaunchRoute.start(
                            lastTab = state.lastTab,
                            crashedLastLaunch = state.crashedLastLaunch,
                            knownTabs = com.lumi.app.navigation.knownTabs()
                        ),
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
