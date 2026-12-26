package mrpapermoon.customebutton.ui.create.draft

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.delete
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import mrpapermoon.customebutton.ButtonUiState
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.domain.normalizeButtonText
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.create.BUTTON_LIMIT
import mrpapermoon.customebutton.ui.create.CreateButtonDrawerItemHeight
import mrpapermoon.customebutton.ui.create.CreateButtonStep
import mrpapermoon.customebutton.ui.create.NOTIFICATION_LIMIT
import mrpapermoon.customebutton.ui.create.forReview
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.RoundedButton

@Composable
fun CreateButtonDraft(
    state: State<ButtonUiState>,
    step: CreateButtonStep,
    enabled: Boolean,
    eventHandler: EventHandler,
    modifier: Modifier = Modifier,
) {
    val draft = state.value

    val color = Color(draft.color)
    val initialColor = remember { color }
    val colorDescription = stringResource(R.string.color)

    val controller = rememberColorPickerController()
    val focus = LocalFocusManager.current

    controller.enabled = enabled

    when (step) {
        CreateButtonStep.Color -> {
            Column(
                modifier
                    .padding(top = CreateButtonDrawerItemHeight * CreateButtonStep.entries.size)
                    .fillMaxWidth()
                    .semantics { contentDescription = colorDescription }
            ) {
                Box(
                    Modifier
                        .height(CreateButtonDrawerItemHeight)
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.select_button_color), color = color.contentColor)
                }

                HsvColorPicker(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 16.dp)
                        .fillMaxWidth(.8f)
                        .aspectRatio(1f),
                    controller = controller,
                    initialColor = initialColor,
                    onColorChanged = { envelope ->
                        if (envelope.fromUser) {
                            eventHandler.onEvent(DraftButtonEvent.ColorChanged(envelope.color.toArgb()))
                        }
                    }
                )
            }
        }

        CreateButtonStep.Text -> {
            Column(
                modifier = modifier.padding(top = CreateButtonDrawerItemHeight * (CreateButtonStep.Text.ordinal + 1)),
            ) {
                Column(
                    Modifier.applyQuarterOffset(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DraftField(
                        draft.title,
                        { eventHandler.onEvent(DraftButtonEvent.TitleChanged(it)) },
                        R.string.button_name,
                        BUTTON_LIMIT,
                        enabled
                    )
                    DraftField(
                        draft.actionText,
                        { eventHandler.onEvent(DraftButtonEvent.ActionChanged(it)) },
                        R.string.action_name,
                        BUTTON_LIMIT,
                        enabled
                    )
                    DraftField(
                        draft.notificationText,
                        { eventHandler.onEvent(DraftButtonEvent.NotificationChanged(it)) },
                        R.string.notification_text,
                        NOTIFICATION_LIMIT,
                        enabled
                    )
                }

                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .alpha(.4f)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center
                ) {
                    RoundedButton(
                        text = normalizeButtonText(draft.actionText),
                        containerColor = color
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }

        CreateButtonStep.Confirm -> {
            val review = draft.forReview()
            Column(
                modifier = modifier
                    .fillMaxHeight()
                    .padding(top = CreateButtonDrawerItemHeight * CreateButtonStep.entries.size),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                ButtonTile(
                    title = review.title,
                    color = color,
                    subtitle = review.notificationText
                )
                RoundedButton(
                    text = review.actionText,
                    containerColor = color
                )
            }
        }
    }

    SideEffect {
        controller.enabled = enabled && step == CreateButtonStep.Color
    }

    LaunchedEffect(step) {
        focus.clearFocus()
        if (step == CreateButtonStep.Color) {
            withFrameNanos { }
            controller.selectByColor(color, fromUser = false)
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
    enabled: Boolean,
) {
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
        enabled = enabled,
        lineLimits = TextFieldLineLimits.SingleLine,
        isError = trimmedLength > limit,
        supportingText = {
            Text(
                stringResource(
                    R.string.character_count,
                    if (showTrailingSpace) field.text.length else trimmedLength,
                    limit
                )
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
        shape = RoundedCornerShape(14.dp)
    )
}

private fun Modifier.applyQuarterOffset(): Modifier {
    return layout { measurable, constraints ->
        val maxWidth = (constraints.maxWidth * .75f).roundToInt()
        val placeable = measurable.measure(constraints.copy(maxWidth = maxWidth))
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(constraints.maxWidth - maxWidth, 0)
        }
    }
}
