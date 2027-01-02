package com.lumi.core.designsystem.text

import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom

interface LumiStrings {
    val appName: String
    val languageName: String

    /** My account: the way into what Lumi remembers. */
    val memoryTitle: String

    /** Period details: correcting the recorded start date. */
    val periodEditStart: String
    val periodStartFuture: String

    // Welcome
    val welcomeTitle: String
    val welcomeBody: String
    val welcomeStart: String
    val privacyLine: String

    // Cycle setup
    val cycleSetupTitle: String
    val cycleSetupBody: String
    val lastPeriodLabel: String
    val pickDate: String
    val averageCycleLabel: String
    val periodLengthLabel: String
    val regularityLabel: String
    val regular: String
    val irregular: String
    val notSure: String
    val days: String
    fun daysCount(days: Int): String
    val continueLabel: String
    val skipLabel: String
    val backLabel: String

    // Preferences
    val prefsTitle: String
    val prefsBody: String
    val favouritesLabel: String
    val favouriteDrinks: String
    val favouriteFoods: String
    val dislikesLabel: String
    val dietaryLabel: String
    val allergiesLabel: String
    val allergiesHint: String
    /** What the allergy check can and cannot cover, so no promise is wider than the model. */
    val allergiesScopeNote: String
    val dietaryVegan: String
    val dietaryVegetarian: String
    val dietaryDairyFree: String
    val dietaryGlutenFree: String

    // Personality
    val personalityTitle: String
    val gentleTitle: String
    val gentleBody: String
    val playfulTitle: String
    val playfulBody: String
    val balancedTitle: String
    val balancedBody: String
    val talkTitle: String
    val scheduleMorning: String
    val scheduleAfternoon: String
    val scheduleEvening: String
    val scheduleCustom: String
    val scheduleNone: String
    val authCreateTitle: String
    val authSignInTitle: String
    val authEmail: String
    val authPassword: String
    val authName: String
    val changePhoto: String
    val removePhoto: String
    val overlayTitle: String
    val overlayBody: String
    val overlayPermissionTitle: String
    val overlayPermissionBody: String
    val overlayPermissionOpen: String
    val overlayPermissionDeclined: String
    val overlayPermissionCannotOpen: String
    val overlayOn: String
    val overlayOff: String
    val chatPlaceholder: String
    val chatSend: String
    val chatTyping: String
    val chatStart: String
    val chatTopicsTitle: String
    val chatEmpty: String
    val chatToday: String
    val notifTitle: String
    val notifEnable: String
    val notifTimes: String
    val notifQuiet: String
    val notifQuietValue: String
    val notifPrivacy: String
    val notifPrivacyBody: String
    val notifAdaptive: String
    val notifAdaptiveBody: String
    val notifAi: String
    val notifAiBody: String
    val notifOpen: String
    val authNameHint: String
    val authSignUp: String
    val authSignIn: String
    val authForgot: String
    val authResetSent: String
    val authVerifyNotice: String
    val authVerifyTitle: String
    val authVerifyBody: String
    val authVerifyResend: String
    val authVerifyResent: String
    val authVerifyCheck: String
    val authVerifyStillUnconfirmed: String
    val authVerifySignOut: String
    val accountTitle: String
    val accountLanguage: String
    val accountStyle: String
    val styleGentle: String
    val stylePlayful: String
    val accountTheme: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val authErrorInvalidEmail: String
    val authErrorWrongPassword: String
    val authErrorEmailInUse: String
    val authErrorWeakPassword: String
    val authErrorNetwork: String
    val authErrorGeneric: String
    val authSignOut: String
    val authDeleteAccount: String
    val authConsent: String
    val authConsentBefore: String
    val authPrivacyLink: String
    val authConsentRequired: String
    val authSwitchToSignIn: String
    val authSwitchToSignUp: String
    val cycleLengthUnknown: String
    val periodLengthUnknown: String
    val finishSetup: String

    // Home
    val goodMorning: String
    val goodAfternoon: String
    val goodEvening: String
    val talkToLumi: String
    val cycleCardTitle: String
    val estimateOnly: String
    val estimateNote: String
    val noDataTitle: String
    val noDataBody: String
    val addLastPeriod: String
    val checkInTitle: String
    val checkInSaved: String
    val suggestionTitle: String
    val takeCare: String
    val lumiHello: String
    val checkInPending: String
    fun checkInDone(mood: String): String
    val selfCareToday: String
    val careQuickBody: String
    val careQuickCta: String
    val careQuickDone: String
    val careDialogClose: String
    val whyLastPeriod: String
    val whyCycleLength: String
    val whyPeriodLength: String
    val whyRegularity: String
    val whyPersonality: String
    val careSheetTitle: String
    val careDone: String
    val careBreath: String
    val careCompress: String
    val careStretch: String
    val lumiSheetTitle: String
    val lumiOfflineNote: String
    val send: String
    val sayAnything: String

    // Moods
    val moodCalm: String
    val moodTired: String
    val moodLow: String
    val moodIrritable: String
    val moodBright: String

    // Phases
    val phaseMenstrual: String
    val phaseFollicular: String
    val phaseOvulation: String
    val phaseLuteal: String

    // Tabs
    val tabHome: String
    val tabCycle: String
    val tabNourish: String
    val tabCare: String
    val tabLumi: String

    // Placeholders
    val comingSoon: String
    val cycleComing: String
    val nourishComing: String
    val nourishSearch: String
    val nourishFilterAll: String
    val nourishFilterQuick: String
    val nourishFilterFavourites: String
    val nourishToday: String
    /** Shown on a recipe she said she does not like. It stays visible; it just moves to the end. */
    val nourishDisliked: String

    val nourishNoResults: String
    val nourishSaved: String
    val nourishSave: String
    val nourishMinutes: String
    val nourishOpen: String
    val recipeContains: String
    val recipeMayContain: String
    val recipeNoneOfThese: String
    val recipeIngredients: String
    val recipeSteps: String
    val recipeSubstitutions: String
    val recipeOptional: String
    val recipeStartCooking: String
    val recipeStepOf: String
    val recipeNext: String
    val recipeBack: String
    val recipeKeepAwake: String
    val recipeServings: String
    val recipeAddToList: String
    val recipeAddedToList: String
    val kitchenTitle: String
    val kitchenBody: String
    val kitchenHaveAtHome: String
    val kitchenPickSomething: String
    val kitchenUses: String
    val shoppingTitle: String
    val shoppingEmpty: String
    val shoppingClearPurchased: String
    val chatHereWithYou: String
    val chatEmptyTitle: String
    val chatEmptyBody: String
    val accountSignOutTitle: String
    val accountSignOutBody: String
    val accountDeleteTitle: String
    val accountDeleteBody: String
    val accountConfirmSignOut: String
    val accountConfirmDelete: String
    val careComing: String
    val lumiComing: String

    fun expectedIn(days: Int): String
    fun expectedToday(): String
    fun lateBy(days: Int): String
    fun pmsAround(date: String): String
    fun cycleLengthLine(days: Int): String
    fun confidenceHistory(cycles: Int): String
    fun confidenceRough(): String
    fun loggedStart(date: String): String

    // Daily check-in (07)
    val checkInScreenTitle: String
    val checkInOpenFull: String
    val checkInOnlyMoodNeeded: String
    val checkInMoodLabel: String
    val checkInSymptomsLabel: String
    val checkInSymptomsHint: String
    val checkInSeverityLabel: String
    val checkInEnergyLabel: String
    val checkInSleepLabel: String
    val checkInNoteLabel: String
    val checkInNoteHint: String
    val checkInSave: String
    val checkInRecentTitle: String
    val checkInNoneYet: String
    val checkInLow: String
    val checkInHigh: String
    val checkInPoor: String
    val checkInGood: String
    fun checkInEditingDate(date: String): String
    fun moodName(mood: Mood): String
    fun symptomName(symptom: Symptom): String

