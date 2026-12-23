package mrpapermoon.customebutton.ui.notification

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.ColorScheme
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.STBTheme
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.ui.theme.drawableRes
import mrpapermoon.customebutton.widget.BackTopAppBar
import mrpapermoon.customebutton.widget.ButtonTile
import mrpapermoon.customebutton.widget.ButtonTileShape
import mrpapermoon.customebutton.widget.RoundedButton
import mrpapermoon.customebutton.widget.ScreenSnackbarHost
import kotlin.math.roundToInt

private const val PRESS_DURATION_MS = 1_850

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
        title = press.title,
        message = press.message,
        icon = press.icon,
        accent = Color(press.color),
        progress = { progress.value },
        onBack = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) },
    )
}

@Composable
private fun ButtonNotificationScreen(
    senderName: String,
    title: String,
    message: String,
    icon: ButtonIcon,
    accent: Color,
    progress: () -> Float,
    onBack: () -> Unit,
) {
    Scaffold(
        snackbarHost = { ScreenSnackbarHost(null) },
        topBar = {
            BackTopAppBar(title = R.string.button_notification, onBack = onBack)
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val widthFraction = if (maxWidth >= 600.dp) 0.75f else 1f
            val background = lerp(MaterialTheme.colorScheme.secondaryContainer, accent, 0.4f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(Modifier.fillMaxWidth(widthFraction)) {
                    SenderHeader(senderName, background)
                    Box {
                        Spacer(
                            modifier = Modifier
                                .matchParentSize()
                                .wrapContentHeight(Alignment.Top)
                                .fillMaxHeight(0.5f)
                                .background(
                                    color = background,
                                    shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp),
                                ),
                        )
                        MessageOverlay(title, message, icon.drawableRes, accent, progress)
                    }
                }
            }
            PressAnimation(icon, accent, Modifier.matchParentSize(), progress)
        }
    }
}

@Composable
private fun SenderHeader(name: String, background: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp))
            .padding(start = 16.dp, top = 40.dp, end = 16.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        var needsMoreSpace by remember(name, LocalDensity.current) { mutableStateOf(false) }
        if (needsMoreSpace) {
            ButtonTile(title = name, color = ContactColor)
        } else {
            RoundedButton(
                text = name,
                containerColor = ContactColor,
                onTextLayout = { needsMoreSpace = it.hasVisualOverflow },
            )
        }
    }
}

@Composable
private fun MessageOverlay(
    title: String,
    message: String,
    @DrawableRes icon: Int,
    accent: Color,
    progress: () -> Float,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                val remaining = (1f - progress() * 5).coerceAtLeast(0f)
                translationY = 32.dp.toPx() * remaining * remaining
                scaleX = 1f - remaining * 0.1f
                scaleY = scaleX
                alpha = 1f - remaining
            },
        shape = ButtonTileShape,
        color = accent,
        contentColor = accent.contentColor,
        shadowElevation = 4.dp,
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = message,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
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
            title = stringResource(R.string.example_hug_title),
            message = stringResource(R.string.example_hug_notification),
            icon = ButtonIcon.Heart,
            accent = ColorScheme.primary,
            progress = { 0.4f },
            onBack = {},
        )
    }
}

@Preview(name = "Work · tablet", widthDp = 960, heightDp = 720, showBackground = true)
@Composable
private fun WorkNotificationPreview() {
    STBTheme {
        ButtonNotificationScreen(
            senderName = "Guest 123456789abc",
            title = "Review",
            message = "Ready for review",
            icon = ButtonIcon.Work,
            accent = ColorScheme.tertiary,
            progress = { 0.4f },
            onBack = {},
        )
    }
}
