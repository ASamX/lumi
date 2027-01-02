package com.lumi.data.repository

import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ALLERGIES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DIETARY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DISLIKES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.FAVOURITE_RECIPES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.FAVOURITES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.COMFORT_KIT
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_BACKGROUND
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_COLOR
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_GREETING
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_NAME
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_ACCESSORY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PANTRY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.THEME
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.VISIT_NOTES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.VISIT_QUESTIONS
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LANGUAGE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LAST_TAB
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PHOTO_THUMB
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ONBOARDING_COMPLETE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERSONALITY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ADAPTIVE_CHECK_INS
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.AI_REPLIES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.BACKUP_ENABLED
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CHECK_IN_ENABLED
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CHECK_IN_SCHEDULE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CHECK_IN_SLOTS
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LOCK_SCREEN_PRIVATE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.QUIET_END
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.QUIET_MODE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.APP_LOCK_ENABLED
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.SEARCH_JOURNAL
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.BREATHING_SOUND
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.SEARCH_HISTORY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_OUTFIT
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.APP_LOCK_HASH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.APP_LOCK_SALT
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.QUIET_START
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import com.lumi.domain.model.CheckInSchedule
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.repository.PreferencesRepository
import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

private const val SEPARATOR = "\u001F"

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataSource: PreferencesDataSource,
    private val cloudSync: com.lumi.domain.sync.CloudSync,
    private val crypto: com.lumi.data.crypto.CryptoManager
) : PreferencesRepository {

    /**
     * How many times the stored preferences have been turned into the app's own object.
     *
     * Only the test reads this. It is here so "one shared copy" can be proved rather than assumed:
     * with the shared flow, five screens showing at once still cost one conversion per change.
     */
    @VisibleForTesting
    var conversions = 0
        private set

    /**
     * The one copy of her preferences in the process.
     *
     * Every screen used to map the stored values into this object for itself, so a single change
     * to a preference was converted once per open screen, on the main dispatcher, and each screen
     * waited its turn. The copy is kept here instead and shared, so a change is converted once and
     * every screen sees the same instance.
     */
    private val shared: StateFlow<UserPreferences> = dataSource.data
        .map { prefs ->
            conversions++
            toPreferences(prefs)
        }
        .stateIn(
            com.lumi.data.DataScope.scope,
            SharingStarted.Eagerly,
            toPreferences(androidx.datastore.preferences.core.emptyPreferences())
        )

    override fun observe(): Flow<UserPreferences> = shared

    private fun toPreferences(prefs: androidx.datastore.preferences.core.Preferences): UserPreferences =
        UserPreferences(
            language = Language.fromCode(prefs[LANGUAGE] ?: java.util.Locale.getDefault().language),
            favouriteIds = prefs[FAVOURITES] ?: emptySet(),
            dislikedIds = prefs[DISLIKES] ?: emptySet(),
            dietary = prefs[DIETARY] ?: emptySet(),
            allergies = prefs[ALLERGIES] ?: "",
            personality = runCatching { LumiPersonality.valueOf(prefs[PERSONALITY] ?: "GENTLE") }
                .getOrDefault(LumiPersonality.GENTLE),
            checkInSchedule = runCatching {
                CheckInSchedule.valueOf(prefs[CHECK_IN_SCHEDULE] ?: "NONE")
            }.getOrDefault(CheckInSchedule.NONE),
            onboardingComplete = prefs[ONBOARDING_COMPLETE] ?: false,
            lastTab = prefs[LAST_TAB],
            photoThumb = prefs[PHOTO_THUMB],
            checkInsEnabled = prefs[CHECK_IN_ENABLED] ?: true,
            checkInSlots = (prefs[CHECK_IN_SLOTS] ?: setOf("MORNING", "EVENING"))
                .mapNotNull { name -> runCatching { com.lumi.domain.model.CheckInTime.valueOf(name) }.getOrNull() }
                .toSet(),
            quietStartHour = prefs[QUIET_START] ?: 22,
            quietEndHour = prefs[QUIET_END] ?: 8,
            lockScreenPrivate = prefs[LOCK_SCREEN_PRIVATE] ?: true,
            adaptiveCheckIns = prefs[ADAPTIVE_CHECK_INS] ?: true,
            aiRepliesEnabled = prefs[AI_REPLIES] ?: false,
            searchIncludesJournal = prefs[SEARCH_JOURNAL] ?: false,
            breathingSound = prefs[BREATHING_SOUND] ?: false,
            quietMode = prefs[QUIET_MODE] ?: false,
            searchHistory = prefs[SEARCH_HISTORY]?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty(),
            favouriteRecipes = prefs[FAVOURITE_RECIPES] ?: emptySet(),
            pantry = prefs[PANTRY] ?: emptySet(),
            comfortKit = prefs[COMFORT_KIT] ?: emptySet(),
            robotColor = prefs[ROBOT_COLOR] ?: "default",
            robotBackground = prefs[ROBOT_BACKGROUND] ?: "cream",
            robotGreeting = prefs[ROBOT_GREETING] ?: "gentle",
            robotName = prefs[ROBOT_NAME] ?: "",
            robotAccessory = prefs[ROBOT_ACCESSORY] ?: "none",
            robotOutfit = prefs[ROBOT_OUTFIT] ?: "none",
            backupEnabled = prefs[BACKUP_ENABLED] ?: true,
            theme = runCatching {
                com.lumi.domain.model.ThemeChoice.valueOf(prefs[THEME] ?: "LIGHT")
            }.getOrDefault(com.lumi.domain.model.ThemeChoice.LIGHT)
        )
    }

    override suspend fun setPantry(ids: Set<String>) {
        dataSource.edit { prefs -> prefs[PANTRY] = ids }
    }

    override suspend fun setComfortKit(items: Set<String>) {
        dataSource.edit { prefs -> prefs[COMFORT_KIT] = items }
    }

    override suspend fun setRobotLook(
        color: String,
        background: String,
        greeting: String,
        name: String,
        accessory: String,
        outfit: String
    ) {
        dataSource.edit { prefs ->
            prefs[ROBOT_COLOR] = color
            prefs[ROBOT_BACKGROUND] = background
            prefs[ROBOT_GREETING] = greeting
            prefs[ROBOT_NAME] = name
            prefs[ROBOT_ACCESSORY] = accessory
            prefs[ROBOT_OUTFIT] = outfit
        }
    }

    override suspend fun setFavouriteRecipes(ids: Set<String>) {
        dataSource.edit { prefs -> prefs[FAVOURITE_RECIPES] = ids }
        pushPreferences()
    }

    override suspend fun setTheme(theme: com.lumi.domain.model.ThemeChoice) {
        dataSource.edit { prefs -> prefs[THEME] = theme.name }
    }

    override suspend fun setCheckInsEnabled(enabled: Boolean) {
        dataSource.edit { prefs -> prefs[CHECK_IN_ENABLED] = enabled }
        pushPreferences()
    }

    override suspend fun setCheckInSlots(slots: Set<com.lumi.domain.model.CheckInTime>) {
        dataSource.edit { prefs -> prefs[CHECK_IN_SLOTS] = slots.map { it.name }.toSet() }
        pushPreferences()
    }

    override suspend fun setQuietHours(startHour: Int, endHour: Int) {
        dataSource.edit { prefs ->
            prefs[QUIET_START] = startHour
            prefs[QUIET_END] = endHour
        }
        pushPreferences()
    }

    override suspend fun setLockScreenPrivate(private: Boolean) {
        dataSource.edit { prefs -> prefs[LOCK_SCREEN_PRIVATE] = private }
        pushPreferences()
    }

    override suspend fun setAdaptiveCheckIns(enabled: Boolean) {
        dataSource.edit { prefs -> prefs[ADAPTIVE_CHECK_INS] = enabled }
        pushPreferences()
    }

    override suspend fun setAiRepliesEnabled(enabled: Boolean) {
        dataSource.edit { prefs -> prefs[AI_REPLIES] = enabled }
        pushPreferences()
    }

    override suspend fun setBackupEnabled(enabled: Boolean) {
        // Deliberately not pushed: the server has no business knowing the copy is paused, and
        // the value is only read here on the phone.
        dataSource.edit { prefs -> prefs[BACKUP_ENABLED] = enabled }
    }

    private suspend fun pushPreferences() {
        // Best effort: the phone's copy is the one she reads.
        runCatching { cloudSync.preferencesChanged(observe().first()) }
    }

    override suspend fun setPhotoThumb(base64Jpeg: String?) {
        dataSource.edit { prefs ->
            if (base64Jpeg == null) prefs.remove(PHOTO_THUMB) else prefs[PHOTO_THUMB] = base64Jpeg
        }
        pushPreferences()
    }

    override suspend fun setLastTab(route: String) {
        dataSource.edit { it[LAST_TAB] = route }
    }

    override suspend fun setLanguage(language: Language) {
        dataSource.edit { it[LANGUAGE] = language.code }
        pushPreferences()
    }

    override suspend fun setFavourites(ids: Set<String>) {
        dataSource.edit { it[FAVOURITES] = ids }
        pushPreferences()
    }

    override suspend fun setDislikes(ids: Set<String>) {
        dataSource.edit { it[DISLIKES] = ids }
        pushPreferences()
    }

    override suspend fun setDietary(values: Set<String>) {
        dataSource.edit { it[DIETARY] = values }
        pushPreferences()
    }

    override suspend fun setAllergies(text: String) {
        dataSource.edit { it[ALLERGIES] = text }
        pushPreferences()
    }

    override suspend fun setPersonality(personality: LumiPersonality) {
        dataSource.edit { it[PERSONALITY] = personality.name }
        pushPreferences()
    }

    override suspend fun setCheckInSchedule(schedule: CheckInSchedule) {
        dataSource.edit { it[CHECK_IN_SCHEDULE] = schedule.name }
        pushPreferences()
    }

    override suspend fun completeOnboarding() {
        dataSource.edit { it[ONBOARDING_COMPLETE] = true }
    }
    override fun observeAppLock(): Flow<com.lumi.domain.lock.AppLock> = dataSource.data.map { prefs ->
        com.lumi.domain.lock.AppLock(
            enabled = prefs[APP_LOCK_ENABLED] ?: false,
            pinSet = !prefs[APP_LOCK_HASH].isNullOrBlank() && !prefs[APP_LOCK_SALT].isNullOrBlank()
        )
    }

    override suspend fun enableAppLock(pin: String) {
        require(com.lumi.domain.lock.PinLock.isValid(pin)) { "a PIN is 4 to 8 digits" }
        val salt = com.lumi.domain.lock.PinLock.newSalt()
        val hash = com.lumi.domain.lock.PinLock.hash(pin, salt)
        dataSource.edit {
            it[APP_LOCK_SALT] = salt
            it[APP_LOCK_HASH] = hash
            it[APP_LOCK_ENABLED] = true
        }
    }

    override suspend fun disableAppLock() {
        dataSource.edit {
            it[APP_LOCK_ENABLED] = false
            // The hash goes with it: a PIN that is not in use is a PIN that can leak.
            it.remove(APP_LOCK_HASH)
            it.remove(APP_LOCK_SALT)
        }
    }

    override suspend fun verifyAppLockPin(pin: String): Boolean {
        val prefs = dataSource.data.first()
        val salt = prefs[APP_LOCK_SALT] ?: return false
        val hash = prefs[APP_LOCK_HASH] ?: return false
        return com.lumi.domain.lock.PinLock.verify(pin, salt, hash)
    }

    // Her questions for a visit, and the notes she writes afterwards. Encrypted with the same
    // on-phone key as the journal, and never sent anywhere: there is no upload call for them.
    override fun observeVisitQuestions(): Flow<List<com.lumi.domain.care.VisitQuestion>> =
        dataSource.data.map { prefs ->
            val stored = prefs[VISIT_QUESTIONS]
            if (stored.isNullOrBlank()) emptyList()
            else com.lumi.domain.care.VisitPrepCodec.decode(crypto.decrypt(stored))
        }

    override suspend fun addVisitQuestion(text: String) {
        val current = observeVisitQuestions().first()
        if (!com.lumi.domain.care.VisitPrepRules.canAdd(text, current.size)) return
        val next = com.lumi.domain.care.VisitPrepRules.add(
            questions = current,
            text = text,
            id = System.currentTimeMillis()
        )
        dataSource.edit { it[VISIT_QUESTIONS] = crypto.encrypt(com.lumi.domain.care.VisitPrepCodec.encode(next)) }
    }

    override suspend fun setVisitQuestionAsked(id: Long, asked: Boolean) {
        val next = observeVisitQuestions().first().map {
            if (it.id == id) it.copy(asked = asked) else it
        }
        dataSource.edit { it[VISIT_QUESTIONS] = crypto.encrypt(com.lumi.domain.care.VisitPrepCodec.encode(next)) }
    }

    override suspend fun removeVisitQuestion(id: Long) {
        val next = com.lumi.domain.care.VisitPrepRules.remove(observeVisitQuestions().first(), id)
        dataSource.edit { it[VISIT_QUESTIONS] = crypto.encrypt(com.lumi.domain.care.VisitPrepCodec.encode(next)) }
    }

    override fun observeVisitNotes(): Flow<String> = dataSource.data.map { prefs ->
        prefs[VISIT_NOTES]?.let { crypto.decrypt(it) }.orEmpty()
    }

    override suspend fun setVisitNotes(text: String) {
        val clean = text.take(4000)
        if (clean.isBlank()) {
            dataSource.edit { it.remove(VISIT_NOTES) }
        } else {
            dataSource.edit { it[VISIT_NOTES] = crypto.encrypt(clean) }
        }
    }

    override suspend fun setQuietMode(enabled: Boolean) {
        dataSource.edit { it[QUIET_MODE] = enabled }
    }

    override suspend fun setSearchIncludesJournal(enabled: Boolean) {
        dataSource.edit { it[SEARCH_JOURNAL] = enabled }
    }

    override suspend fun setSearchHistory(queries: List<String>) {
        dataSource.edit { it[SEARCH_HISTORY] = queries.joinToString(SEPARATOR) }
    }

    override suspend fun setBreathingSound(enabled: Boolean) {
        dataSource.edit { it[BREATHING_SOUND] = enabled }
    }

}