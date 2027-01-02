package com.lumi.data.ai

import android.util.Log
import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.AI_CALLS_COUNT
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.AI_CALLS_DAY
import com.lumi.domain.ai.AiReplyProvider
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiPersonality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Calls the project's own Worker for a reply, and gives up quickly and quietly.
 *
 * Two guards, both on this side because the free allowance is what keeps this at zero cost:
 * a local daily cap of [DAILY_CAP] calls, and a short timeout. Anything other than a clean 200
 * with text returns null, and the conversation falls back to Lumi's written personality.
 */
@Singleton
class LumiAiClient @Inject constructor(
    private val preferences: PreferencesDataSource
) : AiReplyProvider {

    override suspend fun reply(
        message: String,
        language: Language,
        personality: LumiPersonality,
        phase: CyclePhase
    ): String? = withContext(Dispatchers.IO) {
        if (!canSpendToday()) return@withContext null
        runCatching {
            val body = JSONObject()
                .put("message", message.take(600))
                .put("language", language.name)
                .put("personality", personality.name)
                .put("phase", phase.name)
                .toString()

            val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode != 200) {
                connection.disconnect()
                return@runCatching null
            }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            JSONObject(text).optString("reply").takeIf { it.isNotBlank() }
        }.onFailure { Log.w("LumiAi", "reply skipped: ${it.message}") }
            .getOrNull()
            ?.also { countToday() }
    }

    private suspend fun canSpendToday(): Boolean {
        val prefs = preferences.data.first()
        val today = LocalDate.now().toString()
        if (prefs[AI_CALLS_DAY] != today) return true
        return (prefs[AI_CALLS_COUNT] ?: 0) < DAILY_CAP
    }

    private suspend fun countToday() {
        val today = LocalDate.now().toString()
        preferences.edit { prefs ->
            if (prefs[AI_CALLS_DAY] != today) {
                prefs[AI_CALLS_DAY] = today
                prefs[AI_CALLS_COUNT] = 1
            } else {
                prefs[AI_CALLS_COUNT] = (prefs[AI_CALLS_COUNT] ?: 0) + 1
            }
        }
    }

    private companion object {
        const val ENDPOINT = "https://lumi.abdulrahman-s-darwish.workers.dev/api/lumi-reply"
        const val DAILY_CAP = 60
    }
}
