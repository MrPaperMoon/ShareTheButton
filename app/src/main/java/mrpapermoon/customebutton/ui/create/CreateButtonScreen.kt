package mrpapermoon.customebutton.ui.create

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.navigation.ButtonRoute
import mrpapermoon.customebutton.navigation.Navigator
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.draft.CreateButtonDraft
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.CreatorScaffold
import mrpapermoon.customebutton.widget.hexColor
import mrpapermoon.customebutton.widget.rgbHex

@Composable
internal fun CreateButtonScreen(viewModel: CreateButtonViewModel, navigation: Navigator) {
    val draft by viewModel.draftState.collectAsStateWithLifecycle()
    CreateButtonForm(
        draft = draft,
        eventHandler = viewModel,
        onClose = navigation::back,
        onReview = { navigation.open(ButtonRoute.Review) },
    )
}

@Composable
private fun CreateButtonForm(
    draft: ButtonUiState,
    eventHandler: EventHandler,
    onClose: () -> Unit,
    onReview: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val colorCode = rememberTextFieldState(draft.color.rgbHex())
    CreatorScaffold(
        title = R.string.new_button,
        navigationIcon = R.drawable.round_close_24,
        navigationLabel = R.string.creator_close,
        action = R.string.creator_next,
        actionColor = Color(draft.color),
        actionEnabled = colorCode.hexColor != null,
        pinAction = false,
        onNavigateUp = onClose,
        onAction = {
            focus.clearFocus()
            onReview()
        },
        modifier = Modifier.pointerInput(focus) {
            detectTapGestures(onTap = { focus.clearFocus() })
        },
    ) {
        CreateButtonDraft(draft, colorCode, eventHandler)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Preview(widthDp = 320, heightDp = 568, showBackground = true)
@Composable
private fun CreateButtonPreview() {
    STBTheme {
        CreateButtonForm(ButtonUiState(), EventHandler, onClose = {}, onReview = {})
    }
}
