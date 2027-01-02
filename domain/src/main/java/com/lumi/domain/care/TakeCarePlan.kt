package com.lumi.domain.care

/**
 * The Take Care of Me plan.
 *
 * Seven things she can be feeling, and for each one a short plan of two or three actions. Every
 * action says why it is being suggested, how to do it, roughly how long it takes and what to do
 * instead, because a suggestion without a reason is an instruction. Nothing here claims to treat
 * anything, and nothing is tied to a cycle phase.
 */
enum class CareNeed { PAIN, SAD, STRESSED, TIRED, CANT_SLEEP, BORED, COMPANY }

data class PlanAction(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val whyAr: String,
    val whyEn: String,
    val howAr: String,
    val howEn: String,
    val minutes: Int,
    val alternativeAr: String,
    val alternativeEn: String
)

object TakeCarePlans {

    fun plan(need: CareNeed, variant: Int = 0): List<PlanAction> {
        val all = actions[need].orEmpty()
        if (all.isEmpty()) return emptyList()
        // "Different suggestions" moves the plan along instead of repeating the same three.
        val shift = ((variant % all.size) + all.size) % all.size
        val rotated = all.drop(shift) + all.take(shift)
        return rotated.take(3)
    }

    private val actions: Map<CareNeed, List<PlanAction>> = mapOf(
        CareNeed.PAIN to listOf(
            PlanAction(
                "pain-heat", "دفا على مكان الوجع", "Warmth where it hurts",
                "الدفا بيساعد بعض الناس على الوجع، ومش علاج.", "Warmth helps some people with pain. It is not a treatment.",
                "كمادة دافية أو قربة ميه سخنة، عشر دقايق وبعدين شيلها.", "A warm pad or a hot water bottle for ten minutes, then take it off.",
                10, "لو مش عندك حاجة دافية، دش دافي قصير.", "If you have nothing warm, a short warm shower."
            ),
            PlanAction(
                "pain-posture", "غيّري وضعك", "Change how you are sitting",
                "الوضع اللي قعدتي بيه ساعة بيسيب وجع لوحده.", "One position for an hour leaves its own ache.",
                "قومي، اتمططي شوية، وارجعي اقعدي وضهرك مسنود.", "Get up, stretch a little, sit back down with your back supported.",
                5, "لو القعاد صعب، اتسندي على جنبك بمخدة.", "If sitting is hard, lie on your side with a pillow."
            ),
            PlanAction(
                "pain-note", "سجّلي الوجع", "Note the pain down",
                "لو الوجع زاد أو بقى مختلف، الكلام المكتوب بيساعد حد متخصص.", "If it gets worse or changes, notes help a specialist.",
                "اكتبي في اليوميات: إمتى بدأ، وفين، وقوته من واحد لعشرة.", "Write in the journal: when it started, where, and how strong out of ten.",
                3, "لو مش عايزة تكتبي، قوليلي وأنا أسجله معاكي.", "If you would rather not write, tell me and I will note it with you."
            )
        ),
        CareNeed.SAD to listOf(
            PlanAction(
                "sad-line", "سطر واحد بس", "One line only",
                "الكتابة الصغيرة بتطلّع اللي في دماغك من غير ما تحتاج ترتّبه.", "A small line gets it out of your head without needing order.",
                "اكتبي جملة واحدة عن اللي مضايقك، مش أكتر.", "Write one sentence about what is upsetting you. Not more.",
                3, "لو مش عايزة تكتبي، قوليها لومي في الشات.", "If you would rather not write, say it to Lumi in the chat."
            ),
            PlanAction(
                "sad-drink", "حاجة دافية في إيدك", "Something warm in your hand",
                "الحاجة الدافية بتدي جسمك حاجة يعملها، وده بيهدي شوية.", "Something warm gives your body something to do, and that settles it a bit.",
                "اعملي شاي أو ينسون، واشربيه وإنتي قاعدة.", "Make tea or anise and drink it sitting down.",
                8, "لو مش عايزة تشربي، غسل إيديكي بميه دافية.", "If you do not want a drink, wash your hands with warm water."
            ),
            PlanAction(
                "sad-person", "رسالة لحد واحد", "One message to one person",
                "مش لازم تحكي كل حاجة، رسالة صغيرة كفاية.", "You do not have to explain anything. One small message is enough.",
                "ابعتيله: وحشتيني، إزيك؟", "Send them: I missed you, how are you?",
                2, "لو مش عايزة تكلمي حد، أنا هنا في الشات.", "If you do not want to message anyone, I am here in the chat."
            )
        ),
        CareNeed.STRESSED to listOf(
            PlanAction(
                "stress-breath", "تنفس بطيء دقيقتين", "Two minutes of slow breathing",
                "نتنفس بالراحة سوا شوية.", "Let us breathe together, easy, for a bit.",
                "شهيق أربعة، حبس أربعة، زفير ستة. كرريها خمس مرات.", "In for four, hold for four, out for six. Five rounds.",
                2, "لو التنفس مش مرتاح، افتحي الشباك واقعدي دقيقة.", "If the breathing is not comfortable, open a window and sit for a minute."
            ),
            PlanAction(
                "stress-jaw", "افكّي فكّك وكتفك", "Unclench your jaw and shoulders",
                "التوتر بيقعد في الفك والكتف من غير ما نحس.", "Stress sits in the jaw and shoulders without us noticing.",
                "حطي لسانك ورا سنانك، ونزّلي كتفك، وكرريها تلات مرات.", "Rest your tongue behind your teeth, drop your shoulders, three times.",
                1, "لو لسه مشدودة، دلكي كتفك بإيدك التانية.", "If you are still tight, rub the shoulder with your other hand."
            ),
            PlanAction(
                "stress-outside", "خمس دقايق بره", "Five minutes outside",
                "تغيير المكان بيكسر الدوشة اللي في دماغك.", "Changing place breaks the noise in your head.",
                "انزلي تحت البيت أو اقعدي على الشباك خمس دقايق من غير موبايل.", "Go downstairs or sit by a window for five minutes without your phone.",
                5, "لو مش قادرة تنزلي، قومي وغيّري الأوضة.", "If you cannot go out, get up and change rooms."
            )
        ),
        CareNeed.TIRED to listOf(
            PlanAction(
                "tired-lie", "اتمددي عشر دقايق", "Lie down for ten minutes",
                "الراحة القصيرة بترجّع شوية طاقة من غير ما تحتاج تنامي.", "A short rest gives some energy back without needing to sleep.",
                "اقفلي النور، واتمددي من غير موبايل، ولو نمتي خلاص.", "Lights off, lie down without your phone. If you fall asleep, fine.",
                10, "لو مش قادرة تمددي، اقعدي وارجعي ضهرك لورا.", "If you cannot lie down, sit and lean back."
            ),
            PlanAction(
                "tired-food", "حاجة صغيرة تاكليها", "Something small to eat",
                "الجوع بيبان كإرهاق كتير من الوقت.", "Hunger often shows up as tiredness.",
                "تمر أو موزة أو ساندوتش صغير، وحاجة تشربيها.", "A date, a banana or a small sandwich, and something to drink.",
                5, "لو مش جيعانة، اشربي ميه بس.", "If you are not hungry, just drink water."
            ),
            PlanAction(
                "tired-one-thing", "حاجة واحدة من القايمة", "One thing off the list",
                "النهاردة مش محتاجة تخلصي كل حاجة.", "Today does not need everything finished.",
                "اختاري حاجة واحدة بس، وسيبي الباقي بكرة.", "Pick one thing only and leave the rest for tomorrow.",
                2, "لو مفيش حاجة لازم تحصل، سيبيها كلها.", "If nothing has to happen today, leave all of it."
            )
        ),
        CareNeed.CANT_SLEEP to listOf(
            PlanAction(
                "sleep-phone", "سيبي الموبايل على جنب", "Put the phone aside",
                "الشاشة بتخلّي الدماغ فايق أكتر.", "The screen keeps the brain awake.",
                "حطيه على الشاحن بعيد عن السرير، وسيبه عشر دقايق.", "Put it on charge away from the bed for ten minutes.",
                10, "لو محتاجة الموبايل للمنبه، حطيه في وضع صامت.", "If you need it as an alarm, put it on silent."
            ),
            PlanAction(
                "sleep-breath", "نفس بطيء من غير حساب", "Slow breath, no counting",
                "من غير عدّ عشان ترتاحي.", "No counting, so it stays restful.",
                "شهيق هادي وزفير أطول، عشر مرات، وخلاص.", "A quiet breath in and a longer breath out, ten times.",
                3, "لو مش مرتاح، جرّبي تسمعي حاجة هادية.", "If it is not comfortable, try something calm to listen to."
            ),
            PlanAction(
                "sleep-write", "اكتبي اللي بيلف", "Write down what is spinning",
                "اللي مكتوب مش محتاج تفتكريه.", "What is written down does not need remembering.",
                "اكتبي تلات جمل عن اللي شاغلك، وسيبي الورقة جنبك.", "Write three sentences about what is on your mind and leave the paper beside you.",
                4, "لو مش عايزة تكتبي، قوليلي وأنا أسمعك.", "If you would rather not write, tell me and I will listen."
            )
        ),
        CareNeed.BORED to listOf(
            PlanAction(
                "bored-song", "أغنية كنتي بتحبيها", "A song you used to love",
                "الأغنية القديمة بتفتكرك بحاجة حلوة.", "An old song reminds you of something good.",
                "شغّليها واقعدي تسمعيها للآخر.", "Play it and listen to the end.",
                4, "لو مش عايزة تسمعي، دندنيها في دماغك.", "If you do not want to listen, hum it in your head."
            ),
            PlanAction(
                "bored-tidy", "حاجة صغيرة تترتب", "One small thing tidied",
                "حاجة واحدة مرتّبة بتغيّر شكل المكان.", "One tidied thing changes how the room feels.",
                "درج واحد أو ترابيزة واحدة، وبس.", "One drawer or one table. That is all.",
                8, "لو مش عايزة ترتبي، شوفي حاجة من صندوق راحتك.", "If you would rather not tidy, look at something in your comfort kit."
            ),
            PlanAction(
                "bored-draw", "خطوط على ورق", "Lines on paper",
                "الرسم من غير هدف بيسلّي الدماغ.", "Drawing with no purpose entertains the brain.",
                "ورقة وقلم، وارسمي خطوط عشوائية لحد ما تحسي إنك خلاص.", "Paper and pen. Draw random lines until you feel done.",
                6, "لو مش عايزة ترسمي، اعملي قايمة حاجات بتحبيها.", "If you would rather not draw, make a list of things you like."
            )
        ),
        CareNeed.COMPANY to listOf(
            PlanAction(
                "company-lumi", "اتكلمي معايا", "Talk to me",
                "أنا مش بديل عن حد، بس أنا موجودة أسمعك.", "I am not a replacement for a person, but I am here to listen.",
                "افتحي الشات وقوليلي أي حاجة، حتى لو مش مرتبة.", "Open the chat and tell me anything, even if it is not tidy.",
                5, "لو مش عايزة تتكلمي، اقعدي معايا في السكوت.", "If you would rather not talk, sit with me in the silence."
            ),
            PlanAction(
                "company-call", "مكالمة قصيرة", "A short call",
                "صوت حد مألوف بيفرق أكتر من رسالة.", "A familiar voice does more than a message.",
                "اتصلي بواحد بس، وقولي إنك مش محتاجة حاجة، بس عايزة تسمعي صوته.", "Call one person and say you do not need anything, you just wanted to hear them.",
                10, "لو مفيش حد متاح، ابعتيله رسالة صوتية.", "If nobody is free, send a voice note."
            ),
            PlanAction(
                "company-out", "اقعدي بره عشر دقايق", "Sit outside for ten minutes",
                "الوحدة بتبان أخف وسط ناس.", "Loneliness feels lighter among people.",
                "انزلي قعدة تحت البيت، أو اقعدي على قهوة قريبة من غير ما تتكلمي مع حد.", "Sit downstairs, or at a nearby cafe, without having to talk to anyone.",
                10, "لو مش قادرة تنزلي، اقعدي على الشباك.", "If you cannot go out, sit by the window."
            )
        )
    )
}
