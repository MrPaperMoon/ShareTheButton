package mrpapermoon.customebutton.widget

import android.icu.text.BreakIterator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.util.Locale

/** Keep IME selection in UTF-16 offsets while enforcing limits in user-visible characters. */
@Stable
internal class UnicodeInput(initial: TextFieldValue, val limit: Int, private val maxUnits: Int) {
    private val boundaries = BreakIterator.getCharacterInstance(Locale.ROOT)

    var value by mutableStateOf(initial)
        private set
    val text: String get() = value.text
    var count by mutableIntStateOf(countCharacters(text))
        private set

    private fun countCharacters(text: String): Int {
        boundaries.setText(text)
        var count = 0
        while (boundaries.next() != BreakIterator.DONE) count++
        return count
    }

    fun edit(next: TextFieldValue) {
        if (next.text == text) {
            value = next
            return
        }
        if (next.text.length > maxUnits ||
            next.text.any { it.isISOControl() || it == '\u2028' || it == '\u2029' } ||
            next.text.codePoints().anyMatch { it in 0xD800..0xDFFF }
        ) {
            return
        }
        val length = countCharacters(next.text)
        // A pre-profile account may still have the original 18-character generated name.
        if (length <= limit || length < count) {
            count = length
            value = next
        }
    }

    fun insert(symbol: String) {
        val selection = value.selection
        replace(selection.min, selection.max, symbol)
    }

    fun backspace() {
        val selection = value.selection
        if (!selection.collapsed) {
            replace(selection.min, selection.max, "")
        } else if (selection.start > 0) {
            boundaries.setText(text)
            val start = boundaries.preceding(selection.start)
            replace(start, boundaries.following(start), "")
        }
    }

    private fun replace(start: Int, end: Int, symbol: String) {
        boundaries.setText(text)
        val from = if (boundaries.isBoundary(start)) start else boundaries.preceding(start)
        val to = if (boundaries.isBoundary(end)) end else boundaries.following(end)
        val result = text.replaceRange(from, to, symbol)
        edit(TextFieldValue(result, TextRange(from + symbol.length)))
    }
}

@Composable
internal fun rememberUnicodeInput(initial: String, limit: Int, maxUnits: Int = limit * 32): UnicodeInput {
    return rememberSaveable(
        saver = listSaver(
            save = { listOf(it.text, it.value.selection.start, it.value.selection.end) },
            restore = {
                val value = TextFieldValue(it[0] as String, TextRange(it[1] as Int, it[2] as Int))
                UnicodeInput(value, limit, maxUnits)
            },
        ),
    ) { UnicodeInput(TextFieldValue(initial, TextRange(initial.length)), limit, maxUnits) }
}
