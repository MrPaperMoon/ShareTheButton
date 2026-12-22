package mrpapermoon.customebutton.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Avatar
import mrpapermoon.customebutton.entity.UserProfile
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.AppBarMedium
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import mrpapermoon.customebutton.widget.UserAvatar
import mrpapermoon.customebutton.widget.messageResource

@Composable
internal fun ProfileScreen(viewModel: ProfileViewModel) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val profile = state.profile ?: return
    val history by viewModel.history.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(HistoryEvent.Refresh)
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        snackbarHost = { ScreenSnackbarHost(null) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = history.page != null && history.loading == HistoryEvent.Refresh,
            onRefresh = { viewModel.onEvent(HistoryEvent.Refresh) },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "profile") {
                    ProfileHeader(profile, viewModel)
                }
                notificationHistory(history, viewModel)
            }
        }
    }
    ProfileEditorDialog(state, viewModel)
}

@Composable
private fun ProfileHeader(profile: UserProfile, handler: EventHandler) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.my_profile), Modifier.fillMaxWidth(), style = AppBarMedium.TitleFont)
        Spacer(Modifier.height(32.dp))
        EditableAvatar(profile.avatar, 168.dp) {
            handler.onEvent(ProfileEvent.Edit(ProfileEditor.Avatar))
        }
        Spacer(Modifier.height(20.dp))
        ProfileLine(
            text = profile.name,
            editLabel = R.string.profile_edit_name,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
        ) { handler.onEvent(ProfileEvent.Edit(ProfileEditor.Name)) }
        ProfileLine(
            text = profile.status.ifBlank { stringResource(R.string.profile_add_status) },
            editLabel = R.string.profile_edit_status,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        ) { handler.onEvent(ProfileEvent.Edit(ProfileEditor.Status)) }
    }
}

@Composable
internal fun EditableAvatar(avatar: Avatar, size: Dp, enabled: Boolean = true, onClick: () -> Unit) {
    val label = stringResource(R.string.profile_edit_avatar)
    val badgeSize = minOf(32.dp, size * 0.24f)
    Box(Modifier.clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onClick)) {
        UserAvatar(avatar, size)
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(size * 0.04f).size(badgeSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
        ) {
            Icon(painterResource(R.drawable.profile_edit_24), label, Modifier.padding(badgeSize * 0.21f))
        }
    }
}

@Composable
private fun ProfileLine(
    text: String,
    @StringRes editLabel: Int,
    style: TextStyle,
    color: Color,
    onEdit: () -> Unit,
) {
    Row(
        Modifier.widthIn(max = 540.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.width(48.dp))
        BasicText(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = style.copy(color = color, textAlign = TextAlign.Center),
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onEdit) {
            Icon(
                painterResource(R.drawable.profile_edit_24),
                stringResource(editLabel),
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ProfileLoading(state: ProfileViewState, handler: EventHandler) {
    Scaffold(snackbarHost = { ScreenSnackbarHost(null) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            val error = state.error
            if (error == null) {
                CircularProgressIndicator()
            } else {
                Text(stringResource(error.messageResource()), textAlign = TextAlign.Center)
                Button(onClick = { handler.onEvent(ProfileEvent.Load) }) { Text(stringResource(R.string.retry)) }
            }
        }
    }
}