    // Cycle calendar (08), period details (09), insights (10)
    val cycleCalendarTab: String
    val cycleInsightsTab: String
    val calendarRecordedLegend: String
    val calendarPredictedLegend: String
    val calendarSymptomsLegend: String
    val calendarThisDay: String
    val calendarNothingThisDay: String
    val calendarLogStart: String
    val calendarEditPeriod: String
    val calendarPrevMonth: String
    val calendarNextMonth: String
    val calendarToday: String
    val calendarPeriodOpen: String
    val periodDetailsTitle: String
    val periodStartLabel: String
    val periodEndLabel: String
    val periodEndHint: String
    val periodClearDate: String
    val periodFlowLabel: String
    val periodFlowLight: String
    val periodFlowMedium: String
    val periodFlowHeavy: String
    val periodSpottingLabel: String
    val periodNotesLabel: String
    val periodSave: String
    val periodSaved: String
    val periodDelete: String
    val periodDeleteTitle: String
    val periodDeleteBody: String
    val periodDeleteConfirm: String
    val periodCancel: String
    val periodEstimateNote: String
    val insightsHistoryTitle: String
    val insightsCycleLengthTitle: String
    val insightsPeriodLengthTitle: String
    val insightsSymptomsTitle: String
    val insightsMoodTitle: String
    val insightsEnergyTitle: String
    val insightsSleepTitle: String
    val insightsNoData: String
    val insightsMissingDataNote: String
    val insightsAverage: String
    val insightsShortestLongest: String
    val insightsNoneLogged: String
    val insightsNotEnough: String
    fun cycleDaysCount(days: Int): String
    fun insightsFromCycles(cycles: Int): String
    fun insightsFromCheckIns(entries: Int): String
    fun insightsFromPeriods(periods: Int): String
    fun insightsTimesLogged(times: Int): String
    fun insightsCycleRow(from: String, to: String, days: Int): String
    fun calendarSymptomsOnDay(count: Int): String

    // Privacy and data (26)
    val privacyTitle: String
    val privacyLocalTitle: String
    val privacyLocalBody: String
    val privacyAccountTitle: String
    val privacyAccountBody: String
    val privacyAiTitle: String
    val privacyAiBody: String
    val privacyBackupTitle: String
    val privacyBackupBody: String
    val privacyBackupNoAccount: String
    val privacyExportTitle: String
    val privacyExportBody: String
    val privacyExportAction: String
    val privacyExportDone: String
    val privacyExportFailed: String
    val privacyJournalTitle: String
    val privacyJournalBody: String
    val privacyJournalEmpty: String
    val privacyDeleteEntry: String
    val privacyDeleteEntryTitle: String
    val privacyDeleteEntryBody: String
    val privacyWipeTitle: String
    val privacyWipeBody: String
    val privacyWipeAction: String
    val privacyWipeDialogTitle: String
    val privacyWipeDialogBody: String
    val privacyWipeConfirm: String
    val privacyWipeDone: String
    val privacyWipeFailed: String
    fun privacyOnPhone(periods: Int, checkIns: Int, journal: Int): String

    /** The allergies Lumi cannot check yet, said in her own words rather than hidden. */
    fun nourishUncheckedAllergies(words: String): String

    // Educational library (27)
    val libraryTitle: String
    val libraryIntro: String
    val libraryAll: String
    val libraryRead: String
    val libraryOpenSource: String
    val libraryMissing: String
    // Search (28)
    val searchTitle: String
    val searchIntro: String
    val searchHint: String
    val searchStart: String
    val searchNothing: String
    val searchOpen: String
    val searchJournalStays: String
    fun libraryReviewed(date: String): String
    fun librarySource(name: String): String
}

object EnglishStrings : LumiStrings {
    override val appName = "Lumi"
    override val languageName = "English"
    override val memoryTitle = "What Lumi remembers"
    override val periodEditStart = "Change the start date"
    override val periodStartFuture = "A period cannot start in the future. Nothing was changed."

    override val welcomeTitle = "Hi! I'm Lumi."
    override val welcomeBody =
        "I'm your little companion. I'll help you understand your cycle, discover comforting recipes, and take care of yourself."
    override val welcomeStart = "Let's get started"
    override val privacyLine = "Free, no ads. Your journal and private notes never leave this phone."

    override val cycleSetupTitle = "Your cycle"
    override val cycleSetupBody =
        "Add your last period start so Lumi can estimate what is coming. You can skip this and add it later."
    override val lastPeriodLabel = "Last period started"
    override val pickDate = "Pick a date"
    override val averageCycleLabel = "Average cycle length"
    override val periodLengthLabel = "Period length"
    override val regularityLabel = "Is your cycle regular?"
    override val regular = "Regular"
    override val irregular = "Irregular"
    override val notSure = "Not sure"
    override val days = "days"
    override fun daysCount(days: Int): String = if (days == 1) "1 day" else "$days days"
    override val continueLabel = "Continue"
    override val skipLabel = "Skip for now"
    override val backLabel = "Back"

    override val prefsTitle = "What you like"
    override val prefsBody =
        "Lumi only suggests drinks and food you actually like. Allergies are kept apart from dislikes."
    override val favouritesLabel = "Favourites"
    override val favouriteDrinks = "Favourite drinks"
    override val favouriteFoods = "Favourite foods"
    override val dislikesLabel = "Not for me"
    override val dietaryLabel = "Dietary preferences"
    override val allergiesLabel = "Allergies"
    override val allergiesHint = "e.g. peanuts, shellfish"
    override val allergiesScopeNote = "Lumi checks these against a fixed list of ten allergens, and keeps those out of your suggestions. Anything outside that list cannot be checked yet."
    override val dietaryVegan = "Vegan"
    override val dietaryVegetarian = "Vegetarian"
    override val dietaryDairyFree = "Dairy-free"
    override val dietaryGlutenFree = "Gluten-free"

