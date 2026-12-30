package com.lumi.core.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object LumiDates {

    fun today(): LocalDate = LocalDate.now()

    fun formatShort(date: LocalDate, locale: Locale): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", locale))

    fun formatFull(date: LocalDate, locale: Locale): String =
        date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))

    fun formatMonthDay(date: LocalDate, locale: Locale): String =
        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))
}
