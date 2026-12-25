package mrpapermoon.customebutton.widget

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import mrpapermoon.customebutton.navigation.STBBottomNavigationTab

@Composable
internal fun STBBottomNavigationBar(
    selected: STBBottomNavigationTab,
    onSelect: (STBBottomNavigationTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        STBBottomNavigationTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                enabled = tab.graph != null,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}
