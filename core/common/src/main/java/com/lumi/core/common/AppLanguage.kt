package com.lumi.core.common

import com.lumi.domain.model.Language

/**
 * The language the app is in, resolved from disk before the first frame that draws text.
 *
 * Every screen used to keep its own copy of the language inside its view model state, seeded with
 * a guess: Care, the comfort kit, the journal, visit preparation and the visit summary seeded
 * Arabic, while the cycle screen, period details and the account screen seeded English. On a phone
 * set to the other language the screen drew the guess for its first frame and swapped to the real
 * one a moment later, which reads as text appearing and then vanishing. The stored choice is read
 * once at launch, before anything is composed, and every screen seeds from here, so there is no
 * second value to swap in.
 */
object AppLanguage {
    @Volatile
    var current: Language = Language.ENGLISH
}
