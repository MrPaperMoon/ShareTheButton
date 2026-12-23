package mrpapermoon.customebutton.ui.profile

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.ProfileLimits
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.widget.EditorWindow
import mrpapermoon.customebutton.widget.EmojiTextField
import mrpapermoon.customebutton.widget.UnicodeInput
import mrpapermoon.customebutton.widget.messageResource
import mrpapermoon.customebutton.widget.rememberUnicodeInput

private val avatarSaver = listSaver<Avatar, Any>(
    save = { listOf(it.background, it.foreground, it.text) },
    restore = { Avatar(it[0] as Int, it[1] as Int, it[2] as String) },
)

@Composable
internal fun ProfileEditorDialog(state: ProfileViewState, handler: EventHandler) {
    val profile = state.profile ?: return
    val editor = state.editor ?: return
    val setup = editor == ProfileEditor.Setup
    var avatar by rememberSaveable(stateSaver = avatarSaver) { mutableStateOf(profile.avatar) }
    var editingAvatar by rememberSaveable { mutableStateOf(false) }
    val name = rememberUnicodeInput(if (setup) "" else profile.name, ProfileLimits.NAME, maxUnits = 80)
    val status = rememberUnicodeInput(profile.status, ProfileLimits.STATUS)
    var keyboard by remember { mutableStateOf<UnicodeInput?>(null) }

    fun cancel() {
        when {
            keyboard != null -> keyboard = null
            state.busy -> Unit
            editingAvatar -> editingAvatar = false
            !setup -> handler.onEvent(ProfileEvent.Cancel)
        }
    }

    Dialog(
        onDismissRequest = ::cancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = !setup,
        ),
    ) {
        val ime = LocalSoftwareKeyboardController.current
        fun closeKeyboard() {
            keyboard = null
            ime?.hide()
        }

        if (editor == ProfileEditor.Avatar || editingAvatar) {
            AvatarEditor(
                avatar = avatar,
                nested = editingAvatar,
                state = state,
                keyboard = keyboard,
                onKeyboard = { keyboard = it },
                onCancel = {
                    closeKeyboard()
                    cancel()
                },
                onSave = {
                    closeKeyboard()
                    if (editingAvatar) {
                        avatar = it
                        editingAvatar = false
                    } else {
                        handler.onEvent(ProfileEvent.Save(profile.copy(avatar = it)))
                    }
                },
            )
        } else {
            val showName = setup || editor == ProfileEditor.Name
            val showStatus = setup || editor == ProfileEditor.Status
            val title = when (editor) {
                ProfileEditor.Name -> R.string.profile_edit_name
                ProfileEditor.Status -> R.string.profile_edit_status
                else -> R.string.setup_profile
            }
            EditorWindow(
                title = title,
                busy = state.busy,
                errorMessage = state.error?.messageResource(),
                keyboard = keyboard,
                valid = !showName || (name.text.isNotBlank() && name.count <= name.limit),
                secondary = if (setup) R.string.skip else R.string.cancel,
                onSecondary = {
                    closeKeyboard()
                    handler.onEvent(if (setup) ProfileEvent.Skip else ProfileEvent.Cancel)
                },
                primary = if (setup) R.string.profile_continue else R.string.profile_save,
                onPrimary = {
                    closeKeyboard()
                    val draft = profile.copy(name = name.text, status = status.text, avatar = avatar)
                    handler.onEvent(ProfileEvent.Save(draft))
                },
            ) { compact ->
                if (setup) {
                    EditableAvatar(avatar, if (compact) 80.dp else 116.dp, enabled = !state.busy) {
                        closeKeyboard()
                        editingAvatar = true
                    }
                }
                if (showName) {
                    EmojiTextField(
                        name, R.string.profile_name, !state.busy, keyboard,
                        placeholder = profile.name.takeIf { setup },
                        autoFocus = !setup,
                    ) { keyboard = it }
                }
                if (showStatus) {
                    EmojiTextField(status, R.string.profile_status, !state.busy, keyboard, autoFocus = !setup) {
                        keyboard = it
                    }
                }
                if (setup) {
                    Text(
                        stringResource(R.string.profile_skip_hint),
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
