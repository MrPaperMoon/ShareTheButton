package mrpapermoon.customebutton.widget

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen

@Composable
internal fun MainNavigationBar(selected: Screen.Tab, onSelect: (Screen.Tab) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == Screen.Home,
            onClick = dropUnlessResumed { onSelect(Screen.Home) },
            icon = { Icon(painterResource(R.drawable.home_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_home)) },
        )
        NavigationBarItem(
            selected = selected == Screen.Contacts,
            onClick = dropUnlessResumed { onSelect(Screen.Contacts) },
            icon = { Icon(painterResource(R.drawable.contacts_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_people)) },
        )
        NavigationBarItem(
            selected = false,
            enabled = false,
            onClick = {},
            icon = { Icon(painterResource(R.drawable.profile_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_profile)) },
        )
    }
}
