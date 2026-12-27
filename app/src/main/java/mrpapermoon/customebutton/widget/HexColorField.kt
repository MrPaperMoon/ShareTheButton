package mrpapermoon.customebutton.widget

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mrpapermoon.customebutton.R

private const val RGB_LENGTH = 6
private const val HEX_ERROR_DELAY_MS = 300L

internal fun Int.rgbHex(): String = "%06X".format(this and 0xFFFFFF)

/** The exact opaque color, or null until all six digits have been entered. */
internal val TextFieldState.hexColor: Int?
    get() {
        if (text.length != RGB_LENGTH) return null
        val rgb = text.toString().toIntOrNull(16) ?: return null
        return rgb or 0xFF000000.toInt()
    }

private val HexInput = InputTransformation.byValue { current, proposed ->
    val digits = proposed.toString().trim().removePrefix("#")
    if (digits.length <= RGB_LENGTH && digits.all { it in '0'..'9' || it in 'A'..'F' || it in 'a'..'f' }) {
        digits.uppercase()
    } else {
        current
    }
}

private val HexOutput = OutputTransformation { insert(0, "#") }

/**
 * Shows an incomplete RGB code only as an error after 300 ms without edits.
 * Done restores [color] if the code is incomplete and closes the keyboard.
 */
@Composable
internal fun HexColorField(state: TextFieldState, color: Color, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.hex_color_code)
    val digits = state.text.toString()
    var showError by remember(digits) { mutableStateOf(false) }
    val hint = if (showError) stringResource(R.string.hex_color_hint) else null
    val requester = remember { BringIntoViewRequester() }
    var height by remember { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }

    if (state.hexColor == null) {
        LaunchedEffect(digits) {
            delay(HEX_ERROR_DELAY_MS)
            showError = true
        }
    }

    if (focused) {
        LaunchedEffect(state) { state.edit { selectAll() } }
        LaunchedEffect(height, WindowInsets.ime.getBottom(density)) { requester.bringIntoView() }
    }

    BasicTextField(
        state = state,
        inputTransformation = HexInput,
        outputTransformation = HexOutput,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = {
            if (state.hexColor == null) state.setTextAndPlaceCursorAtEnd(color.toArgb().rgbHex())
            focus.clearFocus()
        },
        textStyle = MaterialTheme.typography.titleMedium.copy(
            color = if (hint == null) colors.onSurfaceVariant else colors.error,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
        ),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { height = it.height }
            .bringIntoViewRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = label
                if (hint != null) error(hint)
            },
        decorator = { input -> HexColorRow(color, focused, hint, input) },
    )
}

@Composable
private fun HexColorRow(color: Color, focused: Boolean, hint: String?, input: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.color), style = MaterialTheme.typography.titleMedium)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.padding(end = 4.dp)) { input() }
                if (!focused) CaretHint()
            }
            Box(Modifier.size(32.dp).background(color, shape).border(1.dp, colors.outlineVariant, shape))
        }
        if (hint != null) {
            Text(hint, color = colors.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CaretHint() {
    val opacity by rememberInfiniteTransition(label = "Hex caret").animateFloat(
        initialValue = 0.1f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "Opacity",
    )
    Box(
        Modifier
            .size(1.5.dp, with(LocalDensity.current) { 18.sp.toDp() })
            .graphicsLayer { alpha = opacity }
            .background(MaterialTheme.colorScheme.primary),
    )
}