    override val personalityTitle = "How should Lumi be?"
    override val gentleTitle = "Gentle"
    override val gentleBody = "Soft words, no pressure."
    override val playfulTitle = "Playful"
    override val playfulBody = "A little lighter, a little funny."
    override val balancedTitle = "Balanced"
    override val balancedBody = "Warm, and straight to the point."
    override val talkTitle = "When may Lumi speak?"
    override val scheduleMorning = "Morning"
    override val scheduleAfternoon = "Afternoon"
    override val scheduleEvening = "Evening"
    override val scheduleCustom = "Custom time"
    override val scheduleNone = "No scheduled check-ins"
    override val authCreateTitle = "Create your account"
    override val authSignInTitle = "Welcome back"
    override val authEmail = "Email"
    override val authPassword = "Password"
    override val authName = "Your name"
    override val changePhoto = "Choose a photo"
    override val removePhoto = "Remove photo"
    override val overlayTitle = "Lumi outside the app"
    override val overlayBody = "On your period days, a small Lumi sits on top of whatever you are doing. Tap her to open the app, drag her where she is out of the way, or hold her to put her away for today."
    override val overlayPermissionTitle = "Android needs your permission"
    override val overlayPermissionBody = "To sit on top of other apps, Android requires the \"display over other apps\" permission. Lumi uses it only for this bubble, and only on your period days. You can turn it off here at any time."
    override val overlayPermissionOpen = "Open the setting"
    override val overlayPermissionDeclined = "Not allowed yet. Lumi stays inside the app until you allow it."
    override val overlayPermissionCannotOpen = "This phone would not open that settings screen. Open Settings yourself, then Apps, then Lumi, and turn on \"Appear on top\" (some phones call it \"Display over other apps\")."
    override val overlayOn = "On"
    override val overlayOff = "Off"
    override val chatPlaceholder = "Say anything"
    override val chatSend = "Send"
    override val chatTyping = "Lumi is typing…"
    override val chatStart = "Talk to Lumi"
    override val chatTopicsTitle = "Or start with one of these"
    override val chatEmpty = "Nothing here yet. Lumi will say hello first, or you can start."
    override val chatToday = "Today"
    override val notifTitle = "Check-ins"
    override val notifEnable = "Let Lumi check in on me"
    override val notifTimes = "When she says hello"
    override val notifQuiet = "Quiet hours"
    override val notifQuietValue = "10 pm to 8 am"
    override val notifPrivacy = "Keep the preview private"
    override val notifPrivacyBody = "The notification says only that Lumi is checking on you. Nothing about your cycle or symptoms appears on the lock screen."
    override val notifAdaptive = "Let Lumi adapt"
    override val notifAdaptiveBody = "If you keep ignoring one time of day, she stops using it. If you answer in the morning, she leans on the morning."
    override val notifAi = "Let Lumi use AI for replies"
    override val notifAiBody = "Off, Lumi answers from her own words and works with no connection. On, English replies come from Cloudflare and need the internet; Arabic replies stay in Lumi's own words for now. Your journal never goes to it."
    override val notifOpen = "Check-ins"
    override val authNameHint = "So Lumi can call you by it"
    override val authSignUp = "Create account"
    override val authSignIn = "Sign in"
    override val authForgot = "Forgot password?"
    override val authResetSent = "Check your email for a reset link."
    override val authVerifyNotice = "We sent you a confirmation email. Confirm it when you can."
    override val authVerifyTitle = "One step left"
    override val authVerifyBody = "Your account is made, but your email is not confirmed yet. Open the link we sent to"
    override val authVerifyResend = "Send the email again"
    override val authVerifyResent = "Sent again. Check your inbox, and the spam folder too."
    override val authVerifyCheck = "I confirmed it"
    override val authVerifyStillUnconfirmed = "Not confirmed yet. The link can take a minute to arrive."
    override val authVerifySignOut = "Use a different account"
    override val accountTitle = "My account"
    override val accountLanguage = "Language"
    override val accountStyle = "How Lumi talks to you"
    override val styleGentle = "Gentle"
    override val stylePlayful = "Playful"
    override val accountTheme = "Theme"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val themeSystem = "Like the phone"
    override val authErrorInvalidEmail = "That email does not look right."
    override val authErrorWrongPassword = "Email or password is not right."
    override val authErrorEmailInUse = "There is already an account with this email."
    override val authErrorWeakPassword = "Use at least 6 characters."
    override val authErrorNetwork = "No connection right now. Try again when you are online."
    override val authErrorGeneric = "Something went wrong. Try again."
    override val authSignOut = "Sign out"
    override val authDeleteAccount = "Delete my account and data"
    override val authConsent = "I agree to the Privacy Policy"
    override val authConsentBefore = "I agree to the"
    override val authPrivacyLink = "Privacy Policy"
    override val authConsentRequired = "Please agree to the Privacy Policy to continue."
    override val authSwitchToSignIn = "I already have an account"
    override val authSwitchToSignUp = "Create a new account"
    override val cycleLengthUnknown = "Not set"
    override val periodLengthUnknown = "Not set"
    override val finishSetup = "Finish setup"

    override val goodMorning = "Good morning"
    override val goodAfternoon = "Good afternoon"
    override val goodEvening = "Good evening"
    override val talkToLumi = "Talk to Lumi"
    override val cycleCardTitle = "Your cycle"
    override val estimateOnly = "Estimate only"
    override val estimateNote = "Based on the dates you logged. Not medical advice."
    override val noDataTitle = "No cycle data yet"
    override val noDataBody = "Let's start whenever you're ready. You don't need to know all the details."
    override val addLastPeriod = "Add last period start"
    override val checkInTitle = "How are you feeling?"
    override val checkInSaved = "Saved. I'm here."
    override val suggestionTitle = "Something for today"
    override val takeCare = "Take care of me"
    override val lumiHello = "I'm here. We can take today gently."
    override val checkInPending = "No check-in yet today"
    override fun checkInDone(mood: String) = "Checked in today: $mood"
    override val selfCareToday = "One small thing: five slow breaths, in through the nose, out through the mouth."
    override val careQuickBody = "A minute of slow breathing, right now."
    override val careQuickCta = "Start a minute of breathing"
    override val careQuickDone = "Breathe in for four, hold for four, out for six. Three times, at your own pace."
    override val careDialogClose = "Done"
    override val whyLastPeriod = "Why: the start date anchors every estimate."
    override val whyCycleLength = "Why: the gap from one period to the next is what predicts the next one."
    override val whyPeriodLength = "Why: this tells Lumi when a period has ended."
    override val whyRegularity = "Why: steady cycles make the estimate more trustworthy, and Lumi says so."
    override val whyPersonality = "Why: this sets how Lumi sounds when she talks to you."
    override val careSheetTitle = "A small thing to feel better"
    override val careDone = "Done"
    override val careBreath = "One minute of slow breathing"
    override val careCompress = "Warm compress on your belly"
    override val careStretch = "Five slow stretches"
    override val lumiSheetTitle = "Lumi"
    override val lumiOfflineNote = "Lumi replies from a small offline script for now."
    override val send = "Send"
    override val sayAnything = "Say anything"

    override val moodCalm = "Calm"
    override val moodTired = "Tired"
    override val moodLow = "Low"
    override val moodIrritable = "Irritable"
    override val moodBright = "Bright"

    override val phaseMenstrual = "Period days"
    override val phaseFollicular = "Follicular"
    override val phaseOvulation = "Ovulation"
    override val phaseLuteal = "Luteal"

    override val tabHome = "Home"
    override val tabCycle = "Cycle"
    override val tabNourish = "Nourish"
    override val tabCare = "Care"
    override val tabLumi = "Lumi"

    override val comingSoon = "Coming soon"
    override val cycleComing = "Cycle tracking with predictions, symptoms and history is next."
    override val nourishComing = "The drinks and food library with quantities is next."
    override val nourishSearch = "Search recipes and ingredients"
    override val nourishFilterAll = "All"
    override val nourishFilterQuick = "Under 15 minutes"
    override val nourishFilterFavourites = "Saved"
    override val nourishToday = "For today"
    override val nourishDisliked = "You said you don't like this one."
    override val nourishNoResults = "Nothing here matches that yet. Try a shorter word, or clear the filters."
    override val nourishSaved = "Saved"
    override val nourishSave = "Save"
    override val nourishMinutes = "min"
    override val nourishOpen = "Open"
    override val recipeContains = "Contains"
    override val recipeMayContain = "May contain"
    override val recipeNoneOfThese = "None of the ten allergens Lumi tracks are in this recipe's ingredients. For a severe allergy, read the ingredients yourself."
    override val recipeIngredients = "Ingredients"
    override val recipeSteps = "Steps"
    override val recipeSubstitutions = "If you need to swap something"
    override val recipeOptional = "optional"
    override val recipeStartCooking = "Start cooking"
    override val recipeStepOf = "Step %1\$d of %2\$d"
    override val recipeNext = "Next"
    override val recipeBack = "Back"
    override val recipeKeepAwake = "Keep the screen on"
    override val recipeServings = "serves %1\$d"
    override val recipeAddToList = "Add to shopping list"
    override val recipeAddedToList = "On the list"
    override val kitchenTitle = "What is in the kitchen"
    override val kitchenBody = "Tick what you have and Lumi will show what uses most of it."
    override val kitchenHaveAtHome = "At home"
    override val kitchenPickSomething = "Tick a few things you have at home, and the recipes that use them come up here."
    override val kitchenUses = "uses %1\$d of %2\$d ingredients"
    override val shoppingTitle = "Shopping list"
    override val shoppingEmpty = "Nothing on the list yet. Open a recipe and add its ingredients."
    override val shoppingClearPurchased = "Clear what is already bought"
    override val chatHereWithYou = "here with you"
    override val chatEmptyTitle = "I'm here"
    override val chatEmptyBody = "Say anything, or pick one of these and we start from there."
    override val accountSignOutTitle = "Sign out?"
    override val accountSignOutBody = "You can sign back in at any time. What is on this phone stays on this phone."
    override val accountDeleteTitle = "Delete your account?"
    override val accountDeleteBody = "This deletes your account and everything in it: your cycle records, check-ins, journal, saved recipes and the conversation. It cannot be undone."
    override val accountConfirmSignOut = "Sign out"
    override val accountConfirmDelete = "Delete everything"
    override val careComing = "Self-care, breathing and your private journal are next."
    override val lumiComing = "Lumi's conversations and personality grow here."

