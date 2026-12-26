package mrpapermoon.customebutton.ui.create.draft

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.domain.normalizeButtonText
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.BUTTON_LIMIT
import mrpapermoon.customebutton.ui.create.NOTIFICATION_LIMIT

@Composable
internal fun CreateButtonDraft(draft: ButtonUiState, eventHandler: EventHandler) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DraftField(
            value = draft.title,
            label = R.string.button_name,
            limit = BUTTON_LIMIT,
            onChange = { eventHandler.onEvent(DraftButtonEvent.TitleChanged(it)) },
        )
        DraftField(
            value = draft.actionText,
            label = R.string.action_name,
            limit = BUTTON_LIMIT,
            onChange = { eventHandler.onEvent(DraftButtonEvent.ActionChanged(it)) },
        )
        DraftField(
            value = draft.notificationText,
            label = R.string.notification_text,
            limit = NOTIFICATION_LIMIT,
            imeAction = ImeAction.Done,
            onChange = { eventHandler.onEvent(DraftButtonEvent.NotificationChanged(it)) },
        )
        DraftColorPicker(Color(draft.color)) {
            eventHandler.onEvent(DraftButtonEvent.ColorChanged(it))
        }
    }
}

private const val TRIM_DELAY_MS = 1_500L

@Composable
private fun DraftField(
    value: String,
    onChange: (String) -> Unit,
    @StringRes label: Int,
    limit: Int,
    imeAction: ImeAction = ImeAction.Next,
) {
    val focusManager = LocalFocusManager.current
    val field = remember { TextFieldState(value) }
    val currentOnChange by rememberUpdatedState(onChange)
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val spaceEdits = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    var showTrailingSpace by remember { mutableStateOf(false) }

    val draftInput = remember {
        InputTransformation.byValue { current, proposed ->
            if (current.contentEquals(proposed)) return@byValue proposed
            val text = normalizeButtonText(proposed.toString(), editing = true)
            // A repeated space restarts the delay even when the normalized text is unchanged.
            if (text.endsWith(' ')) spaceEdits.tryEmit(Unit)
            text
        }
    }
    val draftOutput = remember {
        OutputTransformation {
            if (!showTrailingSpace) delete(asCharSequence().trimEnd().length, length)
        }
    }

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { currentOnChange(it) }
    }
    LaunchedEffect(spaceEdits) {
        spaceEdits.collectLatest {
            showTrailingSpace = true
            delay(TRIM_DELAY_MS)
            showTrailingSpace = false
        }
    }
    if (focused) {
        LaunchedEffect(WindowInsets.ime.getBottom(LocalDensity.current)) {
            requester.bringIntoView()
        }
    }

    val trimmedLength = field.text.trimEnd().length
    OutlinedTextField(
        state = field,
        inputTransformation = draftInput,
        outputTransformation = draftOutput,
        label = { Text(stringResource(label)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction,
        ),
        onKeyboardAction = { performDefaultAction ->
            if (imeAction == ImeAction.Done) focusManager.clearFocus() else performDefaultAction()
        },
        isError = trimmedLength > limit,
        supportingText = {
            Text(
                text = stringResource(
                    R.string.character_count,
                    if (showTrailingSpace) field.text.length else trimmedLength,
                    limit,
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .onFocusChanged { focus ->
                focused = focus.isFocused
                if (!focused) field.edit {
                    delete(asCharSequence().trimEnd().length, length)
                }
            },
        shape = MaterialTheme.shapes.medium,
    )
}
