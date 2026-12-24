package mrpapermoon.customebutton.ui.create.draft

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
            onValueChange = { eventHandler.onEvent(DraftButtonEvent.TitleChanged(it)) },
        )
        DraftField(
            value = draft.actionText,
            label = R.string.action_name,
            limit = BUTTON_LIMIT,
            onValueChange = { eventHandler.onEvent(DraftButtonEvent.ActionChanged(it)) },
        )
        DraftField(
            value = draft.notificationText,
            label = R.string.notification_text,
            limit = NOTIFICATION_LIMIT,
            imeAction = ImeAction.Done,
            onValueChange = { eventHandler.onEvent(DraftButtonEvent.NotificationChanged(it)) },
        )
        DraftColorPicker(Color(draft.color)) {
            eventHandler.onEvent(DraftButtonEvent.ColorChanged(it))
        }
    }
}

@Composable
private fun DraftField(
    value: String,
    @StringRes label: Int,
    limit: Int,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Next,
) {
    val focus = LocalFocusManager.current
    val trimmed = normalizeButtonText(value)
    val length = trimmed.length
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged {
                if (!it.isFocused && trimmed != value) onValueChange(trimmed)
            },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { focus.moveFocus(FocusDirection.Next) },
            onDone = { focus.clearFocus() },
        ),
        isError = length > limit,
        supportingText = {
            Text(
                text = stringResource(R.string.character_count, length, limit),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        },
        shape = MaterialTheme.shapes.medium,
    )
}
