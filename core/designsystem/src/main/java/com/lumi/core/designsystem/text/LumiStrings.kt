package com.lumi.core.designsystem.text

interface LumiStrings {
    val appName: String
    val languageName: String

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
    val authNameHint: String
    val authSignUp: String
    val authSignIn: String
    val authForgot: String
    val authResetSent: String
    val authVerifyNotice: String
    val authErrorInvalidEmail: String
    val authErrorWrongPassword: String
    val authErrorEmailInUse: String
    val authErrorWeakPassword: String
    val authErrorNetwork: String
    val authErrorGeneric: String
    val authSignOut: String
    val authDeleteAccount: String
    val authConsent: String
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
}

object EnglishStrings : LumiStrings {
    override val appName = "Lumi"
    override val languageName = "English"

    override val welcomeTitle = "Hi! I'm Lumi."
    override val welcomeBody =
        "I'm your little companion. I'll help you understand your cycle, discover comforting recipes, and take care of yourself."
    override val welcomeStart = "Let's get started"
    override val privacyLine = "Free, no ads. Your records stay on this phone."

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
    override val allergiesLabel = "Allergies (always avoided)"
    override val allergiesHint = "e.g. peanuts, shellfish"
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
    override val authNameHint = "So Lumi can call you by it"
    override val authSignUp = "Create account"
    override val authSignIn = "Sign in"
    override val authForgot = "Forgot password?"
    override val authResetSent = "Check your email for a reset link."
    override val authVerifyNotice = "We sent you a confirmation email. Confirm it when you can."
    override val authErrorInvalidEmail = "That email does not look right."
    override val authErrorWrongPassword = "Email or password is not right."
    override val authErrorEmailInUse = "There is already an account with this email."
    override val authErrorWeakPassword = "Use at least 6 characters."
    override val authErrorNetwork = "No connection right now. Try again when you are online."
    override val authErrorGeneric = "Something went wrong. Try again."
    override val authSignOut = "Sign out"
    override val authDeleteAccount = "Delete my account and data"
    override val authConsent = "I agree to the Privacy Policy"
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
    override val noDataBody = "Lumi won't guess. Start whenever you're ready."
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

    override fun cycleLengthLine(days: Int): String = "Cycle used: $days days"

    override fun loggedStart(date: String): String = "Last logged start: $date"

    override fun confidenceHistory(cycles: Int): String =
        if (cycles == 1) "Estimate from 1 earlier cycle" else "Estimate from $cycles earlier cycles"

    override fun confidenceRough(): String = "Rough estimate, not enough history yet"
}

object ArabicStrings : LumiStrings {
    override val appName = "لومي"
    override val languageName = "العربية"

    override val welcomeTitle = "أهلاً، أنا لومي."
    override val welcomeBody = "أنا رفيقتك الصغيرة. هساعدك تفهمي دورتك، وتكتشفي وصفات تريّحك، وتاخدي بالك من نفسك."
    override val welcomeStart = "يلا نبدأ"
    override val privacyLine = "مجاني، مفيش إعلانات. بياناتك على تليفونك."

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
    override val allergiesLabel = "حساسية (بتتجنب دايماً)"
    override val allergiesHint = "مثلاً: فول سوداني، جمبري"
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
    override val authNameHint = "عشان لومي تنادي عليكي بيه"
    override val authSignUp = "إنشاء الحساب"
    override val authSignIn = "تسجيل الدخول"
    override val authForgot = "نسيتي الباسورد؟"
    override val authResetSent = "بعتنالك لينك على الإيميل تغيّري منه الباسورد."
    override val authVerifyNotice = "بعتنالك إيميل تأكيد. أكديه لما تقدري."
    override val authErrorInvalidEmail = "الإيميل شكله مش مظبوط."
    override val authErrorWrongPassword = "الإيميل أو الباسورد مش مظبوط."
    override val authErrorEmailInUse = "في حساب بالفعل بالإيميل ده."
    override val authErrorWeakPassword = "الباسورد لازم ٦ حروف على الأقل."
    override val authErrorNetwork = "مفيش اتصال دلوقتي. جرّبي لما ترجع الشبكة."
    override val authErrorGeneric = "حصلت مشكلة. جرّبي تاني."
    override val authSignOut = "تسجيل الخروج"
    override val authDeleteAccount = "احذفي حسابي وبياناتي"
    override val authConsent = "أوافق على سياسة الخصوصية"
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
    override val noDataBody = "لومي مش هتخمّن. ابدئي وقت ما تحبي."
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

    override fun cycleLengthLine(days: Int): String = "طول الدورة المستخدم: ${arDays(days)}"

    override fun loggedStart(date: String): String = "آخر بداية مسجلة: $date"

    override fun confidenceHistory(cycles: Int): String = "تقدير من ${arCycles(cycles)} سابقة"

    override fun confidenceRough(): String = "تقدير تقريبي، لسه مفيش سجل كفاية"
}
