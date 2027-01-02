package com.lumi.app.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.theme.LumiTheme
import com.lumi.domain.model.ChatMessage
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.EstimateConfidence
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.NourishKind
import com.lumi.features.care.CareScreen
import com.lumi.features.cycle.CycleCalendarPreview
import com.lumi.features.cycle.CycleInsightsPreview
import com.lumi.features.cycle.CycleScreen
import com.lumi.features.cycle.CycleUiState
import com.lumi.features.cycle.PeriodDetailsPreview
import com.lumi.features.cycle.PeriodDetailsUiState
import com.lumi.core.designsystem.component.LumiOverlayBubble
import com.lumi.features.home.CheckInPreview
import com.lumi.features.home.CheckInUiState
import com.lumi.features.home.HomeAccountSheetPreview
import com.lumi.features.home.HomePreview
import com.lumi.features.home.HomeUiState
import com.lumi.features.home.HomeViewModel
import com.lumi.features.lumi.LumiConversationPreview
import com.lumi.features.onboarding.VerifyEmailPreview
import com.lumi.features.onboarding.VerifyEmailState
import com.lumi.features.lumi.LumiHomePreview
import com.lumi.features.lumi.NotificationSettingsPreview
import com.lumi.features.lumi.LumiUiState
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
        suggestion: com.lumi.domain.model.Recipe? = null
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

    // The Home card shows a recipe now, from the same engine the shelves use, so the sample is a
    // real recipe rather than a tag-shaped stand-in.
    private val sampleSuggestion = com.lumi.data.nourish.NourishLibrary.recipes
        .first { it.id == "chamomile-tea" }

    /** Renders one screen after another in a single test, capturing a PNG for each. */
    private fun captureAll(shots: List<Pair<String, @Composable () -> Unit>>) {
        var current by mutableStateOf<@Composable () -> Unit>({})
        compose.setContent {
            current()
        }
        shots.forEach { (name, content) ->
            compose.runOnIdle { current = content }
            compose.waitForIdle()
            // Every screen is measured before it is captured: nothing may be laid out under the
            // tab bar, and nothing may hang below the window, unless it sits inside something
            // that scrolls. This is the check that would have caught the breathing rows and the
            // chat input the first time, on the screen that had them.
            assertNothingUnderTheTabBar(name)
            compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        }
    }

    /**
     * Walks the rendered tree and fails on anything drawn in the strip the tab bar occupies, or
     * below the window, unless a scrolling ancestor can bring it into view.
     */
    private fun assertNothingUnderTheTabBar(name: String) {
        val root = compose.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        val barNodes = compose.onAllNodesWithTag(
            com.lumi.app.navigation.TAB_BAR_TAG,
            useUnmergedTree = true
        ).fetchSemanticsNodes()
        val windowBottom = root.size.height.toFloat()
        val limit = minOf(barNodes.minOfOrNull { it.boundsInRoot.top } ?: Float.MAX_VALUE, windowBottom)
        val offenders = mutableListOf<String>()

        // The bar and everything inside it is allowed to be where it is. Its children are not
        // tagged themselves, so the whole subtree is collected by id.
        val barIds = mutableSetOf<Int>()
        fun collectBar(node: androidx.compose.ui.semantics.SemanticsNode) {
            barIds += node.id
            node.children.forEach { child -> collectBar(child) }
        }
        barNodes.forEach { collectBar(it) }

        // The frame around the screen is an ancestor of the bar: the Scaffold and the boxes that
        // hold both the content and the bar. Those are allowed to reach the window bottom; what
        // must not is content that the bar covers.
        fun holdsTheBar(node: androidx.compose.ui.semantics.SemanticsNode): Boolean =
            node.id in barIds || node.children.any { child -> holdsTheBar(child) }

        fun label(node: androidx.compose.ui.semantics.SemanticsNode): String {
            val texts = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
            return texts?.joinToString(" ") { annotated -> annotated.text }?.take(40) ?: "unnamed node"
        }

        fun visit(node: androidx.compose.ui.semantics.SemanticsNode, insideScroll: Boolean) {
            val scrolls = insideScroll ||
                node.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) != null ||
                node.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.ScrollToIndex) != null
            val inBar = node.id in barIds || holdsTheBar(node)
            val bounds = node.boundsInRoot
            if (!inBar && !scrolls && bounds.height > 0f && bounds.bottom > limit + 1f) {
                offenders += label(node) + " (bottom " + bounds.bottom.toInt() + " > " + limit.toInt() + ")"
            }
            node.children.forEach { child -> visit(child, scrolls) }
        }
        root.children.forEach { child -> visit(child, false) }

        org.junit.Assert.assertTrue(
            "$name: laid out under the tab bar or below the window: " + offenders.take(6),
            offenders.isEmpty()
        )
    }


    private fun screen(
        language: Language = Language.ENGLISH,
        dark: Boolean = false,
        content: @Composable () -> Unit
    ): @Composable () -> Unit = {
        LumiTheme(language = language, darkTheme = dark) {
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
            NourishItem("water", NourishKind.DRINK, "Water", "ماء", "Steady hydration eases cramps.", "الماء يخفف التقلصات.", "A glass every couple of hours", "كوب كل ساعتين"),
            NourishItem("ginger-tea", NourishKind.DRINK, "Ginger tea", "شاي زنجبيل", "Warms the belly and settles nausea.", "يدفّي البطن ويهدّي الغثيان.", "One cup, warm", "كوب دافئ"),
            NourishItem("dates", NourishKind.FOOD, "Dates", "تمر", "Iron and natural sugar for low days.", "حديد وسكر طبيعي لأيام التعب.", "Two or three", "اتنين أو تلاتة"),
            NourishItem("lentils", NourishKind.FOOD, "Lentils", "عدس", "Iron and protein in one bowl.", "حديد وبروتين في طبق واحد.", "A small bowl", "طبق صغير"),
            NourishItem("coffee", NourishKind.DRINK, "Coffee", "قهوة", "Fine for some, harsh for others.", "مناسبة للبعض ومزعجة للبعض.", "One cup", "كوب واحد")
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
                "26-verify-email-en" to screen { SignInPreview(verifySent) },
                "53-confirm-email-en" to screen { VerifyEmailPreview(email = "lumi@example.com") },
                "54-confirm-email-resent-en" to screen {
                    VerifyEmailPreview(state = VerifyEmailState(message = "sent"), email = "lumi@example.com")
                },
                "55-confirm-email-ar" to screen(Language.ARABIC) {
                    VerifyEmailPreview(state = VerifyEmailState(message = "sent"), email = "lumi@example.com")
                }
            )
        )
    }

    @Test
    fun nourishScreens() {
        val all = com.lumi.data.nourish.NourishLibrary.recipes
        val allowed = all.filter { com.lumi.domain.model.RecipeFilter.matches(it, setOf("nuts"), emptySet()) }
        val base = com.lumi.features.nourish.NourishUiState(
            language = Language.ENGLISH,
            allowed = allowed,
            visible = allowed,
            today = allowed.firstOrNull(),
            favourites = setOf(allowed.first().id),
            // The one-tap answer and the pantry chip are part of the screen, so the render shows
            // them rather than a state where they happen to be empty.
            easiest = allowed.minByOrNull { it.totalMinutes },
            hasPantry = true,
            canAvoidDisliked = true
        )
        captureAll(
            listOf(
                "59-nourish-home-en" to screen { com.lumi.features.nourish.NourishPreview(base) },
                "60-nourish-home-ar" to screen(Language.ARABIC) {
                    com.lumi.features.nourish.NourishPreview(base.copy(language = Language.ARABIC))
                },
                "61-nourish-quick-en" to screen {
                    com.lumi.features.nourish.NourishPreview(
                        base.copy(
                            filter = com.lumi.features.nourish.NourishFilter.QUICK,
                            visible = allowed.filter { it.totalMinutes in 1..15 }
                        )
                    )
                },
                // A card that is marked says why: one she said she does not like, and one that may
                // contain something, both drawn by the real card.
                "61b-nourish-flags-en" to screen {
                    val risky = allowed.filter { it.mayContain.isNotEmpty() }.take(2)
                    val liked = allowed.first { it.mayContain.isEmpty() }
                    com.lumi.features.nourish.NourishPreview(
                        base.copy(
                            visible = risky + liked,
                            today = risky.firstOrNull() ?: liked,
                            disliked = setOf(liked.id)
                        )
                    )
                },
                "61c-nourish-flags-ar" to screen(Language.ARABIC) {
                    val risky = allowed.filter { it.mayContain.isNotEmpty() }.take(2)
                    val liked = allowed.first { it.mayContain.isEmpty() }
                    com.lumi.features.nourish.NourishPreview(
                        base.copy(
                            language = Language.ARABIC,
                            visible = risky + liked,
                            today = risky.firstOrNull() ?: liked,
                            disliked = setOf(liked.id)
                        )
                    )
                }
            )
        )
    }

    @Test
    fun personalInsights() {
        val today = java.time.LocalDate.now()
        val observations = listOf(
            com.lumi.domain.insights.Observation(
                id = "symptom:CRAMPS",
                titleAr = "أكتر حاجة سجلتيها",
                titleEn = "What you logged most",
                bodyAr = "ظهر في ٦ يوم من اللي سجلتيه.",
                bodyEn = "It came up on 6 of the days you logged.",
                usedEntries = 12,
                usedDays = 6,
                from = today.minusDays(40),
                to = today.minusDays(1),
                evidence = com.lumi.domain.insights.Evidence.STRONG
            ),
            com.lumi.domain.insights.Observation(
                id = "sleep",
                titleAr = "نومك في المتوسط",
                titleEn = "Your sleep on average",
                bodyAr = "متوسط نومك ٢.٤ من ٥، في ٥ يوم جاوبتي فيهم.",
                bodyEn = "Your sleep averages 2.4 out of 5, across 5 days you answered.",
                usedEntries = 5,
                usedDays = 5,
                from = today.minusDays(20),
                to = today.minusDays(2),
                evidence = com.lumi.domain.insights.Evidence.SOME
            )
        )
        captureAll(
            listOf(
                "93-personal-insights-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.PersonalInsightsPreview(observations, Language.ARABIC)
                },
                "94-personal-insights-empty-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.PersonalInsightsPreview(emptyList(), Language.ENGLISH)
                }
            )
        )
    }

    @Test
    fun robotCustomization() {
        captureAll(
            listOf(
                "91-robot-look-ar" to screen(Language.ARABIC) {
                    com.lumi.features.lumi.RobotCustomizationPreview(
                        com.lumi.features.lumi.RobotLook(color = "teal", background = "lilac"),
                        Language.ARABIC
                    )
                },
                "92-robot-look-original-en" to screen(Language.ENGLISH) {
                    com.lumi.features.lumi.RobotCustomizationPreview(
                        com.lumi.features.lumi.RobotLook(),
                        Language.ENGLISH
                    )
                }
            )
        )
    }

    @Test
    fun robotAccessories() {
        captureAll(
            listOf(
                "99-robot-flower-ar" to screen(Language.ARABIC) {
                    com.lumi.features.lumi.RobotCustomizationPreview(
                        com.lumi.features.lumi.RobotLook(color = "teal", background = "lilac", accessory = "flower"),
                        Language.ARABIC
                    )
                },
                "100-robot-scarf-en" to screen(Language.ENGLISH) {
                    com.lumi.features.lumi.RobotCustomizationPreview(
                        com.lumi.features.lumi.RobotLook(color = "peach", background = "mint", accessory = "scarf"),
                        Language.ENGLISH
                    )
                }
            )
        )
    }

    @Test
    fun comfortKit() {
        val items = setOf(
            "comfort|كمادة دافية",
            "nutrition|شاي ينسون",
            "sleep|ضوء واطي",
            "emotional|مكالمة لحد قريب"
        )
        captureAll(
            listOf(
                "89-comfort-kit-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.ComfortKitPreview(items, Language.ARABIC)
                },
                "90-comfort-kit-empty-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.ComfortKitPreview(emptySet(), Language.ENGLISH)
                }
            )
        )
    }

    @Test
    fun journalScreens() {
        val now = System.currentTimeMillis()
        val day = 24L * 60L * 60L * 1000L
        val entries = listOf(
            com.lumi.domain.model.JournalEntry(
                id = 1,
                createdAtMillis = now - day,
                title = "يوم طويل",
                body = "الشغل كان كتير، وقعدت أشتكي لنفسي شوية وبعدين نمت.",
                mood = com.lumi.domain.model.Mood.TIRED,
                tags = listOf("شغل", "نوم"),
                privateNote = "مش عايزة حد يعرف"
            ),
            com.lumi.domain.model.JournalEntry(
                id = 2,
                createdAtMillis = now - 4 * day,
                title = "حاجة حلوة",
                body = "قعدت مع صحابي على القهوة، وضحكنا كتير.",
                mood = com.lumi.domain.model.Mood.BRIGHT,
                tags = listOf("صحاب")
            )
        )
        captureAll(
            listOf(
                "86-journal-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.JournalPreview(entries, Language.ARABIC)
                },
                "87-journal-empty-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.JournalPreview(emptyList(), Language.ENGLISH)
                },
                "88-journal-list-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.JournalPreview(entries, Language.ARABIC, showComposer = false)
                }
            )
        )
    }

    @Test
    fun breathingExercise() {
        captureAll(
            listOf(
                "84-breathing-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.BreathingPreview(Language.ARABIC)
                },
                "85-breathing-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.BreathingPreview(Language.ENGLISH)
                },
                // The same screen inside the real frame, tab bar included: the bar is what the last
                // row disappeared under, and a render without it cannot show that.
                "85b-breathing-tab-bar-en" to screen(Language.ENGLISH) {
                    TabShellShot("care") { com.lumi.features.care.BreathingPreview(Language.ENGLISH) }
                },
                "85c-breathing-tab-bar-ar" to screen(Language.ARABIC) {
                    TabShellShot("care") { com.lumi.features.care.BreathingPreview(Language.ARABIC) }
                }
            )
        )
    }

    @Test
    fun takeCareOfMe() {
        captureAll(
            listOf(
                "80-take-care-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.TakeCarePreview(Language.ARABIC)
                },
                "81-take-care-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.TakeCarePreview(Language.ENGLISH)
                }
            )
        )
    }

    @Test
    fun personalUnderstanding() {
        captureAll(
            listOf(
                "120-understanding-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.PersonalInsightsFullPreview(Language.ENGLISH)
                },
                "121-understanding-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.PersonalInsightsFullPreview(Language.ARABIC)
                }
            )
        )
    }

    @Test
    fun theFloatingBar() {
        // The notch on the first tab and on the last, in both directions and both themes, so the
        // endcap case and the colours can be checked where they are hardest.
        captureAll(
            listOf(
                "122-notch-first-en-light" to screen { TabShellShot("home") { HomePreview(home()) } },
                "123-notch-last-en-light" to screen { TabShellShot("lumi") { HomePreview(home()) } },
                "124-notch-first-ar-light" to screen(Language.ARABIC) {
                    TabShellShot("home") { HomePreview(home(Language.ARABIC)) }
                },
                "125-notch-last-ar-light" to screen(Language.ARABIC) {
                    TabShellShot("lumi") { HomePreview(home(Language.ARABIC)) }
                },
                "126-notch-first-en-dark" to screen(dark = true) {
                    TabShellShot("home") { HomePreview(home()) }
                },
                "127-notch-last-en-dark" to screen(dark = true) {
                    TabShellShot("lumi") { HomePreview(home()) }
                },
                "128-notch-first-ar-dark" to screen(Language.ARABIC, dark = true) {
                    TabShellShot("home") { HomePreview(home(Language.ARABIC)) }
                },
                "129-notch-last-ar-dark" to screen(Language.ARABIC, dark = true) {
                    TabShellShot("lumi") { HomePreview(home(Language.ARABIC)) }
                },
                "132-bar-320dp-en" to screen {
                    androidx.compose.foundation.layout.Box(Modifier.width(320.dp)) {
                        TabShellShot("lumi") { HomePreview(home()) }
                    }
                },
                "133-bar-large-text-ar" to screen(Language.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalDensity provides
                            androidx.compose.ui.unit.Density(2f, 1.3f)
                    ) {
                        TabShellShot("care") { com.lumi.features.care.CareBody(Language.ARABIC) }
                    }
                },
                // The two glyphs that were redrawn, on the tab that shows them, in both themes.
                "134-bar-nourish-en-light" to screen { TabShellShot("nourish") { HomePreview(home()) } },
                "135-bar-nourish-en-dark" to screen(dark = true) {
                    TabShellShot("nourish") { HomePreview(home()) }
                },
                "136-bar-care-en-light" to screen { TabShellShot("care") { HomePreview(home()) } },
                "137-bar-care-en-dark" to screen(dark = true) {
                    TabShellShot("care") { HomePreview(home()) }
                },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "138-bar-sel-home-en-light" to screen { TabShellShot("home") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "139-bar-sel-home-en-dark" to screen(dark = true) { TabShellShot("home") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "140-bar-sel-cycle-en-light" to screen { TabShellShot("cycle") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "141-bar-sel-cycle-en-dark" to screen(dark = true) { TabShellShot("cycle") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "142-bar-sel-nourish-en-light" to screen { TabShellShot("nourish") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "143-bar-sel-nourish-en-dark" to screen(dark = true) { TabShellShot("nourish") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "144-bar-sel-care-en-light" to screen { TabShellShot("care") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "145-bar-sel-care-en-dark" to screen(dark = true) { TabShellShot("care") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "146-bar-sel-lumi-en-light" to screen { TabShellShot("lumi") { HomePreview(home()) } },
                // Nothing behind the capsule: each tab selected in turn, both themes.
                "147-bar-sel-lumi-en-dark" to screen(dark = true) { TabShellShot("lumi") { HomePreview(home()) } }
            )
        )
    }

    @Test
    fun beforeTheVisit() {
        captureAll(
            listOf(
                "118-visit-prep-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.VisitPrepPreview(Language.ARABIC)
                },
                "119-visit-prep-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.VisitPrepPreview(Language.ENGLISH)
                }
            )
        )
    }

    @Test
    fun selfCareHome() {
        captureAll(
            listOf(
                "78-care-home-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.CarePreview(Language.ARABIC)
                },
                "79-care-home-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.CarePreview(Language.ENGLISH)
                }
            )
        )
    }

    @Test
    fun insightsScreen() {
        val recurring = listOf(
            com.lumi.domain.memory.RecurringSymptom(com.lumi.domain.model.Symptom.CRAMPS, 7),
            com.lumi.domain.memory.RecurringSymptom(com.lumi.domain.model.Symptom.HEADACHE, 5),
            com.lumi.domain.memory.RecurringSymptom(com.lumi.domain.model.Symptom.FATIGUE, 3)
        )
        captureAll(
            listOf(
                "75-insights-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.InsightsPreview(recurring, Language.ARABIC)
                },
                "76-insights-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.InsightsPreview(recurring, Language.ENGLISH)
                },
                "77-insights-empty-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.InsightsPreview(emptyList(), Language.ARABIC)
                }
            )
        )
    }

    @Test
    fun memoryInTheChat() {
        val now = System.currentTimeMillis()
        val callbackState = com.lumi.features.lumi.LumiUiState(
            language = Language.ARABIC,
            messages = listOf(
                com.lumi.domain.model.ChatMessage(1, false, "تعبانة النهاردة والشغل كتير", now - 120_000),
                com.lumi.domain.model.ChatMessage(
                    2,
                    true,
                    "آخر مرة كنا بنتكلم عن الشغل. حابة نكمّل من هناك ولا نسيبها دلوقتي؟",
                    now - 60_000
                )
            )
        )
        val cardState = callbackState.copy(
            pendingMemory = com.lumi.domain.memory.MemoryDraft(
                id = "PINNED:الدكتور يوم التلات",
                type = com.lumi.domain.memory.MemoryType.PINNED_FACT,
                label = "الدكتور يوم التلات",
                source = com.lumi.domain.memory.MemorySource.PINNED_BY_HER
            )
        )
        captureAll(
            listOf(
                "73-chat-callback-ar" to screen(Language.ARABIC) {
                    com.lumi.features.lumi.ConversationBody(
                        state = callbackState,
                        onSend = {},
                        onBack = {}
                    )
                },
                "74-memory-card-ar" to screen(Language.ARABIC) {
                    com.lumi.features.lumi.ConversationBody(
                        state = cardState,
                        onSend = {},
                        onBack = {}
                    )
                }
            )
        )
    }

    @Test
    fun memoryScreen() {
        val now = System.currentTimeMillis()
        val day = 24L * 60L * 60L * 1000L
        val records = listOf(
            com.lumi.domain.memory.MemoryRecord(
                id = "FOOD:الزنجبيل",
                type = com.lumi.domain.memory.MemoryType.FOOD_PREFERENCE,
                label = "بحب الزنجبيل",
                source = com.lumi.domain.memory.MemorySource.CONFIRMED_IN_CHAT,
                createdAt = now - 2 * day,
                lastConfirmedAt = now - 2 * day
            ),
            com.lumi.domain.memory.MemoryRecord(
                id = "NOT_HELPFUL:التنفس",
                type = com.lumi.domain.memory.MemoryType.NOT_HELPFUL_SUGGESTION,
                label = "تمرين التنفس مكانش مناسب",
                source = com.lumi.domain.memory.MemorySource.RATED_BY_HER,
                createdAt = now - 5 * day,
                lastConfirmedAt = now - 5 * day
            ),
            com.lumi.domain.memory.MemoryRecord(
                id = "ALLERGY:المكسرات",
                type = com.lumi.domain.memory.MemoryType.ALLERGY,
                label = "المكسرات",
                source = com.lumi.domain.memory.MemorySource.SETTINGS,
                sensitivity = com.lumi.domain.memory.MemorySensitivity.SAFETY,
                createdAt = now - 20 * day,
                lastConfirmedAt = now - 20 * day
            ),
            com.lumi.domain.memory.MemoryRecord(
                id = "TOPIC:الشغل",
                type = com.lumi.domain.memory.MemoryType.TOPIC_BOOKMARK,
                label = "موضوع الشغل",
                source = com.lumi.domain.memory.MemorySource.CONFIRMED_IN_CHAT,
                createdAt = now - day,
                lastConfirmedAt = now - day,
                expiresAt = now + 13 * day
            )
        )
        captureAll(
            listOf(
                "70-memory-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.MemoryPreview(records, Language.ARABIC)
                },
                "71-memory-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.MemoryPreview(records, Language.ENGLISH)
                },
                "72-memory-empty-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.MemoryPreview(emptyList(), Language.ARABIC)
                }
            )
        )
    }

    @Test
    fun shoppingScreens() {
        val items = listOf(
            com.lumi.domain.repository.ShoppingItem(com.lumi.domain.model.IngredientId.MILK, 400.0, com.lumi.domain.model.Unit.MILLILITRE),
            com.lumi.domain.repository.ShoppingItem(com.lumi.domain.model.IngredientId.BANANA, 2.0, com.lumi.domain.model.Unit.PIECE),
            com.lumi.domain.repository.ShoppingItem(com.lumi.domain.model.IngredientId.OATS, 8.0, com.lumi.domain.model.Unit.TABLESPOON, checked = true),
            com.lumi.domain.repository.ShoppingItem(com.lumi.domain.model.IngredientId.CUMIN, 1.0, com.lumi.domain.model.Unit.TEASPOON)
        )
        val state = com.lumi.features.nourish.ShoppingUiState(language = Language.ENGLISH, items = items)
        captureAll(
            listOf(
                "67-shopping-en" to screen { com.lumi.features.nourish.ShoppingListPreview(state) },
                "68-shopping-ar" to screen(Language.ARABIC) {
                    com.lumi.features.nourish.ShoppingListPreview(state.copy(language = Language.ARABIC))
                },
                "69-shopping-empty-en" to screen {
                    com.lumi.features.nourish.ShoppingListPreview(state.copy(items = emptyList()))
                }
            )
        )
    }

    @Test
    fun kitchenScreens() {
        val recipes = com.lumi.data.nourish.NourishLibrary.recipes
        val pantry = setOf(
            com.lumi.domain.model.IngredientId.MILK,
            com.lumi.domain.model.IngredientId.HONEY,
            com.lumi.domain.model.IngredientId.BANANA,
            com.lumi.domain.model.IngredientId.OATS
        )
        val ranked = com.lumi.domain.model.RecipeSelection.rankedByAvailable(
            recipes,
            com.lumi.domain.model.AllergyProfile(),
            emptySet(),
            pantry
        )
        val state = com.lumi.features.nourish.KitchenUiState(
            language = Language.ENGLISH,
            pantry = pantry,
            results = ranked,
            uses = ranked.associate { it.id to it.uses(pantry) }
        )
        captureAll(
            listOf(
                "65-kitchen-en" to screen { com.lumi.features.nourish.KitchenAssistantPreview(state) },
                "66-kitchen-ar" to screen(Language.ARABIC) {
                    com.lumi.features.nourish.KitchenAssistantPreview(state.copy(language = Language.ARABIC))
                },
                // The reasoning sits below a long picker on the real screen, so it gets its own shot.
                "118-kitchen-results-en" to screen {
                    com.lumi.features.nourish.KitchenResultsPreview(state)
                },
                "119-kitchen-results-ar" to screen(Language.ARABIC) {
                    com.lumi.features.nourish.KitchenResultsPreview(state.copy(language = Language.ARABIC))
                }
            )
        )
    }

    @Test
    fun recipeScreens() {
        val recipe = com.lumi.data.nourish.NourishLibrary.recipes.first { it.id == "ful-medames" }
        val base = com.lumi.features.nourish.RecipeDetailsState(
            language = Language.ENGLISH,
            recipe = recipe,
            contains = recipe.contains,
            mayContain = recipe.mayContain,
            substitutions = recipe.substitutions.map {
                "${it.forIngredient.nameEn}: ${it.replacement}"
            }
        )
        captureAll(
            listOf(
                "62-recipe-details-en" to screen { com.lumi.features.nourish.RecipeDetailsPreview(base) },
                "63-cooking-mode-en" to screen {
                    com.lumi.features.nourish.RecipeDetailsPreview(
                        base.copy(cooking = true, step = 1, keepAwake = true)
                    )
                },
                "64-recipe-details-ar" to screen(Language.ARABIC) {
                    com.lumi.features.nourish.RecipeDetailsPreview(
                        base.copy(
                            language = Language.ARABIC,
                            substitutions = recipe.substitutions.map {
                                "${it.forIngredient.nameAr}: ${it.replacementAr}"
                            }
                        )
                    )
                }
            )
        )
    }

    @Test
    fun accountScreens() {
        val filled = com.lumi.features.home.AccountState(
            name = "Nour",
            email = "nour@example.com",
            language = Language.ENGLISH,
            theme = com.lumi.domain.model.ThemeChoice.LIGHT,
            versionName = "0.1.1",
            versionCode = 2
        )
        val arabic = filled.copy(language = Language.ARABIC)
        val dark = filled.copy(theme = com.lumi.domain.model.ThemeChoice.DARK)
        captureAll(
            listOf(
                "56-account-en" to screen { com.lumi.features.home.AccountPreview(filled) },
                "57-account-dark-en" to screen(dark = true) {
                    com.lumi.features.home.AccountPreview(dark)
                },
                "58-account-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.AccountPreview(arabic)
                }
            )
        )
    }

    @Test
    fun conversation() {
        val lumi = sampleLumi()
        captureAll(
            listOf(
                "31-lumi-home-en" to screen { LumiHomePreview(lumi) },
                "32-lumi-conversation-en" to screen { LumiConversationPreview(lumi) },
                // The conversation inside the real frame: the message input is the row that used
                // to disappear under the tab bar, so it is rendered with the bar under it.
                "32b-lumi-conversation-tab-bar-en" to screen {
                    TabShellShot("lumi") { LumiConversationPreview(lumi) }
                },
                "33-lumi-conversation-typing-en" to screen {
                    LumiConversationPreview(lumi.copy(typing = true, quickReplies = emptyList()))
                },
                "34-lumi-home-ar" to screen(Language.ARABIC) { LumiHomePreview(sampleLumi(Language.ARABIC)) },
                "35-notification-settings-en" to screen { NotificationSettingsPreview(sampleLumi()) },
                "36-notification-settings-ar" to screen(Language.ARABIC) {
                    NotificationSettingsPreview(sampleLumi(Language.ARABIC))
                },
                "47-crisis-line-en" to screen {
                    LumiConversationPreview(crisisLumi(Language.ENGLISH))
                },
                "48-crisis-line-ar" to screen(Language.ARABIC) {
                    LumiConversationPreview(crisisLumi(Language.ARABIC))
                },
                "49-bank-conversation-ar" to screen(Language.ARABIC) {
                    LumiConversationPreview(bankLumi(Language.ARABIC))
                },
                "50-bank-conversation-en" to screen(Language.ENGLISH) {
                    LumiConversationPreview(bankLumi(Language.ENGLISH))
                },
                "51-quiet-line-ar" to screen(Language.ARABIC) {
                    LumiConversationPreview(quietLumi(Language.ARABIC))
                },
                "52-check-in-reply-ar" to screen(Language.ARABIC) {
                    LumiConversationPreview(checkInReplyLumi(Language.ARABIC))
                }
            )
        )
    }

    @Test
    fun cycleScreens() {
        // A fixed December: two recorded periods, a predicted one still to come, and two
        // check-ins, so the calendar shows every kind of day at once.
        val december = LocalDate.of(2026, 12, 12)
        val entries = listOf(
            CycleEntry(
                id = 1,
                startDate = LocalDate.of(2026, 11, 1),
                createdAtMillis = 0,
                endDate = LocalDate.of(2026, 11, 5),
                flow = FlowLevel.MEDIUM
            ),
            CycleEntry(
                id = 2,
                startDate = LocalDate.of(2026, 11, 29),
                createdAtMillis = 0,
                endDate = LocalDate.of(2026, 12, 3),
                flow = FlowLevel.LIGHT
            )
        )
        val predicted = estimate(
            next = LocalDate.of(2026, 12, 17),
            days = 5,
            confidence = EstimateConfidence.BASED_ON_HISTORY,
            cycleLength = 28,
            cyclesUsed = 1
        )
        val checkIns = mapOf(
            LocalDate.of(2026, 12, 10) to CheckIn(
                id = 1,
                date = LocalDate.of(2026, 12, 10),
                mood = Mood.CALM,
                note = null,
                createdAtMillis = 0,
                energy = 4,
                sleep = 4
            ),
            LocalDate.of(2026, 12, 11) to CheckIn(
                id = 2,
                date = LocalDate.of(2026, 12, 11),
                mood = Mood.TIRED,
                note = null,
                createdAtMillis = 0,
                symptoms = listOf(SymptomSeverity(Symptom.CRAMPS, 3)),
                energy = 2,
                sleep = 3
            )
        )
        val calendarState = CycleUiState(
            loading = false,
            language = Language.ENGLISH,
            today = december,
            month = java.time.YearMonth.of(2026, 12),
            entries = entries,
            estimate = predicted,
            periodLength = 5,
            checkIns = checkIns,
            selectedDate = LocalDate.of(2026, 12, 1)
        )
        captureAll(
            listOf(
                "42-cycle-calendar-en" to screen {
                    TabShellShot("cycle") { CycleCalendarPreview(calendarState) }
                },
                "43-cycle-calendar-ar" to screen(Language.ARABIC) {
                    TabShellShot("cycle") {
                        CycleCalendarPreview(calendarState.copy(language = Language.ARABIC))
                    }
                },
                "44-cycle-insights-en" to screen {
                    TabShellShot("cycle") { CycleInsightsPreview(calendarState) }
                },
                "45-period-details-en" to screen {
                    PeriodDetailsPreview(
                        PeriodDetailsUiState(loading = false, entry = entries[0])
                    )
                },
                "46-cycle-predicted-day-en" to screen {
                    TabShellShot("cycle") {
                        CycleCalendarPreview(
                            calendarState.copy(selectedDate = LocalDate.of(2026, 12, 18))
                        )
                    }
                }
            )
        )
    }

    @Test
    fun dailyCheckIn() {
        val filled = CheckInUiState(
            loading = false,
            today = today,
            editingDate = today,
            mood = Mood.TIRED,
            symptoms = mapOf(
                com.lumi.domain.model.Symptom.CRAMPS to 4,
                com.lumi.domain.model.Symptom.HEADACHE to 2
            ),
            energy = 2,
            sleep = 3,
            note = "Long day. Warmth on my belly helped.",
            recent = listOf(
                com.lumi.domain.model.CheckIn(
                    id = 1,
                    date = today.minusDays(1),
                    mood = Mood.CALM,
                    note = null,
                    createdAtMillis = 0,
                    symptoms = listOf(
                        com.lumi.domain.model.SymptomSeverity(
                            com.lumi.domain.model.Symptom.BLOATING, 3
                        )
                    ),
                    energy = 4,
                    sleep = 4
                )
            )
        )
        val empty = CheckInUiState(loading = false, today = today, editingDate = today)
        captureAll(
            listOf(
                "37-check-in-en" to screen { CheckInPreview(filled) },
                "38-check-in-empty-en" to screen { CheckInPreview(empty) },
                "39-check-in-ar" to screen(Language.ARABIC) {
                    CheckInPreview(
                        filled.copy(
                            language = Language.ARABIC,
                            note = "يوم طويل. الدفا على بطني ساعد."
                        )
                    )
                },
                "40-check-in-saved-en" to screen {
                    CheckInPreview(filled.copy(saved = true), initialScroll = 1000)
                },
                "41-check-in-saved-ar" to screen(Language.ARABIC) {
                    CheckInPreview(
                        filled.copy(
                            language = Language.ARABIC,
                            saved = true,
                            note = "يوم طويل. الدفا على بطني ساعد."
                        ),
                        initialScroll = 1000
                    )
                }
            )
        )
    }

    @Test
    fun overlay() {
        captureAll(
            listOf(
                "27-overlay-bubble-idle" to screen { OverlayBubbleShot(LumiState.IDLE) },
                "28-overlay-bubble-comforting" to screen { OverlayBubbleShot(LumiState.COMFORTING) },
                // The bubble outside the app wears the extra she chose, the same one the app shows.
                "28c-robot-apron" to screen {
                    RobotOutfitShot(com.lumi.core.designsystem.component.RobotOutfit.APRON)
                },
                "28d-robot-belt" to screen {
                    RobotOutfitShot(com.lumi.core.designsystem.component.RobotOutfit.BELT)
                },
                "28b-overlay-bubble-flower" to screen {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LumiOverlayBubble(
                            state = LumiState.IDLE,
                            accessory = com.lumi.core.designsystem.component.RobotAccessory.FLOWER,
                            palette = com.lumi.core.designsystem.component.robotPaletteFor("teal")
                        )
                    }
                },
                "29-account-sheet-overlay-off" to screen { HomeAccountSheetPreview(overlayEnabled = false) },
                "30-account-sheet-overlay-on" to screen { HomeAccountSheetPreview(overlayEnabled = true) }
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
                "12-cycle-tab-en" to screen {
                    TabShellShot("cycle") {
                        CycleCalendarPreview(
                            CycleUiState(
                                loading = false,
                                today = today,
                                month = java.time.YearMonth.from(today),
                                estimate = estimate(),
                                selectedDate = today
                            )
                        )
                    }
                },
                "13-nourish-tab-en" to screen {
                    TabShellShot("nourish") {
                        com.lumi.features.nourish.NourishPreview(nourishState(Language.ENGLISH))
                    }
                },
                // The body, not the screen: a render must never need a real view model.
                "14-care-tab-en" to screen { TabShellShot("care") { com.lumi.features.care.CareBody(Language.ENGLISH) } },
                "15-lumi-tab-en" to screen { TabShellShot("lumi") { LumiHomePreview(sampleLumi()) } },
                "15b-home-tab-shell-en" to screen { TabShellShot("home") { HomePreview(shellHome) } },
                "15c-chat-tab-shell-en" to screen {
                    TabShellShot("lumi") {
                        LumiHomePreview(
                            LumiUiState(
                                language = Language.ENGLISH,
                                messages = emptyList(),
                                quickReplies = emptyList(),
                                typing = false,
                                robotState = LumiState.GREETING
                            )
                        )
                    }
                },
                "15d-nourish-tab-shell-en" to screen {
                    TabShellShot("nourish") {
                        com.lumi.features.nourish.NourishPreview(
                            com.lumi.features.nourish.NourishUiState(
                                language = Language.ENGLISH,
                                allowed = com.lumi.data.nourish.NourishLibrary.recipes,
                                visible = com.lumi.data.nourish.NourishLibrary.recipes
                            )
                        )
                    }
                },
                "16-robot-idle" to screen { RobotShot(LumiState.IDLE) },
                "17-robot-greeting" to screen { RobotShot(LumiState.GREETING) },
                "18-robot-thinking" to screen { RobotShot(LumiState.THINKING) },
                "19-robot-comforting" to screen { RobotShot(LumiState.COMFORTING) }
            )
        )
    }

    @Test
    fun library() {
        val articles = com.lumi.data.education.EducationLibrary.articles
        captureAll(
            listOf(
                "101-library-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.LibraryPreview(
                        com.lumi.features.home.LibraryState(
                            language = Language.ARABIC,
                            articles = articles
                        )
                    )
                },
                "102-library-article-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.LibraryArticleBody(
                        article = com.lumi.data.education.EducationLibrary.article("seek-help"),
                        language = Language.ARABIC
                    )
                }
            )
        )
    }

    @Test
    fun settings() {
        captureAll(
            listOf(
                "106-settings-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.SettingsPreview(
                        com.lumi.features.home.SettingsState(language = Language.ARABIC)
                    )
                },
                "107-settings-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.SettingsPreview(
                        com.lumi.features.home.SettingsState(language = Language.ENGLISH)
                    )
                }
            )
        )
    }

    @Test
    fun appLock() {
        captureAll(
            listOf(
                "108-app-lock-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.LockPreview(Language.ARABIC)
                },
                "109-app-lock-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.LockPreview(Language.ENGLISH)
                },
                "116-visit-summary-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.VisitSummaryPreview(Language.ARABIC)
                },
                "117-visit-summary-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.VisitSummaryPreview(Language.ENGLISH)
                },
                // The scope choices, and the preview she edits before the share sheet opens.
                "117b-visit-summary-scope-ar" to screen(Language.ARABIC) {
                    com.lumi.features.care.VisitSummaryPreviewWithDraft(Language.ARABIC)
                },
                "117c-visit-summary-scope-en" to screen(Language.ENGLISH) {
                    com.lumi.features.care.VisitSummaryPreviewWithDraft(Language.ENGLISH)
                },
                "114-app-lock-settings-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.AppLockSettingsPreview(Language.ARABIC, active = false)
                },
                "115-app-lock-settings-on-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.AppLockSettingsPreview(Language.ENGLISH, active = true)
                }
            )
        )
    }

    @Test
    fun emptyAndOfflineStates() {
        captureAll(
            listOf(
                "104-offline-ar" to screen(Language.ARABIC) {
                    HomePreview(
                        home(
                            language = Language.ARABIC,
                            estimate = estimate(),
                            mood = null,
                            lumiState = LumiState.IDLE,
                            suggestion = null
                        ).copy(online = false)
                    )
                },
                "105-no-cycle-data-en" to screen(Language.ENGLISH) {
                    HomePreview(
                        home(
                            estimate = estimate(),
                            mood = null,
                            lumiState = LumiState.IDLE,
                            suggestion = null
                        )
                    )
                }
            )
        )
    }

    @Test
    fun search() {
        val hits = listOf(
            com.lumi.domain.search.SearchHit(
                kind = com.lumi.domain.search.SearchKind.RECIPE,
                title = "شاي زنجبيل",
                subtitle = "وصفة",
                targetId = "ginger-tea"
            ),
            com.lumi.domain.search.SearchHit(
                kind = com.lumi.domain.search.SearchKind.JOURNAL,
                title = "يوم طويل",
                subtitle = "28 ديسمبر 2026",
                targetId = "1",
                privateToPhone = true
            ),
            com.lumi.domain.search.SearchHit(
                kind = com.lumi.domain.search.SearchKind.ARTICLE,
                title = "إمتى تروحي لدكتورة",
                subtitle = "من المكتبة",
                targetId = "seek-help"
            )
        )
        captureAll(
            listOf(
                "103-search-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.SearchPreview(
                        com.lumi.features.home.SearchState(
                            language = Language.ARABIC,
                            query = "زنجبيل",
                            // A journal hit is only shown when she has allowed the search box into
                            // the journal, so the render says so too.
                            results = hits,
                            journalIncluded = true
                        )
                    )
                }
            )
        )
    }

    @Test
    fun helpDoor() {
        captureAll(
            listOf(
                "97-help-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.HelpBody(language = Language.ARABIC, country = "EG")
                },
                "98-help-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.HelpBody(language = Language.ENGLISH, country = "EG")
                }
            )
        )
    }

    @Test
    fun privacyAndData() {
        val now = System.currentTimeMillis()
        val day = 24L * 60L * 60L * 1000L
        val entries = listOf(
            com.lumi.domain.model.JournalEntry(
                id = 1,
                createdAtMillis = now - 2 * day,
                title = "يوم طويل",
                body = "الشغل كان كتير، وقعدت أفكر كتير في حاجات مش بإيدي.",
                mood = Mood.LOW,
                tags = listOf("شغل", "نوم")
            ),
            com.lumi.domain.model.JournalEntry(
                id = 2,
                createdAtMillis = now - 6 * day,
                title = "قعدة حلوة",
                body = "قعدت مع صحابي وشربت شاي ينسون.",
                mood = Mood.CALM
            )
        )
        captureAll(
            listOf(
                "95-privacy-data-ar" to screen(Language.ARABIC) {
                    com.lumi.features.home.PrivacyPreview(
                        com.lumi.features.home.PrivacyState(
                            language = Language.ARABIC,
                            periods = 3,
                            checkIns = 12,
                            journal = entries,
                            aiEnabled = false,
                            backupEnabled = true,
                            signedIn = true
                        )
                    )
                },
                "96-privacy-data-en" to screen(Language.ENGLISH) {
                    com.lumi.features.home.PrivacyPreview(
                        com.lumi.features.home.PrivacyState(
                            language = Language.ENGLISH,
                            periods = 3,
                            checkIns = 12,
                            journal = entries,
                            aiEnabled = true,
                            backupEnabled = false,
                            signedIn = true
                        )
                    )
                }
            )
        )
    }
}


