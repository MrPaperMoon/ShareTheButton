package mrpapermoon.customebutton.ui.create.draft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.ButtonIcon
import mrpapermoon.customebutton.ui.EventHandler
import mrpapermoon.customebutton.ui.theme.drawableRes
import mrpapermoon.customebutton.ui.theme.labelRes

@Composable
internal fun ButtonIconPicker(selected: ButtonIcon, enabled: Boolean, eventHandler: EventHandler) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.notification_icon), style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ButtonIcon.entries.forEach { icon ->
                FilledTonalIconToggleButton(
                    checked = selected == icon,
                    onCheckedChange = { checked ->
                        if (checked) eventHandler.onEvent(DraftButtonEvent.IconChanged(icon))
                    },
                    enabled = enabled,
                ) {
                    Icon(painterResource(icon.drawableRes), stringResource(icon.labelRes))
                }
            }
        }
    }
}