    override fun expectedIn(days: Int): String = when (days) {
        0 -> expectedToday()
        1 -> "Period expected in 1 day"
        else -> "Period expected in $days days"
    }

    override fun expectedToday(): String = "Period expected today"

    override fun lateBy(days: Int): String = "A little later than expected ($days days)"

    override fun pmsAround(date: String): String = "PMS window may start around $date"

    override fun cycleLengthLine(days: Int): String = "Cycle length used in the estimate: $days days"

    override fun loggedStart(date: String): String = "Last logged start: $date"

    override fun confidenceHistory(cycles: Int): String =
        if (cycles == 1) "Estimate from 1 earlier cycle" else "Estimate from $cycles earlier cycles"

    override fun confidenceRough(): String = "Rough estimate, not enough history yet"

    override val checkInScreenTitle = "Today's check-in"
    override val checkInOpenFull = "Add symptoms, energy and sleep"
    override val checkInOnlyMoodNeeded = "The mood is the only thing Lumi needs. Everything else can wait."
    override val checkInMoodLabel = "Overall mood"
    override val checkInSymptomsLabel = "Symptoms"
    override val checkInSymptomsHint = "Tap what you feel today. Nothing here is a diagnosis."
    override val checkInSeverityLabel = "How strong"
    override val checkInEnergyLabel = "Energy"
    override val checkInSleepLabel = "Sleep"
    override val checkInNoteLabel = "A note for yourself"
    override val checkInNoteHint = "Optional. Stays on your phone, encrypted."
    override val checkInSave = "Save check-in"
    override val checkInRecentTitle = "Earlier check-ins"
    override val checkInNoneYet = "Nothing saved yet."
    override val checkInLow = "Low"
    override val checkInHigh = "High"
    override val checkInPoor = "Poor"
    override val checkInGood = "Good"

    override fun checkInEditingDate(date: String): String = "Editing $date"

    override fun moodName(mood: Mood): String = when (mood) {
        Mood.CALM -> moodCalm
        Mood.TIRED -> moodTired
        Mood.LOW -> moodLow
        Mood.IRRITABLE -> moodIrritable
        Mood.BRIGHT -> moodBright
    }

    override fun symptomName(symptom: Symptom): String = when (symptom) {
        Symptom.CRAMPS -> "Cramps"
        Symptom.HEADACHE -> "Headache"
        Symptom.BACK_PAIN -> "Back pain"
        Symptom.BLOATING -> "Bloating"
        Symptom.TENDER_BREASTS -> "Tender breasts"
        Symptom.NAUSEA -> "Nausea"
        Symptom.FATIGUE -> "Fatigue"
        Symptom.ACNE -> "Skin breakouts"
        Symptom.CRAVINGS -> "Cravings"
        Symptom.DIZZINESS -> "Dizziness"
        Symptom.INSOMNIA -> "Trouble sleeping"
    }

    override val cycleCalendarTab = "Calendar"
    override val cycleInsightsTab = "Insights"
    override val calendarRecordedLegend = "Recorded"
    override val calendarPredictedLegend = "Predicted"
    override val calendarSymptomsLegend = "Symptoms logged"
    override val calendarThisDay = "This day"
    override val calendarNothingThisDay = "Nothing recorded for this day."
    override val calendarLogStart = "Log a period start here"
    override val calendarEditPeriod = "Edit this period"
    override val calendarPrevMonth = "Previous month"
    override val calendarNextMonth = "Next month"
    override val calendarToday = "Today"
    override val calendarPeriodOpen = "Still open"

    override val periodDetailsTitle = "Period details"
    override val periodStartLabel = "Started"
    override val periodEndLabel = "Ended"
    override val periodEndHint = "Optional. Leave it empty while it is still going."
    override val periodClearDate = "Clear the end date"
    override val periodFlowLabel = "Flow"
    override val periodFlowLight = "Light"
    override val periodFlowMedium = "Medium"
    override val periodFlowHeavy = "Heavy"
    override val periodSpottingLabel = "Spotting"
    override val periodNotesLabel = "A note about this period"
    override val periodSave = "Save period"
    override val periodSaved = "Saved."
    override val periodDelete = "Delete this period"
    override val periodDeleteTitle = "Delete this period?"
    override val periodDeleteBody = "The dates you recorded for this period are removed. Your check-ins stay."
    override val periodDeleteConfirm = "Delete"
    override val periodCancel = "Cancel"
    override val periodEstimateNote = "Changing this does not change the dates you recorded."

    override val insightsHistoryTitle = "Cycle history"
    override val insightsCycleLengthTitle = "Cycle length"
    override val insightsPeriodLengthTitle = "Period length"
    override val insightsSymptomsTitle = "Symptoms you log"
    override val insightsMoodTitle = "Moods"
    override val insightsEnergyTitle = "Energy"
    override val insightsSleepTitle = "Sleep"
    override val insightsNoData = "Not enough records yet. Lumi will not invent a pattern."
    override val insightsMissingDataNote = "A blank day means nothing was recorded, not that nothing happened."
    override val insightsAverage = "Average"
    override val insightsShortestLongest = "Shortest to longest"
    override val insightsNoneLogged = "None logged"
    override val insightsNotEnough = "Fewer than two recorded"

    override fun cycleDaysCount(days: Int): String = if (days == 1) "1 day" else "$days days"

    override fun insightsFromCycles(cycles: Int): String =
        if (cycles == 1) "From 1 earlier cycle" else "From $cycles earlier cycles"

    override fun insightsFromCheckIns(entries: Int): String =
        if (entries == 1) "From 1 check-in" else "From $entries check-ins"

    override fun insightsFromPeriods(periods: Int): String =
        if (periods == 1) "From 1 recorded period" else "From $periods recorded periods"

    override fun insightsTimesLogged(times: Int): String = if (times == 1) "1 day" else "$times days"

    override fun insightsCycleRow(from: String, to: String, days: Int): String =
        "$from to $to, $days days"

    override fun calendarSymptomsOnDay(count: Int): String =
        if (count == 1) "1 symptom logged" else "$count symptoms logged"

    override val privacyTitle = "Privacy and data"
    override val privacyLocalTitle = "What is on this phone"
    override val privacyLocalBody =
        "Your periods, check-ins, journal and conversations are saved here first, and the app works with no internet."
    override val privacyAccountTitle = "What goes to your account"
    override val privacyAccountBody =
        "With an account, your period records, your check-ins and your settings (language, favourites, allergies, your photo) are copied to it, so a new phone can get them back. Your journal, its private notes, the note on a check-in and what Lumi remembers never leave this phone."
    override val privacyAiTitle = "AI replies"
    override val privacyAiBody =
        "When this is on, the message you type is sent to the AI service to write the answer. Nothing else goes with it: no cycle records, no journal, no name. With it off, Lumi answers from its own words and works offline."
    override val privacyBackupTitle = "Backup to your account"
    override val privacyBackupBody =
        "Copies your periods, your check-ins and your settings to your account. Not your journal, and not the notes you write with a check-in: those never leave this phone. Turning it off stops anything new from being copied, and what is already there stays until you delete your account."
    override val privacyBackupNoAccount = "A backup needs an account. Sign in and it can be turned on."
    override val privacyExportTitle = "Export your records"
    override val privacyExportBody =
        "One readable text file with your periods, check-ins and settings, opened in the share sheet so you can keep it or send it. Your journal is not in it: what you wrote there stays on this phone."
    override val privacyExportAction = "Make the file"
    override val privacyExportDone = "The file is ready and the share sheet is open."
    override val privacyExportFailed = "The file could not be made. Nothing changed."
    override val privacyJournalTitle = "Journal entries"
    override val privacyJournalBody = "Each one can be deleted on its own. Deleting cannot be undone."
    override val privacyJournalEmpty = "Your private little space is ready whenever you need it."
    override val privacyDeleteEntry = "Delete"
    override val privacyDeleteEntryTitle = "Delete this entry?"
    override val privacyDeleteEntryBody = "The words in it go for good."
    override val privacyWipeTitle = "Delete all app data"
    override val privacyWipeBody =
        "Every record and every setting on this phone: periods, check-ins, journal, conversation, memories and how the app looks. Your account and the copy on it stay."
    override val privacyWipeAction = "Delete everything on this phone"
    override val privacyWipeDialogTitle = "Delete everything on this phone?"
    override val privacyWipeDialogBody =
        "It cannot be undone, and the app starts again from the beginning. Your account stays, so you can sign back in."
    override val privacyWipeConfirm = "Delete everything"
    override val privacyWipeDone = "Everything on this phone is gone."
    override val privacyWipeFailed = "The delete stopped and some of it is still here. Nothing else changed; try again."

