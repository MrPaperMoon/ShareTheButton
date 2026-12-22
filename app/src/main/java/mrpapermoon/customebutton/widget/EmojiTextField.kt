package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import mrpapermoon.customebutton.R

@Composable
internal fun EmojiTextField(
    input: UnicodeInput,
    @StringRes label: Int,
    enabled: Boolean,
    keyboard: UnicodeInput?,
    placeholder: String? = null,
    autoFocus: Boolean = false,
    onKeyboard: (UnicodeInput?) -> Unit,
) {
    val showing = keyboard === input
    val ime = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val bringIntoView = remember { BringIntoViewRequester() }
    val interactions = remember { MutableInteractionSource() }
    LaunchedEffect(input) {
        if (autoFocus && enabled) focus.requestFocus()
    }
    LaunchedEffect(showing) {
        if (showing) {
            ime?.hide()
            withFrameNanos { }
            bringIntoView.bringIntoView()
        }
    }
    LaunchedEffect(showing) {
        if (showing) {
            interactions.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) {
                    onKeyboard(null)
                    ime?.show()
                }
            }
        }
    }

    OutlinedTextField(
        value = input.value,
        onValueChange = input::edit,
        modifier = Modifier.fillMaxWidth()
            .focusRequester(focus)
            .bringIntoViewRequester(bringIntoView)
            .onFocusChanged { if (it.isFocused && keyboard != null && !showing) onKeyboard(null) },
        label = { Text(stringResource(label)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        interactionSource = interactions,
        supportingText = {
            Text(
                stringResource(R.string.character_count, input.count, input.limit),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        },
        trailingIcon = {
            IconButton(
                enabled = enabled,
                onClick = {
                    focus.requestFocus()
                    if (showing) {
                        onKeyboard(null)
                        ime?.show()
                    } else {
                        ime?.hide()
                        onKeyboard(input)
                    }
                },
            ) {
                Icon(
                    painterResource(if (showing) R.drawable.profile_keyboard_24 else R.drawable.profile_emoji_24),
                    stringResource(if (showing) R.string.profile_keyboard else R.string.profile_emoji),
                )
            }
        },
    )
}