/** The real library, filtered the way the engine filters it, for the Nourish renders. */
private fun nourishState(language: Language = Language.ENGLISH): com.lumi.features.nourish.NourishUiState {
    val allowed = com.lumi.data.nourish.NourishLibrary.recipes.filter {
        com.lumi.domain.model.DietEngine.allowed(
            it,
            com.lumi.domain.model.AllergyProfile(),
            emptySet()
        )
    }
    return com.lumi.features.nourish.NourishUiState(
        language = language,
        allowed = allowed,
        visible = allowed,
        today = allowed.firstOrNull(),
        favourites = allowed.take(2).map { it.id }.toSet()
    )
}

@Composable
private fun RobotShot(state: LumiState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LumiRobot(state = state, size = 200.dp)
    }
}

@Composable
private fun RobotOutfitShot(outfit: com.lumi.core.designsystem.component.RobotOutfit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LumiRobot(
            state = LumiState.GREETING,
            size = 200.dp,
            still = true,
            palette = com.lumi.core.designsystem.component.robotPaletteFor("teal"),
            accessory = com.lumi.core.designsystem.component.RobotAccessory.FLOWER,
            outfit = outfit
        )
    }
}

@Composable
private fun TabShellShot(
    route: String,
    content: @Composable () -> Unit
) {
    androidx.compose.material3.Scaffold(
        bottomBar = { LumiNavigationBar(currentRoute = route, onSelect = {}) }
    ) { padding ->
        // The same clearance the running app keeps above the bar's hill, so a render shows the real
        // distance between the last row and the bar rather than the bar sitting on the content.
        Box(Modifier.padding(padding).padding(bottom = 16.dp)) { content() }
    }
}

