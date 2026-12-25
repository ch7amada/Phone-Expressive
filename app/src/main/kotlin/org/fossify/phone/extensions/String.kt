package org.fossify.phone.extensions

import org.fossify.commons.extensions.formatPhoneNumber

private const val LEFT_TO_RIGHT_ISOLATE = '\u2066'
private const val POP_DIRECTIONAL_ISOLATE = '\u2069'

/**
 * Formats a phone number for display only. The invisible isolates keep it readable from left to right inside
 * RTL text without changing its alignment, so never dial, copy, send or compare the result.
 */
fun String.toDisplayPhoneNumber(format: Boolean): String {
    if (isBlank()) return this
    val number = if (format) formatPhoneNumber() else this
    return "$LEFT_TO_RIGHT_ISOLATE$number$POP_DIRECTIONAL_ISOLATE"
}
