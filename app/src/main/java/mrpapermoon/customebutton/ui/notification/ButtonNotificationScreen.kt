package mrpapermoon.customebutton.ui.notification

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.widget.BackTopAppBar
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import kotlin.math.roundToInt

private const val PRESS_DURATION_MS = 1_850

/** Displays the verified sender and message immediately, without reloading the button or contact. */
@Composable
internal fun ButtonNotificationScreen(viewModel: ButtonNotificationViewModel) {
    val press = viewModel.press
    val navigation = LocalNavigationEventHandler.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val progress = remember(press.id) { Animatable(0f) }

    LaunchedEffect(progress, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (progress.value < 1f) {
                val remaining = (PRESS_DURATION_MS * (1f - progress.value)).roundToInt()
                progress.animateTo(1f, tween(remaining, easing = LinearEasing))
            }
        }
    }

    ButtonNotificationScreen(
        senderName = press.sender.name.trim(),
        message = press.message,
        accent = Color(press.color),
        progress = { progress.value },
        onBack = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) },
    )
}

@Composable
private fun ButtonNotificationScreen(
    senderName: String,
    message: String,
    accent: Color,
    progress: () -> Float,
    onBack: () -> Unit,
) {
    Scaffold(
        snackbarHost = { ScreenSnackbarHost(null) },
        topBar = { BackTopAppBar(title = R.string.button_notification, onBack = onBack) },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            val widthFraction = if (maxWidth >= 600.dp) 0.75f else 1f
            PressAnimation(accent, Modifier.matchParentSize(), progress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                NotificationCard(
                    senderName = senderName,
                    message = message,
                    accent = accent,
                    modifier = Modifier
                        .fillMaxWidth(widthFraction)
                        .arrivalPulse(accent, MaterialTheme.colorScheme.onSurface, progress),
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(
    senderName: String,
    message: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(40.dp),
        color = lerp(MaterialTheme.colorScheme.surfaceContainerHigh, accent, 0.2f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(12.dp)) {
            ButtonTile(title = senderName, color = ContactColor)
            Text(
                text = message,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 20.dp),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(name = "Button notification", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ButtonNotificationScreenPreview() {
    STBTheme {
        ButtonNotificationScreen(
            senderName = "Alex",
            message = stringResource(R.string.example_hug_notification),
            accent = Color(0xFFF4A7C1),
            progress = { 0.4f },
            onBack = {},
        )
    }
}

@Preview(name = "Guest · large text", widthDp = 320, heightDp = 480, fontScale = 1.6f)
@Preview(name = "Guest · tablet", widthDp = 960, heightDp = 720, showBackground = true)
@Composable
private fun WorkNotificationPreview() {
    STBTheme {
        ButtonNotificationScreen(
            senderName = "Guest 123456789abc",
            message = "Ready for review",
            accent = MaterialTheme.colorScheme.tertiaryContainer,
            progress = { 1f },
            onBack = {},
        )
    }
}