@Composable
private fun OverlayBubbleShot(state: LumiState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LumiOverlayBubble(state = state)
    }
}

private fun crisisLumi(language: Language = Language.ENGLISH): LumiUiState {
    // The message in the bubble is what the real engine returns for a crisis input, so the
    // render proves the routing and the whole fixed block, not a hand-written sample.
    val reply = com.lumi.domain.usecase.LumiConversationEngine().reply(
        input = "I want to die, I don't know what to do",
        personality = com.lumi.domain.model.LumiPersonality.GENTLE,
        language = language,
        phase = CyclePhase.UNKNOWN,
        lastMoodId = null,
        hour = 21,
        country = "EG"
    )
    val now = System.currentTimeMillis()
    val messages = listOf(
        ChatMessage(1, false, "I don't know what to do", now - 60_000),
        ChatMessage(2, true, reply.text(language), now - 30_000)
    )
    return LumiUiState(
        language = language,
        messages = messages,
        quickReplies = emptyList(),
        typing = false,
        robotState = reply.state
    )
}

/**
 * A real exchange with the bank wired in: her line, Lumi's answer from the bank, her next line,
 * and Lumi's second answer with the first one passed in as "last", so the render proves the
 * variation rule as well as the wording.
 */
private fun bankLumi(language: Language = Language.ARABIC): LumiUiState {
    val engine = com.lumi.domain.usecase.LumiConversationEngine()
    val gentle = com.lumi.domain.model.LumiPersonality.GENTLE
    val first = engine.reply(
        input = if (language == Language.ARABIC) "أنا زعلانة النهاردة" else "I'm sad today",
        personality = gentle,
        language = language,
        phase = CyclePhase.UNKNOWN,
        lastMoodId = null,
        hour = 21,
        country = "EG"
    )
    val second = engine.reply(
        input = if (language == Language.ARABIC) "مش عارفة أعمل إيه" else "I don't know what to do",
        personality = gentle,
        language = language,
        phase = CyclePhase.UNKNOWN,
        lastMoodId = null,
        hour = 21,
        country = "EG",
        lastReply = first.text(language)
    )
    val now = System.currentTimeMillis()
    val messages = listOf(
        ChatMessage(1, true, engine.checkInMessage(
            time = com.lumi.domain.model.CheckInTime.EVENING,
            phase = CyclePhase.UNKNOWN,
            alreadyCheckedInToday = false,
            personality = gentle
        ).text(language), now - 180_000),
        ChatMessage(2, false, if (language == Language.ARABIC) "أنا زعلانة النهاردة" else "I'm sad today", now - 150_000),
        ChatMessage(3, true, first.text(language), now - 120_000),
        ChatMessage(4, false, if (language == Language.ARABIC) "مش عارفة أعمل إيه" else "I don't know what to do", now - 90_000),
        ChatMessage(5, true, second.text(language), now - 60_000)
    )
    return LumiUiState(
        language = language,
        messages = messages,
        quickReplies = second.quickReplies(language),
        typing = false,
        robotState = second.state
    )
}