    override fun privacyOnPhone(periods: Int, checkIns: Int, journal: Int): String =
        "On this phone: $periods period records, $checkIns check-ins, $journal journal entries."

    override fun nourishUncheckedAllergies(words: String): String =
        "Lumi cannot check this against recipes yet: $words. Read the ingredients yourself."

    override val libraryTitle = "The library"
    override val libraryIntro =
        "Every article here was checked against a public health source on the date under it. Nothing here is a diagnosis, and none of it replaces a doctor."
    override val libraryAll = "All"
    override val libraryRead = "Read it"
    override val libraryOpenSource = "Open the source"
    override val libraryMissing = "This article is not here any more."
    override val searchTitle = "Search"
    override val searchIntro =
        "One box over your recipes, ingredients, journal, the care ideas and the library. It all runs on this phone."
    override val searchHint = "Type a word"
    override val searchStart = "Start typing, and the results come as you type."
    override val searchNothing = "Nothing matched that. Try a shorter word."
    override val searchOpen = "Open"
    override val searchJournalStays = "Found in your journal, on this phone only."

    override fun libraryReviewed(date: String): String = "Checked on $date"
    override fun librarySource(name: String): String = "Source: $name"
}

object ArabicStrings : LumiStrings {
    override val appName = "لومي"
    override val languageName = "العربية"
    override val memoryTitle = "اللي لومي فاكراه"
    override val periodEditStart = "غيّري تاريخ البداية"
    override val periodStartFuture = "الدورة مش بتبدأ في المستقبل. مفيش حاجة اتغيرت."

    override val welcomeTitle = "أهلاً، أنا لومي."
    override val welcomeBody = "أنا رفيقتك الصغيرة. هساعدك تفهمي دورتك، وتكتشفي وصفات تريّحك، وتاخدي بالك من نفسك."
    override val welcomeStart = "يلا نبدأ"
    override val privacyLine = "مجاني، مفيش إعلانات. جورنالك وملاحظاتك الخاصة مش بيطلعوا من تليفونك."

    override val cycleSetupTitle = "دورتك"
    override val cycleSetupBody = "اكتبي أول يوم لآخر دورة عشان لومي تقدّر اللي جاي. تقدري تتخطي وتضيفيه بعدين."
    override val lastPeriodLabel = "آخر دورة بدأت"
    override val pickDate = "اختاري تاريخ"
    override val averageCycleLabel = "طول الدورة في المتوسط"
    override val periodLengthLabel = "مدة الدورة"
    override val regularityLabel = "دورتك منتظمة؟"
    override val regular = "منتظمة"
    override val irregular = "مش منتظمة"
    override val notSure = "مش متأكدة"
    override val days = "يوم"
    override fun daysCount(days: Int): String = arDays(days)
    override val continueLabel = "كملي"
    override val skipLabel = "تخطي دلوقتي"
    override val backLabel = "رجوع"

    override val prefsTitle = "اللي بتحبيه"
    override val prefsBody = "لومي بترشّح بس اللي بتحبيه فعلاً. الحساسية منفصلة عن اللي مش بتحبيه."
    override val favouritesLabel = "المفضلة"
    override val favouriteDrinks = "مشروبات بتحبيها"
    override val favouriteFoods = "أكل بتحبيه"
    override val dislikesLabel = "مش بحبه"
    override val dietaryLabel = "نظام الأكل"
    override val allergiesLabel = "حساسية"
    override val allergiesHint = "مثلاً: فول سوداني، جمبري"
    override val allergiesScopeNote = "لومي بيتأكد منها على قايمة ثابتة فيها عشرة أنواع، وبيستبعدها من الاقتراحات. أي حاجة برّا القايمة مش بنقدر نتأكد منها لسه."
    override val dietaryVegan = "نباتي"
    override val dietaryVegetarian = "نباتي باللبن"
    override val dietaryDairyFree = "بدون ألبان"
    override val dietaryGlutenFree = "بدون جلوتين"

