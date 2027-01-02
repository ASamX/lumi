package com.lumi.domain.ai

import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality

/**
 * Optional AI replies. Returns null whenever the answer is not available - offline, over the
 * daily allowance, or the service failing - and the caller then answers from Lumi's own words.
 */
interface AiReplyProvider {
    suspend fun reply(
        message: String,
        language: Language,
        personality: LumiPersonality,
        phase: CyclePhase
    ): String?
}