/** Section 4: Lumi speaks first, after a sad answer and a silence. */
private fun quietLumi(language: Language = Language.ARABIC): LumiUiState {
    val engine = com.lumi.domain.usecase.LumiConversationEngine()
    val reply = engine.speaksFirstAfterQuiet(previousAnswerWasSad = true)
    val now = System.currentTimeMillis()
    return LumiUiState(
        language = language,
        messages = listOf(
            ChatMessage(1, false, if (language == Language.ARABIC) "أنا زعلانة النهاردة" else "I'm sad today", now - 900_000),
            ChatMessage(2, true, reply.text(language), now)
        ),
        quickReplies = emptyList(),
        typing = false,
        robotState = reply.state
    )
}

/** Section 3: she saves a check-in, and Lumi answers it. */
private fun checkInReplyLumi(language: Language = Language.ARABIC): LumiUiState {
    val engine = com.lumi.domain.usecase.LumiConversationEngine()
    val reply = engine.replyAfterCheckIn(moodId = "low", addedSymptoms = true)
    val now = System.currentTimeMillis()
    return LumiUiState(
        language = language,
        messages = listOf(
            ChatMessage(1, true, reply.text(language), now)
        ),
        quickReplies = reply.quickReplies(language),
        typing = false,
        robotState = reply.state
    )
}

private fun sampleLumi(language: Language = Language.ENGLISH): LumiUiState {
    val now = System.currentTimeMillis()
    val messages = if (language == Language.ARABIC) {
        listOf(
            ChatMessage(1, true, "مساء الخير. النهاردة كانت إزاي، بصراحة؟", now - 120_000),
            ChatMessage(2, false, "تعبانة شوية وصداع", now - 90_000),
            ChatMessage(3, true, "متأسفة إنك تعبانة. مش هخمّن السبب، بس الدفا والراحة بيساعدوا غالبًا. تحبي نسجّله؟", now - 60_000)
        )
    } else {
        listOf(
            ChatMessage(1, true, "Evening. How was today, honestly?", now - 120_000),
            ChatMessage(2, false, "Tired and a bit of a headache", now - 90_000),
            ChatMessage(3, true, "I'm sorry. I won't guess at the cause, but warmth and rest usually help. Want to note it down?", now - 60_000)
        )
    }
    return LumiUiState(
        language = language,
        messages = messages,
        quickReplies = if (language == Language.ARABIC) listOf("سجّليه", "إيه اللي بيساعد عادة")
        else listOf("Log it", "What usually helps"),
        typing = false,
        robotState = LumiState.COMFORTING
    )
}