    override val personalityTitle = "لومي تكون إزاي؟"
    override val gentleTitle = "هادیة"
    override val gentleBody = "كلام لطيف، بدون ضغط."
    override val playfulTitle = "مرحة"
    override val playfulBody = "أخف شوية، وفيها هزار."
    override val balancedTitle = "متوازنة"
    override val balancedBody = "دافية وعلى طول في الموضوع."
    override val talkTitle = "لومي تتكلم إمتى؟"
    override val scheduleMorning = "الصبح"
    override val scheduleAfternoon = "بعد الضهر"
    override val scheduleEvening = "بالليل"
    override val scheduleCustom = "وقت أحدده"
    override val scheduleNone = "مفيش تنبيهات مجدولة"
    override val authCreateTitle = "اعملي حسابك"
    override val authSignInTitle = "أهلاً بيكي تاني"
    override val authEmail = "الإيميل"
    override val authPassword = "الباسورد"
    override val authName = "اسمك"
    override val changePhoto = "اختاري صورة"
    override val removePhoto = "شيل الصورة"
    override val overlayTitle = "لومي بره التطبيق"
    override val overlayBody = "في أيام الدورة، لومي الصغيرة تقعد فوق أي حاجة بتعمليها. دوسي عليها تفتح التطبيق، اسحبيها بعيد عن طريقك، أو اضغطي مطوّل عشان تشيليها لباقي اليوم."
    override val overlayPermissionTitle = "أندرويد محتاج إذنك"
    override val overlayPermissionBody = "عشان تقعد فوق التطبيقات التانية، أندرويد بيطلب إذن \"العرض فوق التطبيقات التانية\". لومي بتستخدمه للفقاعة دي بس، وفي أيام الدورة بس. تقدري تقفليه من هنا في أي وقت."
    override val overlayPermissionOpen = "افتحي الإعداد"
    override val overlayPermissionDeclined = "لسه مفيش إذن. لومي هتفضل جوه التطبيق لحد ما تسمحي."
    override val overlayPermissionCannotOpen = "التليفون ده مش بيفتح شاشة الإعداد دي. افتحي الإعدادات بنفسك، وبعدين التطبيقات، وبعدين لومي، وفعّلي «الظهور فوق التطبيقات» (بعض التليفونات بتسميها «العرض فوق التطبيقات التانية»)."
    override val overlayOn = "شغّال"
    override val overlayOff = "مقفول"
    override val chatPlaceholder = "قولي أي حاجة"
    override val chatSend = "ابعتي"
    override val chatTyping = "لومي بتكتب…"
    override val chatStart = "اتكلمي مع لومي"
    override val chatTopicsTitle = "أو ابدئي بواحدة من دول"
    override val chatEmpty = "لسه مفيش كلام. لومي هتبدأ، أو ابدئي أنتي."
    override val chatToday = "النهاردة"
    override val notifTitle = "السؤال عليكي"
    override val notifEnable = "خلّي لومي تسأل عليكي"
    override val notifTimes = "هتسلّم امتى"
    override val notifQuiet = "ساعات الهدوء"
    override val notifQuietValue = "١٠ مساءً لحد ٨ صباحًا"
    override val notifPrivacy = "خلي المعاينة خاصة"
    override val notifPrivacyBody = "الإشعار بيقول بس إن لومي بتسأل عليكي. مفيش أي حاجة عن الدورة أو الأعراض على شاشة القفل."
    override val notifAdaptive = "خلي لومي تتأقلم"
    override val notifAdaptiveBody = "لو بتتجاهلي وقت معين دايمًا، هتبطل تستخدمه. ولو بتردي الصبح، هتعتمد على الصبح."
    override val notifAi = "خلي لومي تستخدم الذكاء الاصطناعي في الردود"
    override val notifAiBody = "مقفول: لومي بترد بكلامها وبشتغل من غير نت. مفتوح: الردود الإنجليزية بتيجي من كلاودفلير ومحتاجة نت، والردود العربية تفضل بكلام لومي نفسها. يومياتك مش بتتبعت."
    override val notifOpen = "السؤال عليكي"
    override val authNameHint = "عشان لومي تنادي عليكي بيه"
    override val authSignUp = "إنشاء الحساب"
    override val authSignIn = "تسجيل الدخول"
    override val authForgot = "نسيتي الباسورد؟"
    override val authResetSent = "بعتنالك لينك على الإيميل تغيّري منه الباسورد."
    override val authVerifyNotice = "بعتنالك إيميل تأكيد. أكديه لما تقدري."
    override val authVerifyTitle = "فاضل خطوة واحدة"
    override val authVerifyBody = "الحساب اتعمل، بس الإيميل لسه مش متأكد. افتحي اللينك اللي بعتناه على"
    override val authVerifyResend = "ابعتيلي الإيميل تاني"
    override val authVerifyResent = "بعتناه تاني. بصي في الإنبوكس، وفي السبام كمان."
    override val authVerifyCheck = "أنا أكدت الإيميل"
    override val authVerifyStillUnconfirmed = "لسه مش متأكد. اللينك ساعات بياخد دقيقة."
    override val authVerifySignOut = "أدخل بحساب تاني"
    override val accountTitle = "حسابي"
    override val accountLanguage = "اللغة"
    override val accountStyle = "لومي بتكلمك إزاي"
    override val styleGentle = "هادية"
    override val stylePlayful = "مرحة"
    override val accountTheme = "الشكل"
    override val themeLight = "فاتح"
    override val themeDark = "غامق"
    override val themeSystem = "زي التليفون"
    override val authErrorInvalidEmail = "الإيميل شكله مش مظبوط."
    override val authErrorWrongPassword = "الإيميل أو الباسورد مش مظبوط."
    override val authErrorEmailInUse = "في حساب بالفعل بالإيميل ده."
    override val authErrorWeakPassword = "الباسورد لازم ٦ حروف على الأقل."
    override val authErrorNetwork = "مفيش اتصال دلوقتي. جرّبي لما ترجع الشبكة."
    override val authErrorGeneric = "حصلت مشكلة. جرّبي تاني."
    override val authSignOut = "تسجيل الخروج"
    override val authDeleteAccount = "احذفي حسابي وبياناتي"
    override val authConsent = "أوافق على سياسة الخصوصية"
    override val authConsentBefore = "أوافق على"
    override val authPrivacyLink = "سياسة الخصوصية"
    override val authConsentRequired = "لازم توافقي على سياسة الخصوصية عشان تكملي."
    override val authSwitchToSignIn = "عندي حساب بالفعل"
    override val authSwitchToSignUp = "أعمل حساب جديد"
    override val cycleLengthUnknown = "مش محدد"
    override val periodLengthUnknown = "مش محدد"
    override val finishSetup = "خلصت الإعداد"

    override val goodMorning = "صباح الخير"
    override val goodAfternoon = "مساء الخير"
    override val goodEvening = "مساء الخير"
    override val talkToLumi = "اتكلمي مع لومي"
    override val cycleCardTitle = "دورتك"
    override val estimateOnly = "تقدير مبدئي"
    override val estimateNote = "على حسب التواريخ اللي سجلتيها. مش نصيحة طبية."
    override val noDataTitle = "لسه مفيش بيانات دورة"
    override val noDataBody = "يلا نبدأ وقت ما تحبي. مش محتاجة تعرفي كل التفاصيل."
    override val addLastPeriod = "أضيفي بداية آخر دورة"
    override val checkInTitle = "حاسة بإيه النهاردة؟"
    override val checkInSaved = "اتسجل. أنا هنا."
    override val suggestionTitle = "حاجة النهاردة"
    override val takeCare = "دلّعيني"
    override val lumiHello = "أنا هنا. ناخد النهاردة بهدوء."
    override val checkInPending = "لسه مفيش تسجيل النهاردة"
    override fun checkInDone(mood: String) = "سجّلتي النهاردة: $mood"
    override val selfCareToday = "حاجة صغيرة: خمس أنفاس ببطء، شهيق من الأنف وزفير من البق."
    override val careQuickBody = "دقيقة تنفّس ببطء، دلوقتي."
    override val careQuickCta = "ابدئي دقيقة تنفّس"
    override val careQuickDone = "شهيق لأربعة، حبس لأربعة، زفير لستة. تلات مرات، على راحتك."
    override val careDialogClose = "خلصت"
    override val whyLastPeriod = "ليه: تاريخ البداية هو أساس كل تقدير."
    override val whyCycleLength = "ليه: المدة بين دورة والتانية هي اللي بتوقّع الجاية."
    override val whyPeriodLength = "ليه: ده اللي بيقول للومي الدورة خلصت إمتى."
    override val whyRegularity = "ليه: الدورات المنتظمة بتخلي التقدير أوثق، ولومي بتقولك كده."
    override val whyPersonality = "ليه: ده اللي بيحدد إزاي لومي بتتكلم معاكي."
    override val careSheetTitle = "حاجة صغيرة تخليكي أحسن"
    override val careDone = "عملتها"
    override val careBreath = "دقيقة تنفس بطيء"
    override val careCompress = "كمادة دافية على بطنك"
    override val careStretch = "خمس حركات استرتش هادية"
    override val lumiSheetTitle = "لومي"
    override val lumiOfflineNote = "ردود لومي من نص صغير أوفلاين دلوقتي."
    override val send = "ابعتي"
    override val sayAnything = "اكتبي أي حاجة"

    override val moodCalm = "هادیة"
    override val moodTired = "تعبانة"
    override val moodLow = "مكتئبة"
    override val moodIrritable = "متنرفزة"
    override val moodBright = "منورة"

    override val phaseMenstrual = "أيام الدورة"
    override val phaseFollicular = "بعد الدورة"
    override val phaseOvulation = "أيام التبويض"
    override val phaseLuteal = "قبل الدورة"

    override val tabHome = "الرئيسية"
    override val tabCycle = "الدورة"
    override val tabNourish = "أكل وشرب"
    override val tabCare = "اهتمام"
    override val tabLumi = "لومي"

