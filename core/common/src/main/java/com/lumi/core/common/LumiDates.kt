package com.lumi.core.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object LumiDates {

    fun today(): LocalDate = LocalDate.now()

    /**
     * Arabic is written with Arabic-Indic digits, so dates follow the same digits as the
     * rest of the Arabic copy instead of mixing ٣٠ with 30.
     */
    /** Arabic is written with Arabic-Indic digits, so 30 becomes ٣٠ in Arabic copy. */
    fun digits(text: String, locale: Locale): String =
        if (locale.language != "ar") text
        else text.map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

    fun formatShort(date: LocalDate, locale: Locale): String =
        digits(date.format(DateTimeFormatter.ofPattern("d MMM", locale)), locale)

    fun formatFull(date: LocalDate, locale: Locale): String =
        digits(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)), locale)

    fun formatMonthDay(date: LocalDate, locale: Locale): String =
        digits(date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)), locale)
}
