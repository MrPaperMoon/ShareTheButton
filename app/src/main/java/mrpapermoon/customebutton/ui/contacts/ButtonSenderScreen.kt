package mrpapermoon.customebutton.ui.contacts

import android.icu.text.BreakIterator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import mrpapermoon.customebutton.LocalNavigationEventHandler
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.domain.ButtonPress
import mrpapermoon.customebutton.ui.navigation.NavigationEvent
import mrpapermoon.customebutton.ui.theme.ContactColor
import mrpapermoon.customebutton.ui.theme.contentColor
import mrpapermoon.customebutton.widget.ButtonTileShape
import mrpapermoon.customebutton.widget.ScreenSnackbarHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ButtonSenderScreen(press: ButtonPress) {
    val navigation = LocalNavigationEventHandler.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var played by rememberSaveable(press.id) { mutableStateOf(false) }
    val progress = remember(press.id) { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(press.id) {
        if (played) return@LaunchedEffect
        lifecycle.withResumed { played = true }
        progress.animateTo(1f, tween(1_850, easing = LinearEasing))
    }

    Scaffold(
        snackbarHost = { ScreenSnackbarHost(null) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.button_sender)) },
                navigationIcon = {
                    IconButton(onClick = { navigation.onNavigationEvent(NavigationEvent.PopBackStack) }) {
                        Icon(painterResource(R.drawable.baseline_chevron_left_24), stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val accent = Color(press.color).copy(alpha = 1f)
        val background = lerp(MaterialTheme.colorScheme.surface, accent, 0.13f)
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().drawBehind {
                        drawRoundRect(
                            color = background,
                            size = Size(size.width, size.height - 44.dp.toPx()),
                            cornerRadius = CornerRadius(36.dp.toPx()),
                        )
                    }.padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SenderAvatar(press.sender.name)
                    Text(
                        text = press.sender.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    MessageOverlay(press, accent) { progress.value }
                }
            }
            PressAnimation(accent, Modifier.matchParentSize()) { progress.value }
        }
    }
}

@Composable
private fun SenderAvatar(name: String) {
    val initial = remember(name) {
        val trimmed = name.trim()
        val characters = BreakIterator.getCharacterInstance().apply { setText(trimmed) }
        trimmed.substring(0, characters.next())
    }
    Box(
        modifier = Modifier.padding(top = 40.dp).size(144.dp).background(ContactColor, CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, color = ContactColor.contentColor, style = MaterialTheme.typography.displayLarge)
    }
}

@Composable
private fun MessageOverlay(press: ButtonPress, accent: Color, progress: () -> Float) {
    Surface(
        modifier = Modifier.fillMaxWidth().graphicsLayer {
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
                Icon(painterResource(R.drawable.ic_button_notification), null, Modifier.size(18.dp))
                Text(press.title, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = press.message,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
