package com.lumi.domain.diagnostics

/**
 * What leaves the phone when she shares a crash file.
 *
 * A stack trace is technical, but it is not automatically safe: an exception message can carry
 * whatever was being handled at the time, which on this phone can be a note, a name or a path
 * into her storage. Everything that could be hers is taken out here, before any screen shows it
 * or any share sheet sees it, so the preview she reads is the file she sends.
 */
object CrashRedactor {

    private const val MAX_LINES = 120
    private const val MAX_CHARS = 8000

    private val arabic = Regex("[\\u0600-\\u06FF][\\u0600-\\u06FF\\s\\u0640\\u060C\\u061F!.,:؛؟]*")
    private val path = Regex("(/[^\\s:()\"']+){3,}")
    private val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val phone = Regex("\\+?\\d[\\d\\s-]{6,}\\d")
    private val quoted = Regex("\"[^\"]{3,}\"")
    /** A device identifier: the 16 hex characters Android hands out, and long hex blobs. */
    private val deviceId = Regex("\\b[0-9a-fA-F]{16,}\\b")
    /** An account id: the long unbroken token a backend hands out, or a uuid. */
    private val accountId = Regex("\\b[A-Za-z0-9_-]{28,}\\b")
    private val uuid = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    fun redact(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw
        // Her own words, in either language, and anything she typed.
        text = arabic.replace(text, "[redacted]")
        text = quoted.replace(text, "\"[redacted]\"")
        // Where things live on this phone.
        text = path.replace(text, "[path]")
        text = uuid.replace(text, "[account-id]")
        text = deviceId.replace(text, "[device-id]")
        text = accountId.replace(text, "[account-id]")
        text = email.replace(text, "[email]")
        text = phone.replace(text, "[number]")
        val all = text.lines()
        val lines = all.take(MAX_LINES)
        val joined = lines.joinToString("\n")
        val shortened = joined.length > MAX_CHARS
        val cut = shortened || all.size > MAX_LINES
        val body = if (shortened) joined.take(MAX_CHARS) else joined
        return if (cut) body + "\n[cut]" else body
    }
}
