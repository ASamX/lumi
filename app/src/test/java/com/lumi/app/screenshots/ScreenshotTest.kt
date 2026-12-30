package com.lumi.app.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.EstimateConfidence
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.NourishKind
import com.lumi.features.care.CareScreen
import com.lumi.features.cycle.CycleScreen
import com.lumi.features.home.HomePreview
import com.lumi.features.home.HomeUiState
import com.lumi.features.home.HomeViewModel
import com.lumi.features.lumi.LumiScreen
import com.lumi.features.nourish.NourishScreen
import com.lumi.features.onboarding.OnboardingPreview
import com.lumi.features.onboarding.OnboardingState
import com.lumi.features.onboarding.SignInPreview
import com.lumi.features.onboarding.SignInState
import com.lumi.app.LumiSplash
import com.lumi.app.navigation.LumiNavigationBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Renders the app's screens on the JVM (Robolectric native graphics + Roborazzi), so the
 * reviewers get real pixels from a green build without an emulator.
 *
 * Run with: ./gradlew :app:testDebugUnitTest
 * Images land in app/build/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today: LocalDate = LocalDate.of(2026, 12, 30)

    private fun estimate(
        next: LocalDate? = null,
        days: Long? = null,
        phase: CyclePhase = CyclePhase.UNKNOWN,
        pms: LocalDate? = null,
        confidence: EstimateConfidence = EstimateConfidence.NONE,
        cycleLength: Int? = null,
        cyclesUsed: Int = 0,
        isLate: Boolean = false,
        onPeriodDay: Boolean = false
    ) = CycleEstimate(
        nextPeriodStart = next,
        daysUntilNext = days,
        phase = phase,
        pmsWindowStart = pms,
        confidence = confidence,
        cycleLengthUsed = cycleLength,
        lastPeriodStart = today.minusDays(14),
        isLate = isLate,
        cyclesUsed = cyclesUsed,
        onRecordedPeriodDay = onPeriodDay
    )

    private fun home(
        language: Language = Language.ENGLISH,
        estimate: CycleEstimate = estimate(),
        mood: Mood? = null,
        lumiState: LumiState = LumiState.IDLE,
        partOfDay: Int = 1,
        name: String? = "Nour",
        suggestion: NourishItem? = null
    ) = HomeUiState(
        loading = false,
        language = language,
        estimate = estimate,
        suggestion = suggestion,
        todayMood = mood,
        lumiState = lumiState,
        partOfDay = partOfDay,
        userName = name,
        today = today
    )

    private val sampleSuggestion = NourishItem(
        id = "water",
        kind = NourishKind.DRINK,
        nameEn = "Water",
        nameAr = "ماء",
        whyEn = "Steady hydration eases cramps and headaches.",
        whyAr = "شرب الماء بانتظام يخفف التقلصات والصداع.",
        quantityEn = "A glass every couple of hours",
        quantityAr = "كوب كل ساعتين",
        tags = listOf("hydration")
    )

    /** Renders one screen after another in a single test, capturing a PNG for each. */
    private fun captureAll(shots: List<Pair<String, @Composable () -> Unit>>) {
        var current by mutableStateOf<@Composable () -> Unit>({})
        compose.setContent {
            current()
        }
        shots.forEach { (name, content) ->
            compose.runOnIdle { current = content }
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        }
    }

    private fun screen(language: Language = Language.ENGLISH, content: @Composable () -> Unit): @Composable () -> Unit = {
        LumiTheme(language = language) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                content()
            }
        }
    }

    @Test
    fun onboarding() {
        val english = OnboardingState(step = 0, language = Language.ENGLISH)
        val arabic = OnboardingState(step = 0, language = Language.ARABIC)
        val cycleStep = OnboardingState(
            step = 1,
            language = Language.ENGLISH,
            lastPeriodStart = today.minusDays(14),
            cycleLength = 29,
            periodLength = 5
        )
        val cycleStepArabic = cycleStep.copy(language = Language.ARABIC)
        val library = listOf(
            NourishItem("water", NourishKind.DRINK, "Water", "ماء", "Steady hydration eases cramps.", "الماء يخفف التقلصات.", "A glass every couple of hours", "كوب كل ساعتين", listOf("hydration")),
            NourishItem("ginger-tea", NourishKind.DRINK, "Ginger tea", "شاي زنجبيل", "Warms the belly and settles nausea.", "يدفّي البطن ويهدّي الغثيان.", "One cup, warm", "كوب دافئ", listOf("nausea")),
            NourishItem("dates", NourishKind.FOOD, "Dates", "تمر", "Iron and natural sugar for low days.", "حديد وسكر طبيعي لأيام التعب.", "Two or three", "اتنين أو تلاتة", listOf("iron")),
            NourishItem("lentils", NourishKind.FOOD, "Lentils", "عدس", "Iron and protein in one bowl.", "حديد وبروتين في طبق واحد.", "A small bowl", "طبق صغير", listOf("iron")),
            NourishItem("coffee", NourishKind.DRINK, "Coffee", "قهوة", "Fine for some, harsh for others.", "مناسبة للبعض ومزعجة للبعض.", "One cup", "كوب واحد", listOf("caffeine"))
        )
        val prefsStep = OnboardingState(
            step = 2,
            language = Language.ENGLISH,
            library = library,
            favourites = setOf("water", "ginger-tea", "dates"),
            dislikes = setOf("coffee"),
            dietary = setOf("vegetarian")
        )
        val personalityStep = OnboardingState(
            step = 3,
            language = Language.ENGLISH,
            personality = com.lumi.domain.model.LumiPersonality.GENTLE
        )
        captureAll(
            listOf(
                "01-welcome-en" to screen { OnboardingPreview(english) },
                "02-welcome-ar" to screen(Language.ARABIC) { OnboardingPreview(arabic) },
                "03-cycle-step-en" to screen { OnboardingPreview(cycleStep) },
                "04-cycle-step-ar" to screen(Language.ARABIC) { OnboardingPreview(cycleStepArabic) },
                "05-preferences-en" to screen { OnboardingPreview(prefsStep) },
                "06-personality-en" to screen { OnboardingPreview(personalityStep) }
            )
        )
    }

    @Test
    fun homeScenarios() {
        val firstRun = home()
        val withEstimate = home(
            estimate = estimate(
                next = today.plusDays(5),
                days = 5,
                phase = CyclePhase.LUTEAL,
                confidence = EstimateConfidence.BASED_ON_HISTORY,
                cycleLength = 29,
                cyclesUsed = 3
            ),
            mood = Mood.CALM,
            lumiState = LumiState.GREETING,
            suggestion = sampleSuggestion
        )
        val periodDay = home(
            estimate = estimate(
                next = today.plusDays(26),
                days = 26,
                phase = CyclePhase.MENSTRUAL,
                confidence = EstimateConfidence.BASED_ON_HISTORY,
                cycleLength = 29,
                cyclesUsed = 3,
                onPeriodDay = true
            ),
            mood = Mood.TIRED,
            lumiState = LumiState.COMFORTING,
            suggestion = sampleSuggestion
        )
        val pmsWindow = home(
            estimate = estimate(
                next = today.plusDays(2),
                days = 2,
                phase = CyclePhase.LUTEAL,
                pms = today.minusDays(3),
                confidence = EstimateConfidence.ROUGH,
                cycleLength = 29,
                cyclesUsed = 1
            ),
            mood = Mood.IRRITABLE,
            suggestion = sampleSuggestion
        )
        val arabicHome = home(
            language = Language.ARABIC,
            estimate = estimate(
                next = today.plusDays(5),
                days = 5,
                phase = CyclePhase.LUTEAL,
                confidence = EstimateConfidence.BASED_ON_HISTORY,
                cycleLength = 29,
                cyclesUsed = 3
            ),
            mood = Mood.CALM,
            name = "نور",
            suggestion = sampleSuggestion
        )
        captureAll(
            listOf(
                "07-home-first-run-en" to screen { TabShellShot("home") { HomePreview(firstRun) } },
                "08-home-estimate-en" to screen { TabShellShot("home") { HomePreview(withEstimate, HomeViewModel.Extra(lumiState = LumiState.GREETING)) } },
                "09-home-period-day-en" to screen { TabShellShot("home") { HomePreview(periodDay, HomeViewModel.Extra(lumiState = LumiState.COMFORTING)) } },
                "10-home-pms-en" to screen { TabShellShot("home") { HomePreview(pmsWindow) } },
                "11-home-estimate-ar" to screen(Language.ARABIC) { TabShellShot("home") { HomePreview(arabicHome) } }
            )
        )
    }

    @Test
    fun authScreens() {
        val createAccount = SignInState(creatingAccount = true)
        val signIn = SignInState(creatingAccount = false)
        val resetSent = SignInState(creatingAccount = false, message = "reset")
        val verifySent = SignInState(creatingAccount = true, message = "verify")
        captureAll(
            listOf(
                "20-splash" to screen { LumiSplash() },
                "21-create-account-en" to screen { SignInPreview(createAccount) },
                "22-create-account-consent-en" to screen { SignInPreview(createAccount, consentTicked = true) },
                "23-create-account-ar" to screen(Language.ARABIC) { SignInPreview(createAccount) },
                "24-sign-in-en" to screen { SignInPreview(signIn) },
                "25-forgot-password-en" to screen { SignInPreview(resetSent) },
                "26-verify-email-en" to screen { SignInPreview(verifySent) }
            )
        )
    }

    @Test
    fun tabsAndRobot() {
        val shellHome = home(
            estimate = estimate(
                next = today.plusDays(5),
                days = 5,
                phase = CyclePhase.LUTEAL,
                confidence = EstimateConfidence.BASED_ON_HISTORY,
                cycleLength = 29,
                cyclesUsed = 3
            ),
            mood = Mood.CALM,
            lumiState = LumiState.GREETING,
            suggestion = sampleSuggestion
        )
        captureAll(
            listOf(
                "12-cycle-tab-en" to screen { TabShellShot("cycle") { CycleScreen() } },
                "13-nourish-tab-en" to screen { TabShellShot("nourish") { NourishScreen() } },
                "14-care-tab-en" to screen { TabShellShot("care") { CareScreen() } },
                "15-lumi-tab-en" to screen { TabShellShot("lumi") { LumiScreen() } },
                "15b-home-tab-shell-en" to screen { TabShellShot("home") { HomePreview(shellHome) } },
                "16-robot-idle" to screen { RobotShot(LumiState.IDLE) },
                "17-robot-greeting" to screen { RobotShot(LumiState.GREETING) },
                "18-robot-thinking" to screen { RobotShot(LumiState.THINKING) },
                "19-robot-comforting" to screen { RobotShot(LumiState.COMFORTING) }
            )
        )
    }
}

@Composable
private fun RobotShot(state: LumiState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LumiRobot(state = state, size = 200.dp)
    }
}

@Composable
private fun TabShellShot(route: String, content: @Composable () -> Unit) {
    androidx.compose.material3.Scaffold(
        bottomBar = { LumiNavigationBar(currentRoute = route, onSelect = {}) }
    ) { padding ->
        Box(Modifier.padding(padding)) { content() }
    }
}
