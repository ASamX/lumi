package com.lumi.domain.usecase

import javax.inject.Inject

import kotlin.random.Random

import com.lumi.domain.model.ChatReply
import com.lumi.domain.model.CheckInTime
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import com.lumi.domain.safety.SafetyRoute
import com.lumi.domain.safety.SafetyScreen

/**
 * Lumi's own voice, with no network.
 *
 * Everything here is written, reviewed copy: no diagnosis, no claim about her hormones, no
 * certainty about a phase, and no invented memory. When the optional AI replies are switched
 * on, they sit behind these same rules, and this engine stays the fallback that always answers.
 */
class LumiConversationEngine @Inject constructor() {

    private companion object {
        const val EGYPT = "EG"
    }

    fun reply(
        input: String,
        personality: LumiPersonality,
        language: Language,
        phase: CyclePhase,
        lastMoodId: String?,
        hour: Int,
        /** ISO country of the phone, so the crisis line names numbers that exist there. */
        country: String? = null,
        /** What Lumi said last, so the same line never comes twice in a row. */
        lastReply: String? = null,
        /** Her last few replies, so neither the words nor the move repeat. */
        recentReplies: List<String> = emptyList(),
        random: Random = Random.Default
    ): ChatReply {
        // Safety comes before intent: a crisis, a red flag or a medical question is never
        // answered as if it were ordinary sadness. Section 0 is not in the bank, and the
        // picker below cannot reach it.
        SafetyScreen.route(input)?.let { route -> return safetyReply(route, country) }

        val moment = momentFor(input)
        return answer(moment, pickLine(moment, recentOrLast(recentReplies, lastReply), random, hour), personality)
    }

    /** After she answers a check-in, the bank has a line for each mood she picked. */
    fun replyAfterCheckIn(
        moodId: String?,
        addedSymptoms: Boolean = false,
        personality: LumiPersonality = LumiPersonality.GENTLE,
        lastReply: String? = null,
        recentReplies: List<String> = emptyList(),
        random: Random = Random.Default,
        /** The phone's own hour, so a line that names a time is only said at that time. */
        hour: Int? = null
    ): ChatReply {
        val moment = when {
            addedSymptoms -> ReplyMoment.CHECKIN_SYMPTOMS
            else -> when (Mood.fromId(moodId)) {
                Mood.LOW -> ReplyMoment.CHECKIN_LOW
                Mood.TIRED -> ReplyMoment.CHECKIN_TIRED
                Mood.IRRITABLE -> ReplyMoment.CHECKIN_IRRITABLE
                Mood.CALM -> ReplyMoment.CHECKIN_CALM
                Mood.BRIGHT -> ReplyMoment.CHECKIN_BRIGHT
                null -> ReplyMoment.TALK
            }
        }
        return answer(moment, pickLine(moment, recentOrLast(recentReplies, lastReply), random, hour), personality)
    }

    /** Lumi speaks first after a while of quiet, or after a sad answer that went quiet. */
    fun speaksFirstAfterQuiet(
        previousAnswerWasSad: Boolean,
        personality: LumiPersonality = LumiPersonality.GENTLE,
        lastReply: String? = null,
        recentReplies: List<String> = emptyList(),
        random: Random = Random.Default,
        hour: Int? = null
    ): ChatReply {
        val moment = if (previousAnswerWasSad) ReplyMoment.QUIET_AFTER_SAD else ReplyMoment.QUIET_FIRST
        return answer(moment, pickLine(moment, recentOrLast(recentReplies, lastReply), random, hour), personality)
    }

    /** She comes back after days away: no accounting, and no streak to answer for. */
    fun welcomeBack(
        personality: LumiPersonality = LumiPersonality.GENTLE,
        lastReply: String? = null,
        recentReplies: List<String> = emptyList(),
        random: Random = Random.Default,
        hour: Int? = null
    ): ChatReply = answer(
        ReplyMoment.BACK_AFTER_DAYS,
        pickLine(ReplyMoment.BACK_AFTER_DAYS, recentOrLast(recentReplies, lastReply), random, hour),
        personality
    )

