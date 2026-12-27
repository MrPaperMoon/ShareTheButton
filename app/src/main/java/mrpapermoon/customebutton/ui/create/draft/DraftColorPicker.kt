package mrpapermoon.customebutton.ui.create.draft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import mrpapermoon.customebutton.widget.HexColorField
import mrpapermoon.customebutton.widget.hexColor
import mrpapermoon.customebutton.widget.rgbHex

/** Keeps the palette marker on the selected hue without replacing the exact RGB entered by hand. */
@Composable
internal fun DraftColorPicker(color: Color, code: TextFieldState, onColorChange: (Int) -> Unit) {
    val controller = rememberColorPickerController()
    val focus = LocalFocusManager.current
    val description = stringResource(R.string.select_button_color)
    val argb = code.hexColor

    LaunchedEffect(argb) {
        if (argb == null || argb == color.toArgb()) return@LaunchedEffect
        if (controller.selectedColor.value.toArgb() != argb) {
            controller.selectByColor(Color(argb), fromUser = false)
        }
        onColorChange(argb)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HexColorField(code, color)
        HsvColorPicker(
            modifier = Modifier
                .widthIn(max = 248.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    contentDescription = description
                    stateDescription = "#${color.toArgb().rgbHex()}"
                },
            controller = controller,
            initialColor = color,
            onColorChanged = { selection ->
                if (selection.fromUser) {
                    focus.clearFocus()
                    code.setTextAndPlaceCursorAtEnd(selection.color.toArgb().rgbHex())
                }
            },
        )
    }
}
