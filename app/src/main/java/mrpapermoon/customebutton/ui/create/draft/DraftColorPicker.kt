package mrpapermoon.customebutton.ui.create.draft

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import mrpapermoon.customebutton.R

@Composable
internal fun DraftColorPicker(color: Color, onColorChange: (Int) -> Unit) {
    val controller = rememberColorPickerController()
    val initialColor = remember { color }
    val focus = LocalFocusManager.current
    val description = stringResource(R.string.select_button_color)
    val hex = "#%06X".format(color.toArgb() and 0xFFFFFF)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.color),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = hex,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                Modifier
                    .size(32.dp)
                    .background(color, MaterialTheme.shapes.small)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
            )
        }
        HsvColorPicker(
            modifier = Modifier
                .widthIn(max = 248.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    contentDescription = description
                    stateDescription = hex
                },
            controller = controller,
            initialColor = initialColor,
            onColorChanged = { selection ->
                if (selection.fromUser) {
                    focus.clearFocus()
                    onColorChange(selection.color.toArgb())
                }
            },
        )
    }
}
