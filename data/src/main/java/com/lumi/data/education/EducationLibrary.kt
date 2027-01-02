package com.lumi.data.education

import com.lumi.domain.education.Article
import com.lumi.domain.education.ArticleCategory
import java.time.LocalDate

/**
 * The educational library.
 *
 * Two rules hold every article here: it is dated and it names where its facts come from, and it
 * never tells her what will happen to her body. Where a symptom could mean something serious,
 * the article says to ask a doctor instead of reassuring her.
 *
 * The sources are public health bodies, not blogs. The links are the pages the wording was
 * checked against.
 */
object EducationLibrary {

    private val reviewed = LocalDate.of(2026, 12, 30)

    private const val NHS_PERIODS = "https://www.nhs.uk/conditions/periods/"
    private const val NHS_PMS = "https://www.nhs.uk/conditions/pre-menstrual-syndrome/"
    private const val ACOG_CYCLE = "https://www.acog.org/womens-health/faqs/abnormal-uterine-bleeding"
    private const val NHS_SLEEP = "https://www.nhs.uk/live-well/sleep-and-tiredness/"
    private const val NHS_EATWELL = "https://www.nhs.uk/live-well/eat-well/"
    private const val NHS_MENTAL = "https://www.nhs.uk/mental-health/"
    private const val NHS_HEAVY = "https://www.nhs.uk/conditions/heavy-periods/"

