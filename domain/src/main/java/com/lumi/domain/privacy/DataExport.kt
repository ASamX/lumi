package com.lumi.domain.privacy

import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.Language
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.UserPreferences
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The words for a mood and a symptom, supplied by the app so there is one place they live. */
data class ExportLabels(
    val language: Language,
    val mood: (Mood) -> String,
    val symptom: (Symptom) -> String
)

/**
 * Builds the one readable file that is her copy of her records: periods, check-ins, and the
 * settings the app runs on.
 *
 * The journal is deliberately absent. The journal screen promises that her words never leave the
 * phone, and an export that carried them out would make that promise false, so this file says in
 * words that the journal is not in it.
 *
 * Deliberately plain text: it opens on any phone, in any editor, without the app. Dates are
 * written as YYYY-MM-DD so a range never reads backwards in Arabic.
 */
object DataExport {

    private val date = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private fun heading(language: Language, key: String): String {
        val ar = language == Language.ARABIC
        return when (key) {
            "title" -> if (ar) "لومي — سجلاتي" else "Lumi - my records"
            "made" -> if (ar) "اتعمل في" else "Made on"
            "account" -> if (ar) "الحساب" else "Account"
            "periods" -> if (ar) "الدورة" else "Periods"
            "checkIns" -> if (ar) "التسجيلات اليومية" else "Daily check-ins"
            "journal" -> if (ar) "الجورنال" else "Journal"
            "settings" -> if (ar) "الإعدادات" else "Settings"
            "none" -> if (ar) "مفيش" else "none"
            "note" -> if (ar) "ملاحظة" else "note"
            "mood" -> if (ar) "المزاج" else "mood"
            "energy" -> if (ar) "الطاقة" else "energy"
            "sleep" -> if (ar) "النوم" else "sleep"
            "symptoms" -> if (ar) "الأعراض" else "symptoms"
            "flow" -> if (ar) "كمية الدم" else "flow"
            "spotting" -> if (ar) "تنقيط" else "spotting"
            "tags" -> if (ar) "تاجات" else "tags"
            "privateNote" -> if (ar) "ملاحظة خاصة" else "private note"
            "language" -> if (ar) "اللغة" else "language"
            "personality" -> if (ar) "شخصية لومي" else "Lumi's style"
            "theme" -> if (ar) "الشكل" else "theme"
            "checkInsOn" -> if (ar) "التسجيلات" else "check-ins"
            "quiet" -> if (ar) "ساعات الهدوء" else "quiet hours"
            "ai" -> if (ar) "ردود الذكاء الاصطناعي" else "AI replies"
            "backup" -> if (ar) "النسخة الاحتياطية" else "backup"
            "memories" -> if (ar) "حاجات لومي فاكرها" else "what Lumi remembers"
            "journalExcluded" -> if (ar) {
                "الجورنال مش في الملف ده: كلامك فيه بيفضل على تليفونك."
            } else {
                "Your journal is not in this file: what you wrote in it stays on this phone."
            }
            "on" -> if (ar) "مفتوح" else "on"
            "off" -> if (ar) "مقفول" else "off"
            "footer" -> if (ar) {
                "التواريخ هنا تقديرات، ومفيش في الملف ده نصيحة طبية."
            } else {
                "Dates here are estimates, and nothing in this file is medical advice."
            }
            else -> key
        }
    }

    fun build(
        labels: ExportLabels,
        now: Instant,
        zone: ZoneId,
        name: String?,
        email: String?,
        periods: List<CycleEntry>,
        checkIns: List<CheckIn>,
        memories: Int,
        preferences: UserPreferences
    ): String {
        val language = labels.language
        val h = { key: String -> heading(language, key) }
        val out = StringBuilder()

        out.appendLine(h("title"))
        out.appendLine(h("made") + ": " + date.format(now.atZone(zone)) + " " +
            DateTimeFormatter.ofPattern("HH:mm").format(now.atZone(zone)))
        val who = name?.takeIf { it.isNotBlank() }
        val address = email?.takeIf { it.isNotBlank() }
        val account = when {
            who != null && address != null -> "$who <$address>"
            address != null -> address
            who != null -> who
            else -> null
        }
        account?.let { out.appendLine(h("account") + ": " + it) }
        out.appendLine()

        out.appendLine("== " + h("periods") + " (" + periods.size + ") ==")
        if (periods.isEmpty()) {
            out.appendLine(h("none"))
        } else {
            periods.sortedByDescending { it.startDate }.forEach { entry ->
                val end = entry.endDate?.let { " - " + date.format(it) } ?: ""
                out.appendLine("* " + date.format(entry.startDate) + end)
                val bits = mutableListOf<String>()
                entry.flow?.let { bits += h("flow") + ": " + it.id }
                bits += h("spotting") + ": " + (if (entry.spotting) h("on") else h("off"))
                out.appendLine("  " + bits.joinToString(" - "))
                entry.notes?.takeIf { it.isNotBlank() }?.let { out.appendLine("  " + h("note") + ": " + it) }
            }
        }
        out.appendLine()

        out.appendLine("== " + h("checkIns") + " (" + checkIns.size + ") ==")
        if (checkIns.isEmpty()) {
            out.appendLine(h("none"))
        } else {
            checkIns.sortedByDescending { it.date }.forEach { checkIn ->
                val bits = mutableListOf(h("mood") + ": " + labels.mood(checkIn.mood))
                checkIn.energy?.let { bits += h("energy") + ": $it/5" }
                checkIn.sleep?.let { bits += h("sleep") + ": $it/5" }
                out.appendLine("* " + date.format(checkIn.date) + " - " + bits.joinToString(" - "))
                if (checkIn.symptoms.isNotEmpty()) {
                    val symptoms = checkIn.symptoms.joinToString(", ") { labels.symptom(it.symptom) + " (" + it.severity + "/5)" }
                    out.appendLine("  " + h("symptoms") + ": " + symptoms)
                }
                checkIn.note?.takeIf { it.isNotBlank() }?.let { out.appendLine("  " + h("note") + ": " + it) }
            }
        }
        out.appendLine()

        out.appendLine(h("journalExcluded"))
        out.appendLine()

        out.appendLine("== " + h("settings") + " ==")
        out.appendLine(h("language") + ": " + preferences.language.name.lowercase())
        out.appendLine(h("personality") + ": " + preferences.personality.name.lowercase())
        out.appendLine(h("theme") + ": " + preferences.theme.name.lowercase())
        out.appendLine(
            h("checkInsOn") + ": " + (if (preferences.checkInsEnabled) h("on") else h("off")) +
                " (" + preferences.checkInSlots.joinToString(", ") { it.name.lowercase() } + ")"
        )
        out.appendLine(h("quiet") + ": " + "%02d:00-%02d:00".format(preferences.quietStartHour, preferences.quietEndHour))
        out.appendLine(h("ai") + ": " + (if (preferences.aiRepliesEnabled) h("on") else h("off")))
        out.appendLine(h("backup") + ": " + (if (preferences.backupEnabled) h("on") else h("off")))
        out.appendLine(h("memories") + ": $memories")
        out.appendLine()
        out.appendLine(h("footer"))

        return out.toString()
    }
}
