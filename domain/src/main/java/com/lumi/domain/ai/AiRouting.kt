package com.lumi.domain.ai

import com.lumi.domain.model.Language
import com.lumi.domain.safety.SafetyRoute

/**
 * Whether a message may go to the AI service at all.
 *
 * Three conditions, all of them required: she switched it on, the message is in English, and
 * no safety route matched. The last one is the important one: a crisis, a red flag or a medical
 * question is answered from Lumi's own fixed block and never leaves the phone.
 */
object AiRouting {

    fun useAi(enabled: Boolean, language: Language, safety: SafetyRoute?): Boolean =
        enabled && language == Language.ENGLISH && safety == null
}
