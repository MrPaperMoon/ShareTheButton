package mrpapermoon.customebutton.widget

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun EditorWindow(
    @StringRes title: Int,
    busy: Boolean,
    @StringRes errorMessage: Int?,
    keyboard: UnicodeInput?,
    valid: Boolean,
    @StringRes secondary: Int,
    onSecondary: () -> Unit,
    @StringRes primary: Int,
    onPrimary: () -> Unit,
    content: @Composable (compact: Boolean) -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        val horizontalMargin = if (maxWidth < 360.dp) 24.dp else 32.dp
        val verticalMargin = minOf(56.dp, maxHeight * 0.07f)
        Surface(
            modifier = Modifier.padding(horizontal = horizontalMargin, vertical = verticalMargin)
                .widthIn(max = 520.dp).heightIn(max = 720.dp).fillMaxSize(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            BoxWithConstraints {
                val compact = maxHeight < 560.dp
                val verticalPadding = if (compact) 12.dp else 24.dp
                val keyboardHeight = minOf(280.dp, maxHeight * 0.42f)
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = verticalPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 20.dp),
                    ) {
                        Text(
                            stringResource(title),
                            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        content(compact)
                    }
                    errorMessage?.let { error ->
                        Text(
                            stringResource(error),
                            Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            onClick = onSecondary,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        ) {
                            Text(stringResource(secondary), textAlign = TextAlign.Center)
                        }
                        Button(
                            onClick = onPrimary,
                            enabled = valid && !busy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(primary), textAlign = TextAlign.Center)
                        }
                    }
                    if (keyboard != null) {
                        EmojiKeyboard(keyboard, Modifier.fillMaxWidth().height(keyboardHeight))
                    }
                }
            }
        }
    }
}