    override val comingSoon = "قريباً"
    override val cycleComing = "تتبع الدورة بالتنبؤ والأعراض والسجل هو الخطوة الجاية."
    override val nourishComing = "مكتبة المشروبات والأكل بالكميات هي الخطوة الجاية."
    override val nourishSearch = "دوّري على أكلة أو مكوّن"
    override val nourishFilterAll = "الكل"
    override val nourishFilterQuick = "أقل من ربع ساعة"
    override val nourishFilterFavourites = "المحفوظ"
    override val nourishToday = "لليوم"
    override val nourishDisliked = "إنتي قلتيللي إنك ما بتحبيهوش."
    override val nourishNoResults = "مفيش حاجة بتطابق ده لسه. جرّبي كلمة أقصر، أو شيلي الفلاتر."
    override val nourishSaved = "محفوظ"
    override val nourishSave = "احفظي"
    override val nourishMinutes = "دقيقة"
    override val nourishOpen = "افتحي"
    override val recipeContains = "فيه"
    override val recipeMayContain = "ممكن يكون فيه"
    override val recipeNoneOfThese = "مفيش حاجة من العشرة اللي لومي بيتابعها في مكونات الوصفة دي. لو حساسيتك شديدة، اقري المكونات بنفسك."
    override val recipeIngredients = "المقادير"
    override val recipeSteps = "الخطوات"
    override val recipeSubstitutions = "لو محتاجة تبدلي حاجة"
    override val recipeOptional = "اختياري"
    override val recipeStartCooking = "ابدئي الطبخ"
    override val recipeStepOf = "خطوة %1\$d من %2\$d"
    override val recipeNext = "اللي بعدها"
    override val recipeBack = "اللي قبلها"
    override val recipeKeepAwake = "خلي الشاشة منوّرة"
    override val recipeServings = "بتكفي %1\$d"
    override val recipeAddToList = "ضيفي لقائمة المشتريات"
    override val recipeAddedToList = "بقت على القائمة"
    override val kitchenTitle = "اللي في المطبخ"
    override val kitchenBody = "علّمي على اللي عندك، ولومي هتوريكي اللي بيستخدم أكتر حاجة منه."
    override val kitchenHaveAtHome = "الموجود"
    override val kitchenPickSomething = "علّمي على كام حاجة عندك في البيت، والوصفات اللي بتستخدمها هتظهر هنا."
    override val kitchenUses = "بيستخدم %1\$d من %2\$d مقادير"
    override val shoppingTitle = "قائمة المشتريات"
    override val shoppingEmpty = "مفيش حاجة على القائمة لسه. افتحي وصفة وضيفي مقاديرها."
    override val shoppingClearPurchased = "شيلي اللي اتشترى"
    override val chatHereWithYou = "معاكي"
    override val chatEmptyTitle = "أنا معاكي"
    override val chatEmptyBody = "قوليلي أي حاجة، أو اختاري واحدة من دول ونبدأ منها."
    override val accountSignOutTitle = "تسجيل الخروج؟"
    override val accountSignOutBody = "تقدري تدخلي تاني في أي وقت. اللي على التليفون ده بيفضل عليه."
    override val accountDeleteTitle = "تحذفي حسابك؟"
    override val accountDeleteBody = "ده بيمسح حسابك وكل اللي فيه: سجل الدورة، والتسجيلات، والمذكرات، والوصفات المحفوظة، والكلام. ومش هينفع نرجّعه تاني."
    override val accountConfirmSignOut = "تسجيل الخروج"
    override val accountConfirmDelete = "امسحي كل حاجة"
    override val careComing = "الاهتمام بالنفس والتنفس والمذكرات الخاصة هي الخطوة الجاية."
    override val lumiComing = "كلام لومي وشخصيتها هيكبروا هنا."

    // Arabic number agreement and Arabic-Indic digits for counted nouns.
    private fun arNum(n: Int): String =
        n.toString().map { d -> if (d in '0'..'9') '\u0660' + (d - '0') else d }.joinToString("")

    private fun arDays(n: Int): String = when {
        n == 1 -> "يوم"
        n == 2 -> "يومين"
        n in 3..10 -> "${arNum(n)} أيام"
        else -> "${arNum(n)} يومًا"
    }

    private fun arCycles(n: Int): String = when {
        n == 1 -> "دورة واحدة"
        n == 2 -> "دورتين"
        n in 3..10 -> "${arNum(n)} دورات"
        else -> "${arNum(n)} دورة"
    }

    override fun expectedIn(days: Int): String = when (days) {
        0 -> expectedToday()
        1 -> "الدورة متوقعة بكرة"
        2 -> "الدورة متوقعة بعد يومين"
        else -> "الدورة متوقعة بعد ${arDays(days)}"
    }

    override fun expectedToday(): String = "الدورة متوقعة النهاردة"

    override fun lateBy(days: Int): String = "متأخرة شوية عن المتوقع (${arDays(days)})"

    override fun pmsAround(date: String): String = "أعراض ما قبل الدورة ممكن تبدأ حوالي $date"

    override fun cycleLengthLine(days: Int): String = "طول الدورة المستخدم في التقدير: ${arDays(days)}"

    override fun loggedStart(date: String): String = "آخر بداية مسجلة: $date"

    override fun confidenceHistory(cycles: Int): String = "تقدير من ${arCycles(cycles)} سابقة"

    override fun confidenceRough(): String = "تقدير تقريبي، لسه مفيش سجل كفاية"

    override val checkInScreenTitle = "تسجيل النهاردة"
    override val checkInOpenFull = "أعراض وطاقة ونوم"
    override val checkInOnlyMoodNeeded = "لومي محتاجة مزاجك بس. الباقي ممكن يستنى."
    override val checkInMoodLabel = "المزاج العام"
    override val checkInSymptomsLabel = "أعراض"
    override val checkInSymptomsHint = "دوسي على اللي حاسّة بيه النهاردة. مفيش هنا تشخيص."
    override val checkInSeverityLabel = "قد إيه؟"
    override val checkInEnergyLabel = "الطاقة"
    override val checkInSleepLabel = "النوم"
    override val checkInNoteLabel = "ملاحظة لنفسك"
    override val checkInNoteHint = "اختياري. بتفضل على تليفونك، مشفّرة."
    override val checkInSave = "احفظي"
    override val checkInRecentTitle = "تسجيلات سابقة"
    override val checkInNoneYet = "لسه مفيش حاجة محفوظة."
    override val checkInLow = "قليلة"
    override val checkInHigh = "كتير"
    override val checkInPoor = "وحش"
    override val checkInGood = "كويس"

    override fun checkInEditingDate(date: String): String = "بتعدّلي $date"

    override fun moodName(mood: Mood): String = when (mood) {
        Mood.CALM -> moodCalm
        Mood.TIRED -> moodTired
        Mood.LOW -> moodLow
        Mood.IRRITABLE -> moodIrritable
        Mood.BRIGHT -> moodBright
    }

    override fun symptomName(symptom: Symptom): String = when (symptom) {
        Symptom.CRAMPS -> "مغص"
        Symptom.HEADACHE -> "صداع"
        Symptom.BACK_PAIN -> "ألم في الضهر"
        Symptom.BLOATING -> "انتفاخ"
        Symptom.TENDER_BREASTS -> "حساسية في الصدر"
        Symptom.NAUSEA -> "غثيان"
        Symptom.FATIGUE -> "تعب"
        Symptom.ACNE -> "حبوب في البشرة"
        Symptom.CRAVINGS -> "رغبة في الحلو"
        Symptom.DIZZINESS -> "دوخة"
        Symptom.INSOMNIA -> "صعوبة في النوم"
    }

    override val cycleCalendarTab = "التقويم"
    override val cycleInsightsTab = "قراءة"
    override val calendarRecordedLegend = "مسجل"
    override val calendarPredictedLegend = "متوقع"
    override val calendarSymptomsLegend = "أعراض مسجلة"
    override val calendarThisDay = "اليوم ده"
    override val calendarNothingThisDay = "مفيش حاجة مسجلة في اليوم ده."
    override val calendarLogStart = "سجّلي بداية دورة هنا"
    override val calendarEditPeriod = "عدّلي الدورة دي"
    override val calendarPrevMonth = "الشهر اللي فات"
    override val calendarNextMonth = "الشهر الجاي"
    override val calendarToday = "النهاردة"
    override val calendarPeriodOpen = "لسه مفتوحة"

