package mrpapermoon.customebutton.widget

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.Screen

@Composable
internal fun MainNavigationBar(selected: Screen, onSelect: (Screen) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == Screen.Home,
            onClick = { onSelect(Screen.Home) },
            icon = { Icon(painterResource(R.drawable.home_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_home)) },
        )
        NavigationBarItem(
            selected = selected == Screen.Contacts,
            onClick = { onSelect(Screen.Contacts) },
            icon = { Icon(painterResource(R.drawable.contacts_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_people)) },
        )
        NavigationBarItem(
            selected = selected == Screen.Profile,
            onClick = { onSelect(Screen.Profile) },
            icon = { Icon(painterResource(R.drawable.profile_24), contentDescription = null) },
            label = { Text(stringResource(R.string.nav_profile)) },
        )
    }
}
