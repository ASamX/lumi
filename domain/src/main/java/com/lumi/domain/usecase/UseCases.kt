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
        val pain = listOf("pain", "cramp", "hurt", "وجع", "مغص", "ألم").any { text.contains(it) }
        val sad = listOf("sad", "low", "cry", "زعلان", "مكتئب", "حزين").any { text.contains(it) }
        val angry = listOf("angry", "annoyed", "irritable", "عصبي", "متضايق", "متنرفز").any { text.contains(it) }

        return when {
            pain -> msg(
                "Cramps are heavy. A warm compress on your belly and a warm drink can soften the edge. Go slow today.",
                "المغص تقيل. كمادة دافية على بطنك ومشروب دافي بيهدّوا شوية. خدي يومك بهدوء.",
                LumiState.COMFORTING
            )
            tired -> msg(
                "You sound tired. Rest is not a reward you have to earn. Can you lie down for ten minutes?",
                "باين عليكي تعبانة. الراحة مش حاجة لازم تستاهليها. تقدري تنامي عشر دقايق؟",
                LumiState.COMFORTING
            )
            sad -> msg(
                "I'm here. You don't have to explain anything. One slow breath with me?",
                "أنا هنا. مش لازم تشرحي حاجة. نفس واحد بطيء معايا؟",
                LumiState.COMFORTING
            )
            angry -> msg(
                "That feeling is allowed. Let's make the next ten minutes gentler, not bigger.",
                "الإحساس ده مسموح. خلّي العشر دقايق الجاية أهدى، مش أكبر.",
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
