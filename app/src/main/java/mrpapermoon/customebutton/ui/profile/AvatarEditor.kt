package mrpapermoon.customebutton.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.ProfileLimits
import mrpapermoon.customebutton.widget.EditorWindow
import mrpapermoon.customebutton.widget.EmojiTextField
import mrpapermoon.customebutton.widget.UnicodeInput
import mrpapermoon.customebutton.widget.UserAvatar
import mrpapermoon.customebutton.widget.messageResource
import mrpapermoon.customebutton.widget.rememberUnicodeInput

private val backgrounds = listOf(0xFFFFD6DE, 0xFFFFE1BC, 0xFFFFEFAE, 0xFFBDEDD3, 0xFFBFDEFF, 0xFFE1D5FF)
private val foregrounds = listOf(0xFF221F29, 0xFF921A48, 0xFF753609, 0xFF005643, 0xFF153F85, 0xFF443266)

@Composable
internal fun AvatarEditor(
    avatar: Avatar,
    nested: Boolean,
    state: ProfileViewState,
    keyboard: UnicodeInput?,
    onKeyboard: (UnicodeInput?) -> Unit,
    onCancel: () -> Unit,
    onSave: (Avatar) -> Unit,
) {
    var background by rememberSaveable { mutableIntStateOf(avatar.background) }
    var foreground by rememberSaveable { mutableIntStateOf(avatar.foreground) }
    val label = rememberUnicodeInput(avatar.text, ProfileLimits.AVATAR)
    val preview = Avatar(background, foreground, label.text)
    val focus = LocalFocusManager.current

    fun finishTextInput() {
        focus.clearFocus()
        onKeyboard(null)
    }

    EditorWindow(
        title = R.string.profile_edit_avatar,
        busy = state.busy,
        errorMessage = if (nested) null else state.error?.messageResource(),
        keyboard = keyboard,
        valid = label.text.isNotBlank(),
        secondary = R.string.cancel,
        onSecondary = onCancel,
        primary = if (nested) R.string.profile_apply else R.string.profile_save,
        onPrimary = { onSave(preview) },
    ) { compact ->
        UserAvatar(preview, if (compact) 108.dp else 132.dp)
        EmojiTextField(label, R.string.profile_avatar_text, !state.busy, keyboard, onKeyboard = onKeyboard)
        Palette(R.string.profile_background, backgrounds, background, !state.busy) {
            finishTextInput()
            background = it
        }
        Palette(R.string.profile_foreground, foregrounds, foreground, !state.busy) {
            finishTextInput()
            foreground = it
        }
        Text(
            stringResource(R.string.profile_avatar_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Palette(
    @StringRes title: Int,
    colors: List<Long>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val label = stringResource(title)
    Text(label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup(),
            maxItemsInEachRow = if (maxWidth >= 48.dp * colors.size) colors.size else 3,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            colors.forEachIndexed { index, color ->
                val active = color.toInt() == selected
                val ring = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent
                Box(
                    Modifier.size(48.dp)
                        .clip(CircleShape)
                        .selectable(active, enabled, Role.RadioButton) { onSelect(color.toInt()) }
                        .semantics { contentDescription = "$label ${index + 1}" }
                        .padding(2.dp)
                        .border(2.dp, ring, CircleShape)
                        .padding(5.dp)
                        .background(Color(color), CircleShape)
                )
            }
        }
    }
}
