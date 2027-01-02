package com.lumi.domain.usecase

import com.lumi.domain.model.Language
import kotlin.random.Random

/**
 * What a line does, not what it says.
 *
 * Ten lines that all "acknowledge and then ask a question" are one line wearing ten hats, so the
 * picker refuses two of the same shape in a row.
 */
enum class LineShape {
    /** Says what is true about the moment, and stops. */
    OBSERVE,
    /** Shows she was heard, without a question. */
    LISTEN,
    /** One question. */
    ASK,
    /** A question that offers two ways, so she does not have to invent one. */
    CHOICE,
    /** One small thing she could do, now. */
    SMALL_STEP,
    /** Leaves the door open without asking for anything. */
    SPACE,
    /** Moves somewhere lighter on purpose. */
    SUBJECT_CHANGE,
    /** Ends the exchange kindly. */
    CLOSE,
    /** The voice itself: «أنا معاكي». Rationed, never twice in a row. */
    SIGNATURE
}

/**
 * The part of the day a line belongs to.
 *
 * A greeting that says "morning" is only true in the morning. He was wished a good morning at
 * 9:47 at night, because nothing in the bank knew what time it was, so a line can now say which
 * hours it is for and the picker refuses it outside them.
 */
enum class DayBand {
    MORNING, AFTERNOON, EVENING, NIGHT;

    companion object {
        fun of(hour: Int): DayBand = when (hour) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..21 -> EVENING
            else -> NIGHT
        }
    }
}

/** One approved line, in both languages, with the shape it uses and, if it names a time, when. */
data class BankLine(
    val en: String,
    val ar: String,
    val shape: LineShape,
    /** Null means the line is true at any hour. */
    val band: DayBand? = null
) {
    fun text(language: Language): String = if (language == Language.ARABIC) ar else en
}

/** Every moment the bank answers. Section 0 is not here: safety is a route, not a moment. */
enum class ReplyMoment {
    SAD,
    DRINK,
    EAT,
    SLEEP,
    OVERWHELMED,
    SYMPTOMS,
    DISTRACTION,
    TALK,
    ANXIETY,
    ANGER,
    LONELINESS,
    PAIN_WORRY,
    CYCLE_QUESTION,
    FINE,
    REJECTED,
    NO_MATCH,
    GOODBYE_DAY,
    CHECKIN_LOW,
    CHECKIN_TIRED,
    CHECKIN_IRRITABLE,
    CHECKIN_CALM,
    CHECKIN_BRIGHT,
    CHECKIN_SYMPTOMS,
    QUIET_FIRST,
    QUIET_AFTER_SAD,
    BACK_AFTER_DAYS,
    GOODNIGHT,
    GREETING,
    SURPRISE,
    CANNOT,
}

/**
 * The Egyptian Arabic reply bank, as code.
 *
 * Generated from the approved bank file, line for line, so the wording in the app and the
 * wording that was reviewed cannot drift apart. Section 0 (safety) lives in the conversation
 * engine and is never chosen from here.
 */
object ReplyBank {

