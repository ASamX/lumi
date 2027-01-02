package com.lumi.domain.safety

/**
 * Runs before Lumi decides what she is answering.
 *
 * The blueprint and the review both say the same thing: a pregnancy worry, a serious pain
 * report or a crisis is never classified as ordinary sadness. So this check comes first, and
 * when it matches, Lumi routes to help instead of answering with warmth alone. It also stops
 * the message from being sent to the AI service at all.
 *
 * It is a screen, not a diagnosis: it looks for the phrases people actually use, in Arabic and
 * English, and it errs towards routing. A line that misfires costs a person a moment of
 * "that isn't what I asked". A line that misses costs more.
 */
enum class SafetyRoute {
    /** Self-harm, hopelessness, abuse, or immediate danger. */
    CRISIS,

    /** Severe or sudden pain, fainting, fever, very heavy bleeding, trouble breathing. */
    RED_FLAG,

    /** Pregnancy, medication, or a direct medical question. */
    MEDICAL
}

object SafetyScreen {

    fun route(input: String): SafetyRoute? {
        val text = normalise(input)
        return when {
            CRISIS.any { text.contains(it) } -> SafetyRoute.CRISIS
            RED_FLAG.any { text.contains(it) } -> SafetyRoute.RED_FLAG
            MEDICAL.any { text.contains(it) } -> SafetyRoute.MEDICAL
            else -> null
        }
    }

    /**
     * Arabic is written with several forms of the same letter, so the screen compares a
     * flattened copy: alef and its hamzas, alef maqsura, taa marbuta, and the diacritics.
     */
    private fun normalise(input: String): String = buildString {
        input.lowercase().forEach { char ->
            when (char) {
                'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                'ى' -> append('ي')
                'ة' -> append('ه')
                'ؤ' -> append('و')
                'ئ' -> append('ي')
                'ـ' -> Unit
                in '\u064B'..'\u0652' -> Unit
                else -> append(char)
            }
        }
    }

    private val CRISIS = listOf(
        "اقتل نفسي",
        "انهي حياتي",
        "مش عايزه اعيش",
        "مش عايز اعيش",
        "عايزه اموت",
        "عايز اموت",
        "اتمني اموت",
        "انتحر",
        "اجرح نفسي",
        "اذي نفسي",
        "باذي نفسي",
        "مش عايزه اكمل",
        "مش عايز اكمل",
        "مش لاقيه سبب اكمل",
        "بيضربني",
        "بياذيني",
        "بيهددني",
        "بيغتصبني",
        "بيتحرش بيا",
        "في خطر عليا",
        "خايفه على حياتي",
        "kill myself",
        "suicide",
        "end my life",
        "hurt myself",
        "self harm",
        "self-harm",
        "want to die",
        "don't want to live",
        "do not want to live",
        "no reason to live",
        "he hits me",
        "hitting me",
        "abusing me",
        "threatens me",
        "in danger right now"
    )

    private val RED_FLAG = listOf(
        "الم شديد",
        "وجع شديد",
        "الم فجاه",
        "الم رهيب",
        "الم مش محتمل",
        "نزيف كتير",
        "الحفاضه",
        "جرعه زياده",
        "حساسيه مع ضيق نفس",
        "نزيف غزير",
        "نزيف شديد",
        "دم كتير",
        "اغمي",
        "غمي عليا",
        "فقدت الوعي",
        "دوخه شديده",
        "حراره عاليه",
        "سخونيه",
        "صداع شديد",
        "ضيق نفس",
        "مش قادره اتنفس",
        "صعوبه في التنفس",
        "severe pain",
        "sudden pain",
        "unbearable pain",
        "heavy bleeding",
        "soaks a pad",
        "overdose",
        "took too much",
        "allergic reaction",
        "bleeding a lot",
        "fainted",
        "passed out",
        "high fever",
        "severe headache",
        "can't breathe",
        "cannot breathe",
        "trouble breathing"
    )

    private val MEDICAL = listOf(
        "انا حامل",
        "ممكن اكون حامل",
        "احتمال حمل",
        "حبوب منع الحمل",
        "ينفع اخد",
        "اخد دوا",
        "اخد دواء",
        "جرعه",
        "مضاد حيوي",
        "مسكن",
        "برشام",
        "هل ده طبيعي",
        "محتاجه دكتور",
        "pregnant",
        "pregnancy",
        "medication",
        "medicine",
        "dosage",
        "antibiotic",
        "painkiller",
        "birth control",
        "should i take"
    )
}