    val articles: List<Article> = listOf(
        Article(
            id = "pms-what-it-is",
            category = ArticleCategory.PMS,
            titleEn = "What PMS is, and what it is not",
            titleAr = "إيه هو الدورة السابقة للحيض، وإيه اللي مش منه",
            paragraphsEn = listOf(
                "PMS is the name for the physical and emotional changes some people notice in the week or two before a period. It is common, and it is not a sign that something is wrong with you.",
                "The usual ones are bloating, tender breasts, headaches, tiredness, irritability and low mood. They usually ease once the period starts.",
                "PMS is not the same as a mood disorder, and it is not something you have to push through quietly. If the days before your period make it hard to work, study or be around people, that is worth telling a doctor about.",
                "There is no single test for PMS. A doctor usually asks you to note your symptoms over two or three cycles, which is exactly what the check-in here is for."
            ),
            paragraphsAr = listOf(
                "الدورة السابقة للحيض هي اسم التغيرات الجسدية والنفسية اللي بعض الناس بيلاحظوها في الأسبوع أو الأسبوعين اللي قبل الدورة. شائعة، ومش معناها إن فيك حاجة غلط.",
                "أشهرها انتفاخ، ووجع في الصدر، وصداع، وتعب، وتوتر، ومزاج واطي. وبتخف عادةً لما الدورة تبدأ.",
                "الدورة السابقة للحيض مش اضطراب نفسي، ومش حاجة لازم تتحمليها في صمت. لو الأيام اللي قبل الدورة بتصعّب عليكي الشغل أو الدراسة أو القعدة مع الناس، ده يستاهل تقوليه لدكتورة.",
                "مفيش تحليل واحد بيحددها. الدكتورة بتطلب منك تسجّلي الأعراض على دورتين أو تلاتة، وده بالظبط اللي التسجيل اليومي هنا معمول عشانه."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS",
            sourceUrl = NHS_PMS
        ),
        Article(
            id = "pms-pain",
            category = ArticleCategory.PMS,
            titleEn = "Cramps: what usually helps",
            titleAr = "التقلصات: إيه اللي بيساعد عادةً",
            paragraphsEn = listOf(
                "Period cramps are the muscles of the womb tightening. They are common in the first days and usually ease within two or three days.",
                "Warmth on the belly, gentle movement, enough water and rest are the things most often suggested first. None of them is a treatment, and none works for everyone.",
                "Painkillers that many people use for period pain are available from a pharmacist; ask which one suits you, especially if you take anything else or have a stomach condition.",
                "Pain that stops you living normally, pain that gets worse cycle after cycle, or pain with fever or very heavy bleeding is not something to sit with. Ask a doctor."
            ),
            paragraphsAr = listOf(
                "تقلصات الدورة هي عضلات الرحم وهي بتقبض. شائعة في الأيام الأولى وبتخف عادةً في يومين تلاتة.",
                "الدفا على البطن، والحركة الهادية، وشرب مية كفاية، والراحة، دي أول حاجات بتتقال عادةً. مفيش واحدة فيهم علاج، ومفيش واحدة بتنفع مع الكل.",
                "مسكنات الألم اللي ناس كتير بتستخدمها لتقلصات الدورة موجودة في الصيدلية؛ اسألي الصيدلي إيه المناسب ليكي، خصوصًا لو بتاخدي دوا تاني أو عندك مشكلة في المعدة.",
                "ألم يمنعك تعيشي يومك عادي، أو ألم بيزيد دورة ورا دورة، أو ألم معاه حرارة أو نزيف شديد جدًا، ده مش حاجة تقعدي معاها. اسألي دكتورة."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS",
            sourceUrl = NHS_PERIODS
        ),
        Article(
            id = "cycle-basics",
            category = ArticleCategory.CYCLE_BASICS,
            titleEn = "How a cycle is counted",
            titleAr = "الدورة بتتحسب إزاي",
            paragraphsEn = listOf(
                "A cycle is counted from the first day of one period to the first day of the next. Day one is the first day of real bleeding, not spotting.",
                "A cycle between 21 and 35 days is usually described as regular. Cycles outside that, or ones that change a lot month to month, are worth a conversation with a doctor rather than a worry in private.",
                "The length of a cycle is not a measure of health on its own, and it is not a countdown. It moves with sleep, stress, travel and illness.",
                "An estimate in an app is a guess from what you recorded. It is not a diagnosis and it cannot confirm when a period will start."
            ),
            paragraphsAr = listOf(
                "الدورة بتتحسب من أول يوم في دورة لأول يوم في اللي بعدها. اليوم الأول هو أول يوم نزيف حقيقي، مش تنقيط.",
                "الدورة اللي بين ٢١ و٣٥ يوم بتتوصف عادةً إنها منتظمة. اللي برّا المدى ده، أو اللي بتتغير كتير من شهر لشهر، تستاهل كلام مع دكتورة مش قلق لوحدك.",
                "طول الدورة مش مقياس للصحة لوحده، ومش عدّاد تنازلي. بيتحرك مع النوم والضغط والسفر والتعب.",
                "التقدير في التطبيق تخمين من اللي سجلتيه. مش تشخيص، ومش بيأكد إمتى الدورة هتبدأ."
            ),
            reviewedOn = reviewed,
            sourceName = "ACOG",
            sourceUrl = ACOG_CYCLE
        ),
        Article(
            id = "cycle-irregular",
            category = ArticleCategory.CYCLE_BASICS,
            titleEn = "When cycles are irregular",
            titleAr = "لما الدورة تكون غير منتظمة",
            paragraphsEn = listOf(
                "Irregular does not mean broken. Many people have cycles that move by a few days, and some have longer gaps between them.",
                "Things that commonly shift a cycle: sleep changes, weight change, intense training, stress, thyroid problems and some medicines.",
                "If your periods stop for three months or more without pregnancy, or become very heavy, very painful or much closer together, that is a reason to see a doctor.",
                "This app never changes a period you recorded. If an estimate is wrong, your own record wins."
            ),
            paragraphsAr = listOf(
                "غير منتظمة مش معناها بايظة. ناس كتير دورتهم بتتحرك كام يوم، وفي ناس بينهم فترات أطول.",
                "حاجات شائعة بتغيّر الدورة: تغير النوم، وتغير الوزن، والتمرين العنيف، والضغط، ومشاكل الغدة، وبعض الأدوية.",
                "لو الدورة وقفت تلات شهور أو أكتر من غير حمل، أو بقت شديدة جدًا أو مؤلمة جدًا أو قريبة من بعضها، ده سبب لزيارة دكتورة.",
                "التطبيق ده مش بيغير دورة سجلتيها. لو التقدير غلط، سجلك هو اللي بيفوز."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS",
            sourceUrl = NHS_PERIODS
        ),
        Article(
            id = "sleep-basics",
            category = ArticleCategory.SLEEP,
            titleEn = "Sleep in the days before a period",
            titleAr = "النوم في الأيام اللي قبل الدورة",
            paragraphsEn = listOf(
                "Sleep often changes in the days before a period: some people sleep more, some wake in the night.",
                "The basics that public health advice repeats are unglamorous and they help some people: a steady bedtime, less screen time in the last hour, a cool dark room, and caffeine not too late.",
                "If you are not sleeping for weeks, or you wake exhausted most days, that is worth a doctor rather than another tip.",
                "Nothing here diagnoses a sleep problem. The check-in only records what you tell it."
            ),
            paragraphsAr = listOf(
                "النوم بيتغير كتير في الأيام اللي قبل الدورة: في ناس بتنام أكتر، وفي ناس بتصحى في الليل.",
                "الأساسيات اللي نصائح الصحة العامة بتكررها بسيطة وبتساعد بعض الناس: ميعاد نوم ثابت، وتقليل الشاشة في الساعة الأخيرة، وأوضة باردة وضلمة، وقهوة مش متأخرة.",
                "لو مش نايمة لأسابيع، أو بتصحى مرهقة معظم الأيام، ده يستاهل دكتورة مش نصيحة تانية.",
                "مفيش حاجة هنا بتشخّص مشكلة نوم. التسجيل بيسجل اللي بتقوليه بس."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS",
            sourceUrl = NHS_SLEEP
        ),
        Article(
            id = "nutrition-basics",
            category = ArticleCategory.NUTRITION,
            titleEn = "Eating on low days",
            titleAr = "الأكل في الأيام الواطية",
            paragraphsEn = listOf(
                "There is no food that fixes a period. Eating regularly is the part that matters most, because skipping meals usually makes tiredness and irritability worse.",
                "Foods with iron are worth knowing about if your bleeding is heavy: lentils, beans, dates and red meat. Vitamin C helps the body take iron from plants.",
                "Water through the day is often suggested for headaches and bloating. Caffeine and salt affect people differently.",
                "If you think you may be anaemic, or you feel dizzy and breathless, that needs a blood test from a doctor, not a change of diet."
            ),
            paragraphsAr = listOf(
                "مفيش أكل بيصلّح الدورة. الأكل المنتظم هو أهم حاجة، لأن تخطي الوجبات بيزوّد التعب والتوتر عادةً.",
                "أكل فيه حديد يستاهل تعرفيه لو النزيف شديد: عدس، وفول، وتمر، ولحمة. وفيتامين سي بيساعد الجسم ياخد الحديد من النبات.",
                "شرب مية على مدار اليوم بيتقال كتير للصداع والانتفاخ. والقهوة والملح بيأثروا على كل واحد بشكل مختلف.",
                "لو شاكة إن عندك أنيميا، أو حاسة بدوخة وضيق نفس، ده محتاج تحليل دم من دكتورة، مش تغيير أكل."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS Eatwell",
            sourceUrl = NHS_EATWELL
        ),
        Article(
            id = "emotional-basics",
            category = ArticleCategory.EMOTIONAL,
            titleEn = "Mood swings, and what they are not",
            titleAr = "تقلب المزاج، وإيه اللي مش منه",
            paragraphsEn = listOf(
                "Mood moving in the days before a period is common. It is not weakness, and it is not you being difficult.",
                "What helps some people: naming the feeling, one small thing done rather than a list, sleep, food, and telling one person how the day actually went.",
                "Low mood that lasts through the whole month, or thoughts of harming yourself, is not PMS and should not be waited out. Talk to a doctor, or call a crisis line today.",
                "The help screen is one tap from the home screen and from the chat, and it does not need you to explain anything first."
            ),
            paragraphsAr = listOf(
                "تقلب المزاج في الأيام اللي قبل الدورة شائع. مش ضعف، ومش معناها إنك صعبة.",
                "اللي بيساعد بعض الناس: تسمية الإحساس، وعمل حاجة صغيرة واحدة بدل قايمة، والنوم، والأكل، وإنك تقولي لحد واحد يومك مشي إزاي.",
                "مزاج واطي بيفضل الشهر كله، أو أفكار بإيذاء نفسك، ده مش دورة سابقة للحيض ومش حاجة تستني لحد ما تعدي. كلمي دكتورة، أو اتصلي بخط مساعدة النهاردة.",
                "شاشة المساعدة على بُعد لمسة من الرئيسية ومن الشات، ومش محتاجة تشرحي حاجة الأول."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS Mental health",
            sourceUrl = NHS_MENTAL
        ),
        Article(
            id = "seek-help",
            category = ArticleCategory.SEEK_HELP,
            titleEn = "When to see a doctor",
            titleAr = "إمتى تروحي لدكتورة",
            paragraphsEn = listOf(
                "Some things should not wait for the next cycle: bleeding that soaks a pad within an hour, fainting, severe or sudden pain, fever with pain, or trouble breathing.",
                "Also worth a visit: periods that stop for three months or more without pregnancy, bleeding between periods or after sex, pain that gets worse each cycle, and mood that stays low all month.",
                "In Egypt, the ambulance is 123 and the police is 122. The mental health support line is 16328. The women's complaints office is 15115, 9am to 9pm, WhatsApp 01007525600.",
                "The help screen shows these numbers without you having to type anything, and it works with no internet."
            ),
            paragraphsAr = listOf(
                "في حاجات مش لازم تستني الدورة الجاية: نزيف بيغرّق الفوطة في ساعة، أو إغماء، أو ألم شديد أو جاي فجأة، أو حرارة مع ألم، أو ضيق نفس.",
                "وكمان تستاهل زيارة: دورة وقفت تلات شهور أو أكتر من غير حمل، أو نزيف بين الدورات أو بعد العلاقة، أو ألم بيزيد كل دورة، أو مزاج واطي الشهر كله.",
                "في مصر، الإسعاف ١٢٣ والشرطة ١٢٢. وخط الدعم النفسي ١٦٣٢٨. ومكتب شكاوى المرأة ١٥١١٥ من ٩ الصبح لـ ٩ بالليل، واتساب ٠١٠٠٧٥٢٥٦٠٠.",
                "شاشة المساعدة بتعرض الأرقام دي من غير ما تكتبي حاجة، وبتشتغل من غير نت."
            ),
            reviewedOn = reviewed,
            sourceName = "NHS",
            sourceUrl = NHS_HEAVY
        )
    )

    fun byCategory(category: ArticleCategory): List<Article> = articles.filter { it.category == category }

    fun article(id: String): Article? = articles.firstOrNull { it.id == id }
}