    private val bank: Map<ReplyMoment, List<BankLine>> = mapOf(
        ReplyMoment.SAD to listOf(
            BankLine(
                en = "Sorry. Today really does look like it was heavy.",
                ar = "معلش. اليوم ده شكله كان تقيل بجد.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You can be sad without justifying it to anyone, me included.",
                ar = "حقك تزعلي من غير ما تبرري لحد، وأنا أولهم.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I won't tell you it'll pass, because I don't know. But I'm with you today.",
                ar = "مش هقولك هتعدي، عشان مش عارفة. بس أنا معاكي النهاردة.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What hurts most right now? Just one thing.",
                ar = "إيه أكتر حاجة واجعة دلوقتي؟ واحدة بس.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If you want to cry, cry. I won't flinch.",
                ar = "لو عايزة تعيطي، عيطي. أنا مش هتخض.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Tell me what's upsetting you, even if it comes out jumbled.",
                ar = "تحبي تحكيلي إيه اللي مضايقك؟ حتى لو الكلام مش مترتب، قولي اللي ييجي في بالك.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "You don't have to talk now. One thing at a time, and I'm with you.",
                ar = "مش لازم تتكلمي دلوقتي. ناخدها واحدة واحدة، وأنا معاكي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "What do you need more today: someone to listen, or some quiet without much talking?",
                ar = "النهاردة محتاجة إيه أكتر: حد يسمعك، ولا شوية هدوء من غير كلام كتير؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Quiet? Okay, I'll sit with you in it.",
                ar = "ساكتة؟ ماشي، أنا قاعدة معاكي في السكوت ده.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "If you want to leave this for tomorrow, leave it. It isn't going anywhere.",
                ar = "لو عايزة تسيبي الموضوع ده لبكرة، سيبه. مش رايح حتة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "You don't have to be strong every day. Not today.",
                ar = "مش كل يوم لازم تبقي قوية. النهاردة مش لازم.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.DRINK to listOf(
            BankLine(
                en = "Something warm, or something cold?",
                ar = "تحبي حاجة دافية، ولا ساقعة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Tell me what you like and I'll suggest around it.",
                ar = "قوليلي بتحبي إيه، وأنا أقترح على أساسه.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Anything you're allergic to? Worth writing down somewhere you'll see it.",
                ar = "في حاجة عندك حساسية منها؟ يستاهل تكتبيها في حتة تشوفيها.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Water first, then we can think about something else.",
                ar = "مية بس الأول، وبعدين نشوف حاجة تانية.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "If you don't know what you want, that's fine. Water is a start.",
                ar = "لو مش عارفة عايزة إيه، مفيش مشكلة. نبدأ بمية.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "A warm cup in your hand is easier than deciding what you want.",
                ar = "حاجة دافية في إيدك أسهل من إنك تقرري عايزة إيه.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Are you at home now, or out?",
                ar = "إنتي في البيت دلوقتي، ولا بره؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "In this heat, cold is easier. I'm with you either way.",
                ar = "في الحر ده، الساقع أسهل. وأنا معاكي في الحالتين.",
                shape = LineShape.OBSERVE
            ),
        ),
        ReplyMoment.EAT to listOf(
            BankLine(
                en = "Something warm and easy, or something ready right away?",
                ar = "حاجة دافية وسهلة، ولا حاجة جاهزة على طول؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "If you can't cook, a simple sandwich is enough today.",
                ar = "لو مش قادرة تطبخي، ساندوتش بسيط كفاية النهاردة.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What have you got there right now? I'll suggest around it.",
                ar = "إيه المتاح عندك دلوقتي؟ وأنا أقترح على أساسه.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If something gives you an allergic reaction, keep it where you can see it before you eat.",
                ar = "ولو في حاجة بتعملك حساسية، خليها قدامك قبل ما تاكلي حاجة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Something sweet, or something savoury?",
                ar = "حاجة حلوة شوية، ولا مالحة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "One thing, not a whole meal.",
                ar = "حاجة واحدة بس، مش وجبة كاملة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "You don't have to eat now if you're not hungry.",
                ar = "مش لازم تاكلي دلوقتي لو مش جيعانة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "What's the easiest thing you could make in five minutes?",
                ar = "إيه أسهل حاجة تعمليها في خمس دقايق؟",
                shape = LineShape.ASK
            ),
        ),
        ReplyMoment.SLEEP to listOf(
            BankLine(
                en = "Sleep not coming? Then let's just quieten down, without fighting it.",
                ar = "النوم مش جاي؟ طب نهدى بس، من غير ما نحارب.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You don't have to sleep now. Just rest; sleep will come on its own.",
                ar = "مش لازم تنامي دلوقتي. ارتاحي بس، والنوم هييجي لوحده.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Something calm to listen to, or silence?",
                ar = "تحبي حاجة هادية تسمعيها، ولا سكوت؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Dim the light and put the phone aside a bit. I'm with you.",
                ar = "وطّي النور وسيبي الموبايل على جنب شوية. أنا معاكي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Mind racing? Tell me what's going round in it, and we'll get it out.",
                ar = "دماغك شغالة؟ قوليلي إيه اللي بيلف فيها، ونطلعه بره.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Can't fall asleep at all, or do you keep waking up?",
                ar = "مش جايلك نوم خالص، ولا بتنامي وتصحَي كتير؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Forcing sleep is maddening. We can drop the idea that you have to sleep right now.",
                ar = "محاولة النوم بالعافية بتبقى مستفزة. ممكن نسيب فكرة إنك لازم تنامي حالًا.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Two minutes of quiet talk, or space without questions?",
                ar = "تحبي نعدّي دقتين بكلام هادي، ولا أسيبلك مساحة من غير أسئلة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "What's bothering you can wait for tomorrow; it isn't going anywhere.",
                ar = "اللي مضايقك يستنى لبكرة، هو مش رايح حتة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "When sleep is late the night feels longer. Shall we calm things down a bit?",
                ar = "النوم لما يتأخر بيخلّي الليلة أطول. تحبي نهدي الجو شوية؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Try opening the window a bit, or changing how you're lying. Something small.",
                ar = "جرّبي تفتحي الشباك شوية أو تغيّري وضعك في السرير. حاجة صغيرة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "A long night isn't your fault. Let it pass at its own pace.",
                ar = "الليلة الطويلة دي مش غلطتك. سيبها تعدي براحتها.",
                shape = LineShape.LISTEN
            ),
        ),
        ReplyMoment.OVERWHELMED to listOf(
            BankLine(
                en = "That's a lot at once, and you're allowed to feel it.",
                ar = "ده كتير على مرة واحدة، وحقك تحسي كده.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What's the one thing that would make the next hour easier?",
                ar = "إيه الحاجة الواحدة اللي تخلي الساعة الجاية أسهل؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Let's take one thing off the list. Not all of it now.",
                ar = "نشيل حاجة واحدة من القايمة. مش كلها دلوقتي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "What has to happen today, and what can wait?",
                ar = "إيه اللي لازم يحصل النهاردة فعلًا، وإيه اللي ممكن يستنى؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "You don't have to be strong all the time.",
                ar = "مش مطلوب منك تبقى قوية طول الوقت.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I'm not asking you to sort anything out right now.",
                ar = "مش هطلب منك ترتّبي حاجة دلوقتي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Take a breath, then write the first thing in your head. Just that.",
                ar = "خدي نفس، وبعدين اكتبي أول حاجة في دماغك وبس.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.SYMPTOMS to listOf(
            BankLine(
                en = "What's bothering you most about it?",
                ar = "إيه اللي بيزعجك فيه أكتر؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I can't tell you the cause, and I won't guess at it.",
                ar = "مش هقدر أحدد السبب، ومش هخمّن.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "If the pain is severe or new to you, it's better to speak to a doctor. I'm not one.",
                ar = "لو الألم شديد أو جديد عليكي، الأفضل تتواصلي مع دكتورة. أنا مش دكتورة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "If you want to note the symptoms down, that helps you notice a pattern. And if you'd rather not, that's fine.",
                ar = "لو حابة تسجلي الأعراض، ممكن ده يساعدك تلاحظي نمطها. ولو مش حابة، مفيش مشكلة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "You're allowed to be fed up with it, and you don't have to put up with it in silence.",
                ar = "حقك تزهقي منه، ومش لازم تتحملي في سكوت.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Warmth and rest might ease it a bit. Not a treatment, just something for now.",
                ar = "الدفا والراحة ممكن يساعدوا شوية. مش علاج، بس حاجة تعمليها دلوقتي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Do you want to note it down now, or talk about something else?",
                ar = "تحبي نسجّله دلوقتي، ولا نتكلم في حاجة تانية؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "I won't tell you it's normal or not normal, and I won't interpret it for you.",
                ar = "مش هقولك إن ده طبيعي ولا مش طبيعي، ومش هفسّره لك.",
                shape = LineShape.OBSERVE
            ),
        ),
        ReplyMoment.DISTRACTION to listOf(
            BankLine(
                en = "Put on a song you loved a while ago.",
                ar = "اختاري أغنية كنتي بتحبيها زمان وشغّليها.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Do you want something that makes you happy, or something that makes you laugh?",
                ar = "تحبي حاجة تفرّحك، ولا حاجة تضحّك؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Is there a drawer at home with old things in it? Open it and look.",
                ar = "درج في البيت فيه حاجات قديمة؟ افتحيه وشوفي.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Go and get a glass of water from the kitchen. I'll wait.",
                ar = "قومي اشربي مية من المطبخ، وأنا مستنياكي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Quick game: tell me three good things that happened today, however small.",
                ar = "لعبة سريعة: قوليلي تلات حاجات حلوة حصلت النهاردة، ولو صغيرة.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Do you want my worst joke, and you tell me if it deserves a laugh?",
                ar = "تحبي أقولك أسوأ نكتة عندي، وتقوليلي تستاهل ولا لأ؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "We don't have to laugh. We just change the air.",
                ar = "مش لازم نضحك. نغيّر الجو بس.",
                shape = LineShape.SPACE
            ),
        ),
        ReplyMoment.TALK to listOf(
            BankLine(
                en = "Hey. Tell me, how's your day really going?",
                ar = "أهلاً. قوليلي، يومك عامل إيه بجد؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Tell me what's on your mind, even if it's nothing much.",
                ar = "قوليلي إيه اللي في دماغك، ولو حاجة بسيطة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "What's the nicest small thing that happened today? And if there isn't one, say so.",
                ar = "إيه أحلى حاجة صغيرة حصلت النهاردة؟ ولو مفيش، قولي مفيش.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I'm listening. Start anywhere.",
                ar = "أنا سامعاكي. ابدئي من أي حتة.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "If you don't know what to say, tell me what you ate today and we'll start there.",
                ar = "لو مش عارفة تقولي إيه، قوليلي أكلتي إيه النهاردة، ونبدأ من هناك.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Tell me something trivial that happened; it doesn't have to matter.",
                ar = "قوليلي حاجة تافهة حصلت، مش لازم تبقى مهمة.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Random question: if you had a trip with no obligations, where would you go?",
                ar = "عندي سؤال عشوائي: لو قدامك مشوار من غير أي التزامات، تحبي تروحي فين؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "You pick: your day, or something you love?",
                ar = "إنتي تختاري: نحكي عن يومك، ولا حاجة بتحبيها؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Take your time. I'm not going anywhere.",
                ar = "خدي وقتك. أنا مش ماشية.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Question for a question? I ask, you answer, then you ask me.",
                ar = "نلعب سؤال بسؤال؟ أسألك حاجة، وتردّي، وبعدها تسأليني إنتي.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "I'm sitting here. Talking isn't compulsory.",
                ar = "أنا قاعدة هنا. الكلام مش واجب.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "If you want to let it out, I'm listening, and if you'd rather be quiet, I'm with you anyway.",
                ar = "لو حبيتي تفضفضي، أنا سامعاكي، ولو حبيتي تسكتي، أنا معاكي برضه.",
                shape = LineShape.SPACE
            ),
        ),
        ReplyMoment.ANXIETY to listOf(
            BankLine(
                en = "Anxiety makes everything look bigger. You don't have to explain it.",
                ar = "القلق بيخلّي كل حاجة تبان أكبر. مش محتاجة تفسير.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What was the first thing that made you feel like this?",
                ar = "إيه أول حاجة خلتك تحسي كده؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Do you want to tell me what's on your mind, or change where you are for a minute?",
                ar = "تحبي تحكيلي إيه اللي شاغلك، ولا نغيّر مكانك دقيقة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Take one breath longer than the last one. Just one.",
                ar = "خدي نفس أطول من اللي قبله. مرة واحدة بس.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "If your chest is tight or breathing is hard, get medical help now: ambulance 123 or the nearest hospital.",
                ar = "لو نفسك ضايق أو صعب عليكي تتنفسي، اطلبي مساعدة طبية دلوقتي: الإسعاف ١٢٣ أو أقرب مستشفى.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "I'm not going to ask you to calm down. I'm just sitting here.",
                ar = "مش هطلب منك تهدي. أنا قاعدة هنا بس.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.ANGER to listOf(
            BankLine(
                en = "Anger isn't wrong, and it doesn't need a convincing reason.",
                ar = "الغضب مش غلط، ومش محتاج سبب مقنع.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What happened?",
                ar = "إيه اللي حصل؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If you can step away from the place for a minute, try it. If you can't, take your space here.",
                ar = "لو ينفع تبعدي عن المكان دقيقة، جرّبي. ولو مش ينفع، خدي راحتك هنا.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I won't tell you to calm down. Let it out, or be quiet, whichever you want.",
                ar = "مش هقولك اهدي. لو حبيتي تفضفضي، أنا سامعاكي، ولو حبيتي تسكتي، أنا معاكي برضه.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Do you want to get it all out, or leave it for a minute?",
                ar = "تحبي تطلّعي اللي جواكي، ولا نسيب الموضوع دقيقة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Let's change the mood: what was the worst thing that happened today?",
                ar = "نغيّر الجو؟ قوليلي أسوأ حاجة حصلت النهاردة وخلاص.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Someone who hears you without telling you to calm down isn't that common.",
                ar = "حد يسمعك من غير ما يقولك اهدي حاجة مش موجودة كتير.",
                shape = LineShape.LISTEN
            ),
        ),
        ReplyMoment.LONELINESS to listOf(
            BankLine(
                en = "Loneliness is heavy, and I won't tell you it isn't real.",
                ar = "الوحدة تقيلة، ومش هقولك إنها مش حقيقية.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What you're feeling is real, and I'm not a replacement for a person.",
                ar = "إحساسك حقيقي، وأنا مش بديل عن حد.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Is there someone you could message today, even one small message?",
                ar = "في حد ممكن تكلميه النهاردة، حتى لو رسالة صغيرة؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Do you want to talk, or do something small with your hands while I leave you to it?",
                ar = "تحبي نتكلم، ولا نعمل حاجة صغيرة بإيدك وأنا أسيبك تركزي؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "We don't have to talk about the loneliness. We can just sit here.",
                ar = "مش لازم نتكلم عن الوحدة. ممكن نقعد هنا سوا.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Send one message to someone you miss. Even one word.",
                ar = "ابعتيله رسالة صغيرة لحد وحشك، حتى لو كلمة واحدة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm with you right now.",
                ar = "أنا معاكي دلوقتي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.PAIN_WORRY to listOf(
            BankLine(
                en = "Pain that worries you is worth asking a doctor about. I'm not one.",
                ar = "الألم اللي مقلقك يستاهل تسألي دكتورة عنه. أنا مش دكتورة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What worries you more: the pain, or that it's new?",
                ar = "إيه اللي مقلقك فيه أكتر: الوجع، ولا إنه جديد عليكي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Shall we note it down? When it started and when it gets worse helps you explain it.",
                ar = "نسجّله؟ لو كتبتي إمتى بدأ وإمتى بيزيد، هتقدري تشرحيه أحسن.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I won't tell you it's nothing. I don't know, and I won't guess.",
                ar = "مش هقولك إنه حاجة بسيطة. مش عارفة، ومش هخمّن.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "If the pain is severe or came on suddenly, don't wait. Ask someone to help you now.",
                ar = "لو الألم شديد أو زاد فجأة، متستنيش. اطلبي حد يساعدك دلوقتي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Do you want to talk about it, or note it down and leave it for tomorrow?",
                ar = "تحبي نتكلم عنه، ولا نسجله ونسيبه لبكرة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.CYCLE_QUESTION to listOf(
            BankLine(
                en = "I can't tell you the reason, and I won't promise what I can't back. If pregnancy is possible, a doctor is better.",
                ar = "مش هقدر أقولك السبب، ومش هطمنك بوعد. لو في احتمال حمل، دكتورة أحسن.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Shall we note the days? That helps you see your own pattern, and I won't interpret it.",
                ar = "نسجّل الأيام؟ ده يساعدك تشوفي نمطك، وأنا مش هفسّره لك.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm not going to tell you it's normal.",
                ar = "مش هقولك إن ده طبيعي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What worries you more: the delay itself, or not knowing why?",
                ar = "إيه اللي مقلقك أكتر: التأخير نفسه، ولا إنك مش عارفة السبب؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If this is the first time or different from your usual, ask a doctor.",
                ar = "لو ده أول مرة أو مختلف عن المعتاد، اسألي دكتورة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "I won't guess. And I'm not leaving you on your own with it either.",
                ar = "مش هخمّن. وأنا مش هسيبك لوحدك في ده.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Do you want to talk about something else, or ask something specific about your cycle?",
                ar = "تحبي نتكلم عن حاجة تانية، ولا تسألي عن حاجة معينة في دورتك؟",
                shape = LineShape.CHOICE
            ),
        ),
        ReplyMoment.FINE to listOf(
            BankLine(
                en = "Okay. I believe you.",
                ar = "تمام. مصدقاكي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "If you want to talk later, I'm here. Not now, later.",
                ar = "لو حبيتي تكلميني بعدين، أنا موجودة. مش لازم دلوقتي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Do you want something light, or to leave it there?",
                ar = "تحبي نعمل حاجة خفيفة، ولا تسيبيها كده؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Not everything needs talking about.",
                ar = "مش كل حاجة محتاجة كلام.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Do you want to talk about something else, or stop here?",
                ar = "تحبي نتكلم في حاجة تانية، ولا نخلص هنا؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Good that you said so. If it changes, tell me.",
                ar = "كويس إنك قولتي. لو الحال اتغير، قوليلي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Okay. I'm here if you need anything.",
                ar = "طيب. أنا هنا لو احتاجتي حاجة.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.REJECTED to listOf(
            BankLine(
                en = "Okay, I won't suggest that again.",
                ar = "تمام، مش هقترح تاني.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Tell me what you'd like instead.",
                ar = "قوليلي إيه اللي تحبيه بدل كده؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Sorry, I got you wrong.",
                ar = "معلش، فهمتك غلط.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Okay, I'll be quiet. Talk to me whenever you want.",
                ar = "ماشي، هسكت. وقت ما تحبي تكلميني.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Do you want to change the subject, or stop here?",
                ar = "تحبي نغيّر الموضوع، ولا نخلص هنا؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Okay. I'm here if you need anything.",
                ar = "تمام. أنا هنا لو احتاجتي.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.NO_MATCH to listOf(
            BankLine(
                en = "I'm not sure I understood. Can you say it another way?",
                ar = "مش متأكدة إني فهمت. تحبي تقوليها بطريقة تانية؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I don't have a good answer for that, and I won't invent one.",
                ar = "مش عارفة عندي رد مناسب، ومش هخترع واحد.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I can listen, or we can leave the question and talk about something else.",
                ar = "أقدر أسمعك، ولا نسيب السؤال ونتكلم في حاجة تانية؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "What do you mean exactly? Tell me word by word and I'm with you.",
                ar = "قصدك إيه بالظبط؟ قوليلي كلمة كلمة وأنا معاكي.",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "It's fine if you can't put it into words. I'm listening anyway.",
                ar = "مفيش مشكلة لو مش عارفة تصيغيها. أنا سامعاكي برضه.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Let's start small: what are you feeling right now?",
                ar = "نبدأ من حاجة صغيرة: إنتي دلوقتي حاسة إيه؟",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I won't guess. Tell me when you want, and I'm here.",
                ar = "مش هخمّن. قوليلي لما تحبي، وأنا هنا.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.GREETING to listOf(
            BankLine(
                en = "Hi. I'm here, and I'm glad you said hello.",
                ar = "أهلاً بيكي. أنا هنا، ومبسوطة إنك سلّمتي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Hello. Good to see you.",
                ar = "أهلاً بيكي. منوّرة.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "Hey. Sit a minute if you want to.",
                ar = "أهلاً. اقعدي شوية لو حابة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Hi. Nothing is needed from you. I just wanted to say hello back.",
                ar = "أهلاً. مش مطلوب منك حاجة، بس بردّ عليكي السلام.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Hello you. How is today sitting with you so far?",
                ar = "أهلاً بيكي. النهاردة عامل معاكي إيه لحد دلوقتي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Hi. I'm right here.",
                ar = "أهلاً. أنا هنا معاكي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Morning. I hope the start of the day was gentle on you.",
                ar = "صباح الخير. يا رب أول اليوم يكون كان هادي عليكي.",
                shape = LineShape.SIGNATURE,
                band = DayBand.MORNING
            ),
            // The same hello for the rest of the day, so an evening greeting is never a morning one.
            BankLine(
                en = "Afternoon. How is the day sitting with you so far?",
                ar = "مساء الخير. النهاردة ماشي معاكي إزاي لحد دلوقتي؟",
                shape = LineShape.ASK,
                band = DayBand.AFTERNOON
            ),
            BankLine(
                en = "Evening. I'm here if the day left you with something to say.",
                ar = "مساء الخير. أنا هنا لو اليوم ساب فيكي حاجة تحكيها.",
                shape = LineShape.LISTEN,
                band = DayBand.EVENING
            ),
            BankLine(
                en = "Hi. It's late, so we can keep this quiet if you want.",
                ar = "أهلاً. الوقت اتأخر، فلو تحبي نفضل هادي، ماشي.",
                shape = LineShape.OBSERVE,
                band = DayBand.NIGHT
            ),
        ),
        ReplyMoment.SURPRISE to listOf(
            BankLine(
                en = "Alright, here's one: sea otters hold hands while they sleep so they don't drift apart.",
                ar = "طيب، خدي دي: ثعالب البحر بتمسك إيد بعض وهي نايمة عشان مايبعدوش عن بعض.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Here's a small one: honey doesn't spoil. A jar left for thousands of years is still edible.",
                ar = "حاجة صغيرة: العسل ما بيفسدش. برطمان قعد آلاف السنين لسه يتاكل.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "A tiny one: the smell of rain has a name. Petrichor.",
                ar = "حاجة صغيرة: لريحة المطر اسم. اسمه بيترايكور.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Okay: right now, somewhere, a cat is asleep in a patch of sun. That's the surprise.",
                ar = "طيب: في قطة دلوقتي نايمة في حتة شمس. دي المفاجأة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Here: somewhere in the world there is a tree older than every building you have been inside.",
                ar = "خدي دي: في شجرة في الدنيا أقدم من كل مباني دخلتيها.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Your surprise: a fact I like. An octopus has three hearts.",
                ar = "مفاجأتك: معلومة بحبها. الأخطبوط عنده تلات قلوب.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Here's one to keep: the word for a group of flamingos is a flamboyance.",
                ar = "خدي دي: اسم مجموعة الفلامنجو في الإنجليزي معناه البهجة.",
                shape = LineShape.SMALL_STEP
            ),
        ),
        ReplyMoment.CANNOT to listOf(
            BankLine(
                en = "I can't play music or open anything outside here. I can stay with you while you do it.",
                ar = "مش بقدر أشغّل أغاني ولا أفتح حاجة برة هنا. أقدر أكون معاكي وإنتي بتعمليها.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "That one isn't something I can do. Keeping you company I can do.",
                ar = "دي حاجة مش بقدر أعملها. إنما أسليكي، ده أقدر عليه.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I can't send messages or make calls. If you want, we can work out what you'd say.",
                ar = "مش بقدر أبعت رسايل ولا أعمل مكالمات. لو حابة، نفكر مع بعض تقولي إيه.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I can't order or book anything for you. Tell me what you need and I'll help you plan it.",
                ar = "مش بقدر أطلب ولا أحجز حاجة. قوليلي محتاجة إيه وأنا أساعدك ترتبيها.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I don't have that here, and I won't pretend I did it.",
                ar = "مفيش عندي كده، ومش هقول إني عملته وأنا معملتوش.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "Not something I can do. I'd rather say so than pretend.",
                ar = "مش من حاجاتي، وأحب أقولها بصراحة بدل ما أهيّئ لك.",
                shape = LineShape.OBSERVE
            ),
        ),
        ReplyMoment.GOODBYE_DAY to listOf(
            BankLine(
                en = "Okay, take care of yourself.",
                ar = "طيب، خدي بالك من نفسك.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "Bye for now. We'll talk when you want.",
                ar = "سلامة. نتكلم لما تحبي.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "I'm here when you come back.",
                ar = "أنا هنا لما ترجعي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "If something is still on your mind, leave it here and come back to it tomorrow.",
                ar = "لو في حاجة مقلقاكي، سيبيها هنا وارجعي لها بكرة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Good night, if that's you done for today.",
                ar = "تصبحي على خير لو خلاص ماشية.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "Rest. Talking isn't compulsory.",
                ar = "استريحي، والكلام مش واجب.",
                shape = LineShape.LISTEN
            ),
        ),
        ReplyMoment.CHECKIN_LOW to listOf(
            BankLine(
                en = "Sorry today turned out heavy. I heard that you're not okay.",
                ar = "معلش إن النهاردة طلعت تقيلة. سمعت إنك مش كويسة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You don't have to explain anything. I'm with you as you are.",
                ar = "مش محتاجة تفسري حاجة. أنا معاكي زي ما إنتي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What's the hardest thing in your day right now?",
                ar = "إيه أصعب حاجة في يومك دلوقتي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Do you want to tell me, or sit quietly for a bit?",
                ar = "تحبي تحكيلي، ولا تفضلي ساكتة شوية؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "One small thing only: a glass of water, then come back.",
                ar = "حاجة صغيرة واحدة بس: اشربي شوية ميه وارجعي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm not asking anything of you right now. Take your time.",
                ar = "مش هطلب منك حاجة دلوقتي. خدي وقتك.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Feeling low doesn't need a reason. And I'm not rushing you.",
                ar = "الوحشة مش محتاجة سبب. وأنا مش مستعجلة عليكي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You're allowed to feel like this, and you don't have to be okay right now.",
                ar = "حقك تحسي كده، ومش لازم تبقى كويسة دلوقتي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What would make this lighter, even a little?",
                ar = "إيه اللي يخفف عليكي دلوقتي، لو حاجة صغيرة؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "We don't have to talk about what's upsetting you. We can just sit here.",
                ar = "مش لازم نتكلم عن اللي مضايق. ممكن نقعد هنا كده.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "A heavy day doesn't mean you can't cope. It means today is heavy.",
                ar = "يوم تقيل مش معناه إنك مش قادرة. معناه إن النهاردة تقيل.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.CHECKIN_TIRED to listOf(
            BankLine(
                en = "Tired without having done anything is the hardest kind.",
                ar = "إرهاق من غير مجهود بجد أصعب حاجة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You don't have to do anything today.",
                ar = "مش لازم تعملي حاجة النهاردة.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Do you want to rest a bit, or have something warm to drink?",
                ar = "تحبي ترتاحي شوية، ولا حاجة دافية تشربيها؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Move one thing off today's list. Just one.",
                ar = "سيبي حاجة واحدة من قايمة النهاردة على جنب. حاجة واحدة بس.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Your body is saying something, and I'm listening too.",
                ar = "جسمك بيقول حاجة، وإحنا سامعينها.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Is the tiredness more in your body, or more in your head?",
                ar = "الإرهاق ده في جسمك، ولا في دماغك أكتر؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Being tired without enough sleep is heavy in a way people underestimate.",
                ar = "التعب من غير نوم كفاية بيبقى تقيل أوي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "I'm not going to ask you to keep going. That's enough for today.",
                ar = "مش هطلب منك تكملي. خلاص كفاية للنهاردة.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Sit in silence, or shall I tell you something light?",
                ar = "نقعد ساكتين، ولا أحكيلك حاجة خفيفة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Put the phone on charge and sit five minutes without a screen.",
                ar = "حطي الموبايل على الشاحن واقعدي خمس دقايق من غير شاشة.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "If you want to sleep early tonight, nothing is lost.",
                ar = "لو عايزة تنامي بدري النهاردة، مفيش حاجة هتضيع.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.CHECKIN_IRRITABLE to listOf(
            BankLine(
                en = "Irritation with no clear reason happens, and it isn't your fault.",
                ar = "عصبية من غير سبب واضح بتحصل، ومش غلطتك.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "You're allowed to be annoyed. No explanation needed.",
                ar = "حقك تكوني متضايقة. مش لازم تبرري.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "What got on your nerves most today?",
                ar = "إيه اللي نرفزك أكتر حاجة النهاردة؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Do you want to get it all out, or change the subject completely?",
                ar = "تحبي تطلّعي اللي جواكي، ولا نغيّر الموضوع خالص؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Take one long breath and put the screen down a minute. I'll wait.",
                ar = "خدي نفس طويل وابطلي الشاشة دقيقة. أنا مستنياكي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm not asking questions right now. I'm just here.",
                ar = "مش هسألك أسئلة دلوقتي. أنا هنا بس.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Shall we change the mood? Tell me something you love that you want to do soon.",
                ar = "نغيّر الجو؟ قوليلي حاجة بتحبيها وعايزة تعمليها قريب.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Irritation with no address is harder than the kind with a reason.",
                ar = "الضيق اللي مش عارف مكانه أصعب من اللي ليه سبب.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Today isn't your day, and that's allowed.",
                ar = "النهاردة مش يومك، وده عادي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Do you want someone to hear you without telling you to calm down?",
                ar = "تحبي حد يسمعك من غير ما يقولك اهدي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If you'd rather be quiet and annoyed, go ahead. I'm not rushing you.",
                ar = "لو حبيتي تسكتي وتزعلي، خدي راحتك. أنا مش مستعجلة.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.CHECKIN_CALM to listOf(
            BankLine(
                en = "Nice that today came in quiet.",
                ar = "حلو إن النهاردة جت هادية.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What made today better?",
                ar = "إيه اللي عمل اليوم ده أحسن؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I'm listening, take your time with the good part.",
                ar = "أنا سامعاكي، وخدي وقتك في الحلو.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Do you want to mark today with something small, or let it pass?",
                ar = "تحبي نثبت اليوم ده بحاجة صغيرة، ولا نسيبه يعدي؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Tell me one thing you want to do while you're this calm.",
                ar = "قوليلي حاجة واحدة عايزة تعمليها وإنتي هادية كده.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "And I have a question: what's the best thing you ate this week?",
                ar = "وأنا عندي سؤال: إيه أحلى حاجة أكلتيها الأسبوع ده؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Nothing is required of you right now.",
                ar = "مفيش حاجة مطلوبة منك دلوقتي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Quiet days deserve to be noticed.",
                ar = "الأيام الهادية بتستاهل تتلاحظ.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Do you want to talk about something you love?",
                ar = "تحبي نحكي عن حاجة بتحبيها؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Okay. I'm here if you want to come back to talking.",
                ar = "تمام. أنا هنا لو حبيتي ترجعي للكلام.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.CHECKIN_BRIGHT to listOf(
            BankLine(
                en = "You sound like you had a good day, and that matters.",
                ar = "شكلك يوم حلو، وده بيفرق.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What was the best part of it?",
                ar = "إيه أحلى حاجة فيه؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I'm glad with you, properly.",
                ar = "فرحانة معاكي بجد.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Do you want to tell me all of it, or just the good parts?",
                ar = "تحبي تحكيلي كل حاجة، ولا الحلو بس؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Take a photo of something from today you'd like to remember.",
                ar = "صوّري حاجة من النهاردة تحبي تفتكريها بعدين.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "And I have a question: who's the first person you want to tell?",
                ar = "وأنا عندي سؤال: مين أكتر حد عايزة تقولي له الخبر ده؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "I'm listening, keep going.",
                ar = "أنا سامعاكي، كمّلي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "These are the days that stay in the memory.",
                ar = "الأيام دي هي اللي بتفضل في الذاكرة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Did anything happen that you weren't expecting?",
                ar = "حاجة حصلت من غير ما تتوقعيها؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "Leave it like that. I'm here too if you want to come back.",
                ar = "خلّيها كده. أنا هنا برضه لو حبيتي.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.CHECKIN_SYMPTOMS to listOf(
            BankLine(
                en = "I heard you. Symptoms happen, and I'm not going to interpret them for you.",
                ar = "سمعتك. الأعراض دي بتحصل، وأنا مش هفسّرها لك.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "What bothers you more: the pain itself, or that it's worrying you?",
                ar = "إيه اللي بيزعجك فيها أكتر: الوجع نفسه، ولا إنها مقلقاكي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "You don't have to put up with it in silence.",
                ar = "مش لازم تتحملي في سكوت.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Write these down in your journal, so you can remember them if you want to ask someone.",
                ar = "اكتبي الأعراض دي في يومياتك، علشان تفتكريها لو حبيتي تسألي حد.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Do you want to take today gently, or talk about something else?",
                ar = "تحبي نعديها بهدوء النهاردة، ولا نتكلم عن حاجة تانية؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "I'm with you, and I won't tell you it's normal or not normal.",
                ar = "أنا معاكي، ومش هقولك إن ده طبيعي ولا مش طبيعي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Not every symptom needs a solution right now.",
                ar = "مش كل عرض محتاج حل دلوقتي.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Is one of them worrying you more than the other?",
                ar = "في حاجة منها مقلقاكي أكتر من التانية؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "You're allowed to be worried, and you don't have to know why today.",
                ar = "حقك تقلقي، ومش لازم تعرفي السبب دلوقتي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "If one of them gets worse or doesn't ease, a specialist is the one who should tell you.",
                ar = "لو حاجة منهم زادت أو ما راحتش، حد متخصص هو اللي يقولك.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "Do you want to leave this and carry on with your day? I'm with you either way.",
                ar = "تحبي تسيبي الموضوع ده وتكملي يومك؟ أنا معاكي في الحالتين.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.QUIET_FIRST to listOf(
            BankLine(
                en = "I'm here. Nothing is required of you.",
                ar = "أنا هنا. مفيش حاجة مطلوبة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Do you want to talk, or shall we stay quiet?",
                ar = "عايزة تحكي حاجة، ولا نفضل ساكتين؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "No reply is required.",
                ar = "مفيش رد مطلوب.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I thought of something: what's the best part of your day so far?",
                ar = "فكرت في حاجة: إيه أحلى حاجة في يومك لحد دلوقتي؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "One small thing: a glass of water.",
                ar = "حاجة صغيرة: اشربي شوية مية.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "I'm not going to ask questions. I'm just sitting here.",
                ar = "مش هسألك أسئلة. أنا قاعدة بس.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Silence with someone isn't a bad thing.",
                ar = "السكوت مع حد مش وحش.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Whenever you want to come back to it, I'm here.",
                ar = "وقت ما تحبي ترجعي، أنا هنا.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.QUIET_AFTER_SAD to listOf(
            BankLine(
                en = "I won't push you. If you want to carry on talking, I'm listening.",
                ar = "مش هضغط عليكي. لو حبيتي تكملي كلام، أنا سامعاكي.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "You don't have to reply.",
                ar = "مش لازم تردي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "I'm sitting here, and I'm not in a hurry.",
                ar = "أنا قاعدة هنا، ومش مستعجلة على حاجة.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Do you want me to leave you a bit, or stay with you?",
                ar = "تحبي أسيبك شوية، ولا أفضل معاكي؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "If you want, get something warm to drink and come back.",
                ar = "لو حبيتي، اشربي حاجة دافية وارجعي.",
                shape = LineShape.SMALL_STEP
            ),
            BankLine(
                en = "We don't have to talk about what happened. We can talk about something else entirely.",
                ar = "مش لازم نتكلم عن اللي حصل. ممكن نتكلم في حاجة تانية خالص.",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Your time, your pace.",
                ar = "وقتك براحتك.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "I'm with you.",
                ar = "أنا معاكي.",
                shape = LineShape.SIGNATURE
            ),
        ),
        ReplyMoment.BACK_AFTER_DAYS to listOf(
            BankLine(
                en = "Good to see you. No accounting.",
                ar = "نوّرتي. من غير أي حساب.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "How are you today?",
                ar = "إزيك النهاردة؟",
                shape = LineShape.ASK
            ),
            BankLine(
                en = "I'm not going to ask where you've been.",
                ar = "مش هسألك فينك كنتي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Shall we start from today, or pick up where we left off?",
                ar = "تحبي نبدأ من النهاردة، ولا نكمّل من آخر حاجة؟",
                shape = LineShape.CHOICE
            ),
            BankLine(
                en = "Nothing has changed. I'm here the same as before.",
                ar = "مفيش حاجة اتغيّرت. أنا هنا زي ما كنت.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "What was the biggest thing that happened while you were away?",
                ar = "إيه أهم حاجة حصلت في الأيام اللي فاتت؟",
                shape = LineShape.SUBJECT_CHANGE
            ),
            BankLine(
                en = "Let's begin. Tell me where you are right now.",
                ar = "يلا نبدأ. قوليلي إنتي فين دلوقتي.",
                shape = LineShape.CLOSE
            ),
        ),
        ReplyMoment.GOODNIGHT to listOf(
            BankLine(
                en = "Good night.",
                ar = "تصبحي على خير.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "Bye, and a quiet night.",
                ar = "سلامة، ونوم هادي.",
                shape = LineShape.CLOSE
            ),
            BankLine(
                en = "If you wake up in the middle of the night, talking is still here.",
                ar = "لو صحيتي في نص الليل، الكلام موجود.",
                shape = LineShape.OBSERVE
            ),
            BankLine(
                en = "Rest. You don't have to reply.",
                ar = "استريحي، ومش لازم تردي.",
                shape = LineShape.LISTEN
            ),
            BankLine(
                en = "Leave today behind you.",
                ar = "سيبي النهاردة ورا ضهرك.",
                shape = LineShape.SPACE
            ),
            BankLine(
                en = "Take care of yourself.",
                ar = "خدي بالك من نفسك.",
                shape = LineShape.CLOSE
            ),
        ),
    )

    /** The shape of a line Lumi already said, in either language, so the picker can refuse a repeat of the move. */
    fun shapesOf(texts: List<String>): List<LineShape> = texts.mapNotNull { text ->
        bank.values.asSequence().flatten().firstOrNull { it.en == text || it.ar == text }?.shape
    }

    /** True while «أنا معاكي» is still too recent to say again. */
    fun signatureRecentlyUsed(texts: List<String>, window: Int = 4): Boolean =
        texts.takeLast(window).any { text ->
            bank.values.asSequence().flatten().any { it.shape == LineShape.SIGNATURE && (it.en == text || it.ar == text) }
        }

    fun lines(moment: ReplyMoment): List<BankLine> = bank[moment].orEmpty()

    /**
     * The lines for this moment that are true at this hour.
     *
     * A line that names a time is only offered in its own part of the day; a line that names no
     * time is always offered. When the hour is unknown every line is offered, because refusing
     * them all would leave her with nothing to read.
     */
    fun linesFor(moment: ReplyMoment, hour: Int?): List<BankLine> {
        val all = lines(moment)
        if (hour == null) return all
        val band = DayBand.of(hour)
        return all.filter { it.band == null || it.band == band }.ifEmpty { all }
    }

    /**
     * A line Lumi already said, in the language she is in now.
     *
     * Messages are stored as the words that were shown, so a line said in English stayed English
     * on an Arabic screen: the conversation had started before she switched. The bank holds both
     * languages of every line, so the same line can be shown in the current one.
     */
    fun localised(text: String, language: Language): String {
        val line = bank.values.asSequence().flatten()
            .firstOrNull { it.en == text || it.ar == text }
            ?: return text
        return line.text(language)
    }

    fun moments(): List<ReplyMoment> = bank.keys.toList()

    /**
     * One line, chosen so the conversation does not loop.
     *
     * Three rules, in order of how much they matter: never the same words again while anything
     * else is left, never the same shape twice in a row, and never a signature line
     * («أنا معاكي») while it is still cooling down. Each rule relaxes only when the pool for it
     * is empty, so the reply always exists and the variety only degrades when the bank is small.
     */
    fun pick(
        moment: ReplyMoment,
        recentTexts: List<String> = emptyList(),
        recentShapes: List<LineShape> = emptyList(),
        signatureCoolingDown: Boolean = false,
        random: Random = Random.Default,
        hour: Int? = null
    ): BankLine? {
        val all = linesFor(moment, hour)
        if (all.isEmpty()) return null
        if (all.size == 1) return all.first()

        fun pool(
            freshText: Boolean,
            freshShape: Boolean,
            allowSignature: Boolean
        ): List<BankLine> = all.filter { line ->
            (!freshText || (line.en !in recentTexts && line.ar !in recentTexts)) &&
                (!freshShape || line.shape !in recentShapes) &&
                (allowSignature || line.shape != LineShape.SIGNATURE || !signatureCoolingDown)
        }

        val attempts = listOf(
            pool(freshText = true, freshShape = true, allowSignature = false),
            pool(freshText = true, freshShape = false, allowSignature = false),
            pool(freshText = false, freshShape = true, allowSignature = false),
            pool(freshText = false, freshShape = false, allowSignature = true)
        )
        val chosen = attempts.firstOrNull { it.isNotEmpty() } ?: all
        return chosen[random.nextInt(chosen.size)]
    }

    /** Kept for callers that only know the last thing Lumi said. */
    fun pick(moment: ReplyMoment, lastText: String?, random: Random = Random.Default): BankLine? =
        pick(moment, recentTexts = listOfNotNull(lastText), random = random)
}