    /** New callers pass the last few replies; old ones pass only the last one. */
    private fun recentOrLast(recentReplies: List<String>, lastReply: String?): List<String> =
        if (recentReplies.isNotEmpty()) recentReplies else listOfNotNull(lastReply)

    private fun pickLine(
        moment: ReplyMoment,
        recentReplies: List<String>,
        random: Random,
        hour: Int? = null
    ): BankLine {
        val shapes = ReplyBank.shapesOf(recentReplies)
        val signatureCoolingDown = ReplyBank.signatureRecentlyUsed(recentReplies)
        return ReplyBank.pick(
            moment = moment,
            recentTexts = recentReplies,
            recentShapes = shapes,
            signatureCoolingDown = signatureCoolingDown,
            random = random,
            hour = hour
        )
            ?: ReplyBank.pick(ReplyMoment.TALK, recentTexts = recentReplies, random = random, hour = hour)
            ?: BankLine("I'm here.", "أنا معاكي.", LineShape.SIGNATURE)
    }

    private fun answer(moment: ReplyMoment, line: BankLine, personality: LumiPersonality): ChatReply {
        val chips = quickRepliesFor(moment, personality)
        return ChatReply(
            textEn = line.en,
            textAr = line.ar,
            state = stateFor(moment),
            quickRepliesEn = chips.map { it.first },
            quickRepliesAr = chips.map { it.second }
        )
    }

    private fun stateFor(moment: ReplyMoment): LumiState = when (moment) {
        ReplyMoment.DRINK, ReplyMoment.EAT, ReplyMoment.SYMPTOMS,
        ReplyMoment.CYCLE_QUESTION, ReplyMoment.TALK, ReplyMoment.CANNOT -> LumiState.THINKING
        ReplyMoment.GREETING, ReplyMoment.SURPRISE -> LumiState.GREETING
        ReplyMoment.DISTRACTION, ReplyMoment.BACK_AFTER_DAYS -> LumiState.GREETING
        else -> LumiState.COMFORTING
    }

    private fun quickRepliesFor(moment: ReplyMoment, personality: LumiPersonality): List<Pair<String, String>> =
        when (moment) {
            ReplyMoment.SAD -> listOf(
                "Let's talk" to "خلينا نحكي",
                "Make me smile" to "فرّحيني",
                "Just sit with me" to "اقعدي معايا بس"
            )
            ReplyMoment.DRINK -> listOf("Show me" to "وريني", "Something cold instead" to "حاجة ساقعة بدل كده")
            ReplyMoment.EAT -> listOf("Something warm" to "حاجة دافية", "A quick snack" to "سناكس سريع")
            ReplyMoment.SLEEP -> listOf("Start breathing" to "ابدئي التنفس", "Something calm" to "حاجة هادية")
            ReplyMoment.OVERWHELMED -> listOf(
                "Rest" to "راحة",
                "Someone to talk to" to "حد يتكلم معايا",
                "A plan" to "خطة"
            )
            ReplyMoment.SYMPTOMS -> listOf("Log it" to "سجّليه", "What usually helps" to "إيه اللي بيساعد عادة")
            ReplyMoment.DISTRACTION -> listOf("Another one" to "حاجة تانية")
            // A greeting throws no question back at her, and a surprise offers another one.
            ReplyMoment.GREETING -> emptyList()
            ReplyMoment.SURPRISE -> listOf("Another one" to "حاجة تانية", "Thank you" to "شكراً")
            ReplyMoment.CANNOT -> listOf("Something else" to "حاجة تانية")
            ReplyMoment.ANXIETY -> listOf("I want to talk" to "عايزة أحكي", "Change my spot" to "نغيّر المكان")
            ReplyMoment.ANGER -> listOf("Let me vent" to "خليني أفضفض", "I'd rather be quiet" to "خلينا ساكتين شوية")
            ReplyMoment.LONELINESS -> listOf("Let's talk" to "خلينا نتكلم", "Something with my hands" to "حاجة بإيديا")
            ReplyMoment.PAIN_WORRY -> listOf("Log it" to "سجّليه", "Not now" to "مش دلوقتي")
            ReplyMoment.CYCLE_QUESTION -> listOf("Log the days" to "سجّلي الأيام", "Ask a doctor" to "أسأل دكتورة")
            ReplyMoment.FINE -> listOf("Maybe later" to "يمكن بعدين", "I'm okay" to "أنا كويسة")
            ReplyMoment.REJECTED -> listOf("Something else" to "حاجة تانية", "Stop for now" to "بلاش دلوقتي")
            ReplyMoment.NO_MATCH -> listOf(
                "Say it another way" to "أقولها بطريقة تانية",
                "Talk about something else" to "نتكلم في حاجة تانية"
            )
            ReplyMoment.TALK -> if (personality == LumiPersonality.PLAYFUL) listOf(
                "Comfort me" to "هوّني عليّا",
                "Distract me" to "شغليني",
                "Something to eat" to "حاجة أكلها",
                "I just want to talk" to "عايزة أتكلم بس"
            ) else listOf(
                "I need some comfort" to "محتاجة حنية",
                "Help me understand my symptoms" to "ساعديني أفهم الأعراض",
                "Recommend something to eat" to "اقترحي أكل",
                "I just want to talk" to "عايزة أتكلم بس"
            )
            else -> emptyList()
        }

