package com.lumi.core.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

/**
 * A message with every phone number made tappable.
 *
 * The crisis lines name 123, 122, 16328 and 15115. A number she has to memorise or copy out of
 * a chat bubble is not a crisis line, so each one opens the dialer with the number already in
 * it. Arabic-Indic digits are converted for the dialer, because `tel:١٢٣` is not a number a
 * phone can dial.
 */
@Composable
fun DialableText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current
) {
    val numbers = remember(text) { findNumbers(text) }
    if (numbers.isEmpty()) {
        Text(text = text, style = style, modifier = modifier)
        return
    }

    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = buildAnnotatedString {
        var cursor = 0
        numbers.forEach { number ->
            if (number.start > cursor) append(text.substring(cursor, number.start))
            withLink(LinkAnnotation.Url("tel:" + asciiDigits(number.raw))) {
                withStyle(
                    SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(number.raw)
                }
            }
            cursor = number.end
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
    Text(text = annotated, style = style, modifier = modifier)
}

private data class DialNumber(val start: Int, val end: Int, val raw: String)

private val NUMBER = Regex("[0-9\u0660-\u0669]{3,}")

private fun findNumbers(text: String): List<DialNumber> =
    NUMBER.findAll(text).map { match ->
        DialNumber(start = match.range.first, end = match.range.last + 1, raw = match.value)
    }.toList()

internal fun asciiDigits(raw: String): String = buildString {
    raw.forEach { char ->
        append(if (char in '\u0660'..'\u0669') ('0' + (char - '\u0660')) else char)
    }
}

/**
 * What a message will actually dial, for the tests.
 *
 * A number that reads correctly and dials something else is exactly the failure this app cannot
 * afford, so the pairing of the digits on screen and the digits in the `tel:` target is checked
 * rather than assumed.
 */
object DialTargets {

    data class Target(val displayed: String, val uri: String)

    fun of(text: String): List<Target> = findNumbers(text).map { number ->
        Target(displayed = number.raw, uri = "tel:" + asciiDigits(number.raw))
    }
}
