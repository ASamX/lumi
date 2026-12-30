package com.lumi.domain.usecase

import com.lumi.domain.model.CycleCalculator
import com.lumi.domain.model.CycleEstimate
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiMessage
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.NourishItem
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.NourishRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject

class GetCycleEstimateUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<CycleEstimate> =
        combine(cycleRepository.observeEntries(), cycleRepository.observeSettings()) { entries, settings ->
            CycleCalculator.estimate(entries, settings, today)
        }
}

class GetSuggestionUseCase @Inject constructor(
    private val nourishRepository: NourishRepository
) {
    operator fun invoke(preferences: UserPreferences, date: LocalDate = LocalDate.now()): NourishItem? =
        nourishRepository.suggestion(preferences, date)
}

/**
 * Lumi's replies are a small offline script for now. There is no server and no model call.
 */
class TalkToLumiUseCase @Inject constructor() {

    operator fun invoke(input: String, personality: LumiPersonality, language: Language): LumiMessage {
        val text = input.lowercase()
        fun msg(en: String, ar: String, state: LumiState = LumiState.COMFORTING) =
            LumiMessage(textEn = en, textAr = ar, state = state)

        val tired = listOf("tired", "exhausted", "sleep", "تعبان", "مرهق", "نوم").any { text.contains(it) }
        val low = listOf("sad", "low", "cry", "زعلان", "مكتئب", "حزين").any { text.contains(it) }
        val tense = listOf("angry", "annoyed", "irritable", "عصبي", "متضايق", "متنرفز").any { text.contains(it) }

        return when {
            tired -> msg(
                "You sound tired. Rest is allowed, whenever you need it.",
                "باين عليكي تعبانة. الراحة مسموحة، وقت ما تحتاجيها.",
                LumiState.COMFORTING
            )
            low -> msg(
                "I'm here. You don't have to explain anything.",
                "أنا هنا. مش لازم تشرحي حاجة.",
                LumiState.COMFORTING
            )
            tense -> msg(
                "That feeling is allowed. Let's keep the next few minutes gentle.",
                "الإحساس ده مسموح. خلّي الدقايق الجاية هادية.",
                LumiState.COMFORTING
            )
            else -> when (personality) {
                LumiPersonality.PLAYFUL -> msg(
                    "I'm listening. Want a small distraction, or should I just sit with you?",
                    "أنا سامعة. عايزة حاجة تشغلك شوية، ولا أقعد معاكي بس؟",
                    LumiState.THINKING
                )
                LumiPersonality.BALANCED -> msg(
                    "Tell me what today feels like, and I'll keep it simple.",
                    "قوليلي النهاردة حاسّة بإيه، وأنا هخلّيها بسيطة.",
                    LumiState.THINKING
                )
                LumiPersonality.GENTLE -> msg(
                    "I'm here, and I'm not going anywhere. What do you need right now?",
                    "أنا هنا ومش ماشية. محتاجة إيه دلوقتي؟",
                    LumiState.COMFORTING
                )
            }
        }
    }
}