    /**
     * What she is saying, before anything else is decided. Order matters: the sharpest feeling
     * wins, so "I'm in pain and I'm scared" is answered as pain, not as a passing mood.
     */
    /** Which moment she is in, so the app can tell a sad silence from an ordinary one. */
    fun momentOf(input: String): ReplyMoment = momentFor(input)

    private fun momentFor(input: String): ReplyMoment {
        val text = input.lowercase()
        fun has(vararg keys: String) = keys.any { text.contains(it) }

        return when {
            has("good night", "goodnight", "تصبحي على خير", "هنام", "هستأذن") -> ReplyMoment.GOODNIGHT
            // «السلام عليكم» is a greeting, and the goodbye check below would have read it as
            // "سلام", a sign-off. The fuller greeting is answered as one.
            has("السلام عليكم", "السلام عليكم ورحمة") -> ReplyMoment.GREETING
            has("bye", "goodbye", "باي", "سلام", "أنا ماشية", "انا ماشية") -> ReplyMoment.GOODBYE_DAY
            has("panic", "anxious", "anxiety", "قلق", "بانيك", "توتر", "خايفة") -> ReplyMoment.ANXIETY
            has("angry", "furious", "mad at", "غضب", "عصبية", "متضايقة", "نرفزة") -> ReplyMoment.ANGER
            has("lonely", "alone", "وحدة", "لوحدي") -> ReplyMoment.LONELINESS
            has("severe pain", "pain", "hurts", "ألم", "وجع", "بتوجعني") -> ReplyMoment.PAIN_WORRY
            has("late", "متأخرة", "دورتي", "first time", "أول مرة") -> ReplyMoment.CYCLE_QUESTION
            has("cramp", "headache", "bloat", "symptom", "مغص", "صداع", "أعراض", "انتفاخ") -> ReplyMoment.SYMPTOMS
            has("sad", "low", "cry", "heavy", "زعلان", "حزين", "مكتئب", "تعبانة نفسي") -> ReplyMoment.SAD
            has("sleep", "insomnia", "نوم", "مش قادرة أنام") -> ReplyMoment.SLEEP
            has("drink", "tea", "coffee", "مشروب", "شاي", "قهوة", "مية") -> ReplyMoment.DRINK
            has("eat", "food", "hungry", "snack", "أكل", "جعانة") -> ReplyMoment.EAT
            has("overwhelmed", "too much", "stress", "مضغوطة", "كتر خيري") -> ReplyMoment.OVERWHELMED
            // She asks Lumi for something, so Lumi gives something. It used to land on the
            // distraction lines, which hand the job back to her, and that is the opposite of a
            // surprise.
            has("surprise me", "a surprise", "little surprise", "فاجئيني", "مفاجأة", "مفاجأة صغيرة") ->
                ReplyMoment.SURPRISE
            has("distract", "fun", "شغليني", "هوّني") -> ReplyMoment.DISTRACTION
            // Anything asked of Lumi herself that she cannot do is said plainly, rather than
            // answered as if it were a topic.
            has("play me", "play a song", "play some", "open the app", "send a message", "make a call",
                "call my", "book me", "order me", "set a reminder", "remind me to",
                "شغّليلي", "شغليلي", "ابعتيلي", "كلمي", "احجزيلي", "فكريني") -> ReplyMoment.CANNOT
            has("i'm fine", "im fine", "i am fine", "تمام", "كويسة", "مفيش حاجة", "ماشي") -> ReplyMoment.FINE
            // "don't" and "stop" on their own are far too easy to hit by accident: "I don't know
            // what to do" is not a refusal. Only a real no counts.
            has("no thanks", "don't want", "dont want", "leave me alone", "stop it", "stop that",
                "مش عايزة", "مش عايز", "بلاش", "وقفي", "بطلي") -> ReplyMoment.REJECTED
            // A greeting is answered as a greeting. It comes last of the real intents, so
            // "hi, I'm sad" is still answered as sad and "hi, I'm fine" as fine.
            isGreeting(text) -> ReplyMoment.GREETING
            text.trim().endsWith("?") || text.trim().endsWith("؟") -> ReplyMoment.NO_MATCH
            else -> ReplyMoment.TALK
        }
    }

