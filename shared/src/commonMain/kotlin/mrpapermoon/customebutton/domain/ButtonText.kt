package mrpapermoon.customebutton.domain

/**
 * Converts [text] to a single line for a button title, action label or notification.
 * Every run of whitespace between words becomes one space. Literal underscores are preserved.
 *
 * With [editing] enabled, a single trailing separator lets the next word start normally.
 * Review, length checks and saving use the default, which removes both outer separators.
 *
 * `normalizeButtonText("  See\t\nyou_1  ")` returns `"See you_1"`.
 */
fun normalizeButtonText(text: String, editing: Boolean = false): String = buildString {
    var pendingSpace = false
    for (character in text) {
        // Unicode NEXT LINE is a whitespace character outside Char.isWhitespace on the JVM.
        if (character.isWhitespace() || character == '\u0085') {
            pendingSpace = isNotEmpty()
        } else {
            if (pendingSpace) append(' ')
            pendingSpace = false
            append(character)
        }
    }
    if (editing && pendingSpace) append(' ')
}