    override val periodDetailsTitle = "تفاصيل الدورة"
    override val periodStartLabel = "بدأت"
    override val periodEndLabel = "خلصت"
    override val periodEndHint = "اختياري. سيبيه فاضي طول ما هي مستمرة."
    override val periodClearDate = "امسحي تاريخ الخلاص"
    override val periodFlowLabel = "كمية الدم"
    override val periodFlowLight = "خفيف"
    override val periodFlowMedium = "متوسط"
    override val periodFlowHeavy = "غزير"
    override val periodSpottingLabel = "تنقيط"
    override val periodNotesLabel = "ملاحظة عن الدورة دي"
    override val periodSave = "احفظي الدورة"
    override val periodSaved = "اتحفظت."
    override val periodDelete = "امسحي الدورة دي"
    override val periodDeleteTitle = "تمسحي الدورة دي؟"
    override val periodDeleteBody = "التواريخ اللي سجلتيها للدورة دي هتتشال. تسجيلاتك اليومية هتفضل."
    override val periodDeleteConfirm = "امسحي"
    override val periodCancel = "إلغاء"
    override val periodEstimateNote = "التعديل هنا مش بيغيّر التواريخ اللي سجلتيها."

    override val insightsHistoryTitle = "سجل الدورات"
    override val insightsCycleLengthTitle = "طول الدورة"
    override val insightsPeriodLengthTitle = "مدة الدورة"
    override val insightsSymptomsTitle = "الأعراض اللي بتسجليها"
    override val insightsMoodTitle = "المزاج"
    override val insightsEnergyTitle = "الطاقة"
    override val insightsSleepTitle = "النوم"
    override val insightsNoData = "لسه مفيش سجل كفاية. لومي مش هتخترع نمط."
    override val insightsMissingDataNote = "اليوم الفاضي معناه إن مفيش تسجيل، مش إن مفيش حاجة حصلت."
    override val insightsAverage = "المتوسط"
    override val insightsShortestLongest = "الأقصر للأطول"
    override val insightsNoneLogged = "مفيش مسجل"
    override val insightsNotEnough = "أقل من مرتين مسجلين"

    override fun cycleDaysCount(days: Int): String = arDays(days)

    override fun insightsFromCycles(cycles: Int): String = "من ${arCycles(cycles)} سابقة"

    override fun insightsFromCheckIns(entries: Int): String = "من ${arNum(entries)} تسجيل"

    override fun insightsFromPeriods(periods: Int): String = "من ${arNum(periods)} دورة مسجلة"

    override fun insightsTimesLogged(times: Int): String = arDays(times)

    override fun insightsCycleRow(from: String, to: String, days: Int): String =
        "$from إلى $to · ${arDays(days)}"

    override fun calendarSymptomsOnDay(count: Int): String = "أعراض مسجلة: ${arNum(count)}"

    override val privacyTitle = "الخصوصية والبيانات"
    override val privacyLocalTitle = "اللي على التليفون"
    override val privacyLocalBody =
        "دورتك وتسجيلاتك وجورنالك وكلامك محفوظين هنا الأول، والتطبيق شغال من غير نت."
    override val privacyAccountTitle = "اللي بيروح لحسابك"
    override val privacyAccountBody =
        "لو عندك حساب، سجلات الدورة والتسجيلات اليومية وإعداداتك (اللغة، المفضلات، الحساسية، صورتك) بتتنسخ عليه عشان تقدري ترجعيها على تليفون جديد. الجورنال والملاحظات الخاصة وملاحظة أي تسجيل وحاجات لومي اللي فاكرها مش بيطلعوا من التليفون ده."
    override val privacyAiTitle = "ردود الذكاء الاصطناعي"
    override val privacyAiBody =
        "لما يكون مفتوح، الرسالة اللي بتكتبيها بتروح لخدمة الذكاء الاصطناعي تكتب الرد. مش بيروح معاها حاجة تانية: لا سجلات دورة، ولا جورنال، ولا اسم. ولما يكون مقفول، لومي بيرد من كلامه هو وشغال من غير نت."
    override val privacyBackupTitle = "نسخة احتياطية على حسابك"
    override val privacyBackupBody =
        "بتنسخ دوراتك وتسجيلاتك وإعداداتك على حسابك. الجورنال مش بيتنسخ، ولا الملاحظات اللي بتكتبيها مع التسجيل: دول مش بيطلعوا من التليفون أبدًا. لو قفلتيها، مفيش حاجة جديدة بتتنسخ، واللي موجود بيفضل لحد ما تمسحي حسابك."
    override val privacyBackupNoAccount = "النسخة الاحتياطية محتاجة حساب. سجلي دخول وهيشتغل."
    override val privacyExportTitle = "صدّري سجلاتك"
    override val privacyExportBody =
        "ملف واحد مقروء فيه دوراتك وتسجيلاتك وإعداداتك، بيتفتح في قائمة المشاركة تحفظيه أو تبعتيبه. الجورنال مش جواه: كلامك فيه بيفضل على تليفونك."
    override val privacyExportAction = "اعملي الملف"
    override val privacyExportDone = "الملف جاهز وقائمة المشاركة اتفتحت."
    override val privacyExportFailed = "الملف مطلعش. مفيش حاجة اتغيرت."
    override val privacyJournalTitle = "صفحات الجورنال"
    override val privacyJournalBody = "كل صفحة تروح لوحدها، والمسح مش بيرجع."
    override val privacyJournalEmpty = "مكانك الخاص جاهز وقت ما تحتاجيه."
    override val privacyDeleteEntry = "امسحي"
    override val privacyDeleteEntryTitle = "تمسحي الصفحة دي؟"
    override val privacyDeleteEntryBody = "الكلام اللي فيها بيروح خالص."
    override val privacyWipeTitle = "امسحي كل بيانات التطبيق"
    override val privacyWipeBody =
        "كل سجل وكل إعداد على التليفون: الدورة، التسجيلات، الجورنال، الكلام، الذكريات، وشكل التطبيق. حسابك والنسخة اللي عليه بيفضلوا."
    override val privacyWipeAction = "امسحي كل حاجة على التليفون"
    override val privacyWipeDialogTitle = "تمسحي كل حاجة على التليفون؟"
    override val privacyWipeDialogBody =
        "المسح مش بيرجع، والتطبيق هيبدأ من الأول. حسابك بيفضل، فتقدري تدخلي تاني."
    override val privacyWipeConfirm = "امسحي كل حاجة"
    override val privacyWipeDone = "كل حاجة على التليفون اتمسحت."
    override val privacyWipeFailed = "المسح وقف وفي حاجة لسه موجودة. مفيش حاجة تانية اتغيرت، وجرّبي تاني."

    override fun privacyOnPhone(periods: Int, checkIns: Int, journal: Int): String =
        "على التليفون: ${arNum(periods)} سجل دورة، ${arNum(checkIns)} تسجيل يومي، ${arNum(journal)} صفحة جورنال."

    override fun nourishUncheckedAllergies(words: String): String =
        "لومي مش قادر يتأكد من ده على الوصفات لسه: $words. اقري المكونات بنفسك."

    override val libraryTitle = "المكتبة"
    override val libraryIntro =
        "كل مقال هنا اتأكد من مصدر صحة عامة، والتاريخ اللي تحته هو تاريخ المراجعة. مفيش هنا تشخيص، ومفيش حاجة بتغني عن دكتورة."
    override val libraryAll = "الكل"
    override val libraryRead = "اقري"
    override val libraryOpenSource = "افتحي المصدر"
    override val libraryMissing = "المقال ده مش موجود هنا خلاص."
    override val searchTitle = "بحث"
    override val searchIntro =
        "خانة واحدة بتدوّر في وصفاتك ومكوناتها، ويومياتك، وأفكار الراحة، والمكتبة. كله بيشتغل على التليفون ده."
    override val searchHint = "اكتبي كلمة"
    override val searchStart = "ابدئي تكتبي، والنتايج بتيجي وإنتي بتكتبي."
    override val searchNothing = "مفيش حاجة طابقت. جرّبي كلمة أقصر."
    override val searchOpen = "افتحي"
    override val searchJournalStays = "النتيجة دي من يومياتك، على التليفون ده بس."

    override fun libraryReviewed(date: String): String = "اتأكد في $date"
    override fun librarySource(name: String): String = "المصدر: $name"
}