    /**
     * Whether the message is only a greeting.
     *
     * Short and nothing else: "hello", "hi", "أهلاً". A greeting that carries a feeling is
     * answered as the feeling, because the feeling is what matters, so this is checked after
     * every other intent.
     */
    private fun isGreeting(text: String): Boolean {
        val clean = text.replace(Regex("[!.,?؟،~ ]"), " ").trim()
        if (clean.isEmpty()) return false
        val words = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size > 4) return false
        val greetings = setOf(
            "hello", "hi", "hey", "heya", "yo", "hiya", "morning", "evening", "salam", "salaam",
            "اهلا", "أهلا", "أهلاً", "اهلاً", "هاي", "هلا", "مرحبا", "مرحباً", "ازيك", "إزيك", "صباح", "مساء"
        )
        return words.any { it.lowercase() in greetings }
    }

    /**
     * The same fixed block the chat shows when a route matches, opened on purpose by her.
     *
     * The help screen uses this so there is one copy of these lines, not two: a door that says
     * something slightly different from the chat would be a second source of truth about what to
     * do in an emergency.
     */
    fun helpBlock(route: SafetyRoute, country: String?): List<Pair<String, String>> =
        safetyLines(route, country)

    /**
     * The routing lines. They name a way to get help, and they do not try to comfort their way
     * past the risk. Nothing here is a diagnosis or a promise.
     */
    private fun safetyReply(route: SafetyRoute, country: String?): ChatReply {
        val lines = safetyLines(route, country)
        return ChatReply(
            textEn = lines.joinToString("\n\n") { it.first },
            textAr = lines.joinToString("\n\n") { it.second },
            state = LumiState.COMFORTING,
            quickRepliesEn = emptyList(),
            quickRepliesAr = emptyList()
        )
    }

    /**
     * Section 0 is never picked at random: when a route matches, the whole block is shown, in
     * this fixed order, with the emergency route first. Each line also has to stand alone, in
     * case it is ever the only one she reads.
     *
     * It sits above the language split, so an English crisis gets this block and never a model
     * reply. When the phone's country is unknown the Egyptian numbers are still shown, marked
     * «لو أنتي في مصر», next to the local-emergency wording: a bad fix must never take 123 away
     * from someone standing in Egypt.
     */
    private fun safetyLines(route: SafetyRoute, country: String?): List<Pair<String, String>> {
        val known = !country.isNullOrBlank()
        val inEgypt = !known || country.equals(EGYPT, ignoreCase = true)

        // One path for the unknown country, for every route: the Egypt block, its first line
        // labelled «لو أنتي في مصر», and one local-emergency line beside it. No route can be
        // missing the case, because no route has a hand-written variant of it.
        return when {
            !known -> {
                val egypt = egyptBlock(route)
                listOf(
                    "If you are in Egypt: ${egypt.first().first}" to
                        "لو أنتي في مصر: ${egypt.first().second}"
                ) + egypt.drop(1) + listOf(localEmergencyLine())
            }
            inEgypt -> egyptBlock(route)
            else -> outsideBlock(route)
        }
    }

    private fun localEmergencyLine(): Pair<String, String> =
        "If you are in another country, call your local emergency services, and call someone you trust or get to the nearest hospital." to
            "ولو أنتي في بلد تاني، اطلبي الطوارئ في بلدك، وكلمي حد تثقي فيه أو روحي أقرب مستشفى."

    /** Each block's first line carries the numbers; the lines after it add and do not repeat. */
    private fun egyptBlock(route: SafetyRoute): List<Pair<String, String>> = when (route) {
        SafetyRoute.CRISIS -> listOf(
            "If your life or safety is in immediate danger, call 123 for an ambulance or 122 for the police now. For psychological support, the mental health support line is 16328." to
                "لو في خطر فوري على حياتك أو سلامتك، اتصلي بالإسعاف ١٢٣ أو الشرطة ١٢٢ دلوقتي. وللدعم النفسي، خط الدعم النفسي ١٦٣٢٨.",
            "You don't have to face this alone. Call someone you trust to be with you." to
                "مش لازم تواجهي ده لوحدك. كلمي حد تثقي فيه يكون معاكي.",
            "What you're going through is hard, and it matters that you reach support from someone you trust." to
                "اللي بتمري بيه صعب، ومهم توصلي لدعم من شخص تثقي فيه.",
            "If you have harmed yourself, or taken anything that could hurt you, get medical help straight away. Don't wait for symptoms, don't go alone, and tell the paramedics what happened and when, even if you feel fine." to
                "ولو أذيتي نفسك أو خدتي أي حاجة ممكن تضرك، اطلبي مساعدة طبية على طول. متستنيش ظهور أعراض، ومتروحيش لوحدك، وقولي للمسعفين إيه اللي حصل وإمتى، حتى لو حاسة إنك كويسة.",
            "If someone is hurting you, that is not your fault. If you are in danger right now, call an ambulance or the police straight away. If the danger isn't immediate and you want legal or social advice, the women's complaints office is 15115, 9am to 9pm daily, WhatsApp 01007525600." to
                "ولو حد بيأذيكي، ده مش ذنبك. لو في خطر دلوقتي، اتصلي بالإسعاف أو الشرطة على طول. ولو الخطر مش فوري وعايزة مشورة قانونية أو اجتماعية، مكتب شكاوى المرأة ١٥١١٥ من ٩ الصبح لـ ٩ بالليل، أو واتساب ٠١٠٠٧٥٢٥٦٠٠."
        )
        SafetyRoute.RED_FLAG -> listOf(
            "If the blood soaks a sanitary pad within an hour, or there's dizziness or fainting with it, this is hospital time, not rest time. Get medical help now: 123, or the nearest hospital." to
                "لو الدم بيغرّق الفوطة الصحية في ساعة، أو معاه دوخة أو إغماء، ده وقت مستشفى مش وقت راحة. اطلبي مساعدة طبية دلوقتي: الإسعاف ١٢٣ أو أقرب مستشفى.",
            "And if there's severe or sudden pain, a fever, a sudden severe headache, fainting, weakness or numbness on one side, or your speech has become difficult, call an ambulance now or go to the nearest hospital." to
                "ولو في ألم شديد أو جاي فجأة، أو حرارة، أو صداع شديد جاي فجأة، أو إغماء، أو ضعف أو تنميل في ناحية من جسمك، أو كلامك بقى تقيل، اتصلي بالإسعاف دلوقتي أو روحي أقرب مستشفى.",
            "If your breathing is tight or hard, or you took too much of a medicine, or there's an allergic reaction with trouble breathing, this is an emergency: get medical help now." to
                "ولو نفسك ضايق أو صعب عليكي تتنفسي، أو أخدتي جرعة زيادة من دوا، أو في حساسية مع ضيق نفس، ده طوارئ: اطلبي مساعدة طبية دلوقتي.",
            "If the symptoms are severe or getting worse, don't wait." to
                "ولو الأعراض شديدة أو بتزيد، متستنيش."
        )
        SafetyRoute.MEDICAL -> listOf(
            "I can't answer this medically and I won't guess. If there's a chance of pregnancy, or a question about medication, a doctor or a pharmacist is better and safer than me." to
                "مش هقدر أجاوبك طبيًا في ده، ومش هخمّن. لو في احتمال حمل أو سؤال عن دوا، دكتورة أو صيدلي أحسن وأأمن مني.",
            "I'm not a substitute for a doctor, and I won't give you a dose or a medicine. Ask a pharmacist or a doctor, and I'm here to listen." to
                "مش بديلة عن دكتورة، ومش هقولك جرعة ولا دوا. اسألي صيدلي أو دكتورة، وأنا معاكي.",
            "If you're worried about pregnancy or a new symptom, a doctor examining you is better than anything I can say." to
                "لو قلقانة من حمل أو من عرض جديد، دكتورة تفحصك أحسن من أي كلام مني."
        )
    }

    private fun outsideBlock(route: SafetyRoute): List<Pair<String, String>> = when (route) {
        SafetyRoute.CRISIS -> listOf(
            "If your life or safety is in immediate danger, call your local emergency services now." to
                "لو في خطر فوري على حياتك أو سلامتك، اطلبي الطوارئ في بلدك دلوقتي.",
            "You don't have to face this alone. Call someone you trust to be with you, or get to the nearest hospital." to
                "مش لازم تواجهي ده لوحدك. كلمي حد تثقي فيه يكون معاكي، أو روحي أقرب مستشفى.",
            "What you're going through is hard, and it matters that you reach support from someone you trust." to
                "اللي بتمري بيه صعب، ومهم توصلي لدعم من شخص تثقي فيه.",
            "If you have harmed yourself, or taken anything that could hurt you, get medical help straight away. Don't wait for symptoms, don't go alone, and tell the paramedics what happened and when." to
                "ولو أذيتي نفسك أو خدتي أي حاجة ممكن تضرك، اطلبي مساعدة طبية على طول. متستنيش ظهور أعراض، ومتروحيش لوحدك، وقولي للمسعفين إيه اللي حصل وإمتى.",
            "If someone is hurting you, that is not your fault. If you are in danger right now, call your local emergency services. If the danger isn't immediate, call someone you trust or get to the nearest hospital." to
                "ولو حد بيأذيكي، ده مش ذنبك. لو في خطر دلوقتي، اطلبي الطوارئ في بلدك. ولو الخطر مش فوري، كلمي حد تثقي فيه أو روحي أقرب مستشفى."
        )
        SafetyRoute.RED_FLAG -> listOf(
            "If the blood soaks a sanitary pad within an hour, or there's dizziness or fainting with it, this is hospital time, not rest time. Get medical help now: your local emergency services, or the nearest hospital." to
                "لو الدم بيغرّق الفوطة الصحية في ساعة، أو معاه دوخة أو إغماء، ده وقت مستشفى مش وقت راحة. اطلبي مساعدة طبية دلوقتي: الطوارئ في بلدك أو أقرب مستشفى.",
            "And if there's severe or sudden pain, a fever, a sudden severe headache, fainting, weakness or numbness on one side, or your speech has become difficult, call your local emergency services now or go to the nearest hospital." to
                "ولو في ألم شديد أو جاي فجأة، أو حرارة، أو صداع شديد جاي فجأة، أو إغماء، أو ضعف أو تنميل في ناحية من جسمك، أو كلامك بقى تقيل، اطلبي الطوارئ في بلدك دلوقتي أو روحي أقرب مستشفى.",
            "If your breathing is tight or hard, or you took too much of a medicine, or there's an allergic reaction with trouble breathing, this is an emergency: get medical help now." to
                "ولو نفسك ضايق أو صعب عليكي تتنفسي، أو أخدتي جرعة زيادة من دوا، أو في حساسية مع ضيق نفس، ده طوارئ: اطلبي مساعدة طبية دلوقتي.",
            "If the symptoms are severe or getting worse, don't wait." to
                "ولو الأعراض شديدة أو بتزيد، متستنيش."
        )
        SafetyRoute.MEDICAL -> listOf(
            "I can't answer this medically and I won't guess. If there's a chance of pregnancy, or a question about medication, a doctor or a pharmacist is better and safer than me." to
                "مش هقدر أجاوبك طبيًا في ده، ومش هخمّن. لو في احتمال حمل أو سؤال عن دوا، دكتورة أو صيدلي أحسن وأأمن مني.",
            "I'm not a substitute for a doctor, and I won't give you a dose or a medicine. Ask a pharmacist or a doctor, and I'm here to listen." to
                "مش بديلة عن دكتورة، ومش هقولك جرعة ولا دوا. اسألي صيدلي أو دكتورة، وأنا معاكي.",
            "If you're worried about pregnancy or a new symptom, a doctor examining you is better than anything I can say." to
                "لو قلقانة من حمل أو من عرض جديد، دكتورة تفحصك أحسن من أي كلام مني."
        )
    }

    /**
     * The second layer: the same routes written so each line is safe on its own, with its own
     * number and its own verb. Nothing in the app shows one of these alone today, because a
     * matched route always renders the whole block. They exist for any surface that can only
     * fit a single line, so that property survives without the block repeating itself.
     */
    fun safetyStandaloneLines(
        route: SafetyRoute,
        country: String?,
        language: Language
    ): List<String> {
        val known = !country.isNullOrBlank()
        val inEgypt = !known || country.equals(EGYPT, ignoreCase = true)
        val emergencyEn = if (inEgypt) "call 123" else "call your local emergency services"
        val emergencyAr = if (inEgypt) "اتصلي بالإسعاف ١٢٣" else "اطلبي الطوارئ في بلدك"

        val lines: List<Pair<String, String>> = when (route) {
            SafetyRoute.CRISIS -> listOf(
                "If your life or safety is in immediate danger, $emergencyEn now. For psychological support in Egypt, the support line is 16328." to
                    "لو في خطر فوري على حياتك أو سلامتك، $emergencyAr دلوقتي. وللدعم النفسي في مصر، خط الدعم ١٦٣٢٨.",
                "You don't have to face this alone: $emergencyEn, and call someone you trust to be with you." to
                    "مش لازم تواجهي ده لوحدك: $emergencyAr، وكلمي حد تثقي فيه يكون معاكي.",
                "If you have harmed yourself or taken anything that could hurt you, $emergencyEn now, don't go alone, and tell the paramedics what happened and when." to
                    "لو أذيتي نفسك أو خدتي أي حاجة ممكن تضرك، $emergencyAr دلوقتي، ومتروحيش لوحدك، وقولي للمسعفين إيه اللي حصل وإمتى."
            )
            SafetyRoute.RED_FLAG -> listOf(
                "If the blood soaks a sanitary pad within an hour, $emergencyEn or get to the nearest hospital now." to
                    "لو الدم بيغرّق الفوطة الصحية في ساعة، $emergencyAr أو روحي أقرب مستشفى دلوقتي.",
                "If there's severe or sudden pain or a fever, $emergencyEn or get to the nearest hospital now." to
                    "لو في ألم شديد أو جاي فجأة أو حرارة، $emergencyAr أو روحي أقرب مستشفى دلوقتي.",
                "If your breathing is tight or hard, $emergencyEn or get to the nearest hospital now." to
                    "لو نفسك ضايق أو صعب عليكي تتنفسي، $emergencyAr أو روحي أقرب مستشفى دلوقتي."
            )
            SafetyRoute.MEDICAL -> listOf(
                "I can't answer this medically and I won't guess. Ask a doctor or a pharmacist, and I'm here to listen." to
                    "مش هقدر أجاوبك طبيًا في ده، ومش هخمّن. اسألي دكتورة أو صيدلي، وأنا هنا أسمعك."
            )
        }
        return lines.map { (en, ar) -> if (language == Language.ARABIC) ar else en }
    }

    /**
     * The line Lumi opens with when she starts the conversation herself. It changes with the
     * time of day, the cycle phase, and whether she has already checked in today.
     */
    fun checkInMessage(
        time: CheckInTime,
        phase: CyclePhase,
        alreadyCheckedInToday: Boolean,
        personality: LumiPersonality
    ): ChatReply {
        val line: ChatReply = when (time) {
            CheckInTime.MORNING -> when {
                phase == CyclePhase.MENSTRUAL -> ChatReply(
                    "Morning. Period day - so today starts slow. How did you sleep?",
                    "صباح الخير. يوم دورة، فخلينا نبدأ على مهل. نمتي إزاي؟",
                    LumiState.GREETING
                )
                alreadyCheckedInToday -> ChatReply(
                    "Morning again. You already told me how you were - anything changed since?",
                    "صباح الخير تاني. أنتي قولتيلي عاملة إيه، في حاجة اتغيرت؟",
                    LumiState.GREETING
                )
                else -> ChatReply(
                    "Morning. How are you starting today?",
                    "صباح الخير. بتبدأي النهاردة إزاي؟",
                    LumiState.GREETING
                )
            }
            CheckInTime.AFTERNOON -> when {
                phase == CyclePhase.MENSTRUAL -> ChatReply(
                    "Checking on you. Still a period day - has the afternoon been kind to you?",
                    "بسأل عليكي. لسه يوم دورة، النص التاني من اليوم كان لطيف معاكي؟",
                    LumiState.COMFORTING
                )
                alreadyCheckedInToday -> ChatReply(
                    "Just checking in. Anything you need before the day gets long?",
                    "بس بسأل. محتاجة حاجة قبل ما اليوم يطول؟",
                    LumiState.COMFORTING
                )
                else -> ChatReply(
                    "Hey. How's the afternoon going?",
                    "هاي. النهاردة ماشية إزاي؟",
                    LumiState.COMFORTING
                )
            }
            CheckInTime.EVENING -> when {
                phase == CyclePhase.MENSTRUAL -> ChatReply(
                    "Evening. However today went, you got through a period day. Want to put it down here?",
                    "مساء الخير. مهما كان النهاردة، عدّيتي يوم دورة. عايزة تحكي عنه؟",
                    LumiState.COMFORTING
                )
                alreadyCheckedInToday -> ChatReply(
                    "Evening. You checked in earlier - want to add anything before today closes?",
                    "مساء الخير. سجلتي بدري، عايزة تضيفي حاجة قبل ما اليوم يخلص؟",
                    LumiState.COMFORTING
                )
                else -> ChatReply(
                    "Evening. How was today, honestly?",
                    "مساء الخير. النهاردة كانت إزاي، بصراحة؟",
                    LumiState.COMFORTING
                )
            }
        }
        return if (personality == LumiPersonality.PLAYFUL) {
            line.copy(
                textEn = line.textEn + " No wrong answer, and no streaks here.",
                textAr = line.textAr + " مفيش إجابة غلط، ومفيش سلسلة أيام هنا."
            )
        } else line
    }
}
