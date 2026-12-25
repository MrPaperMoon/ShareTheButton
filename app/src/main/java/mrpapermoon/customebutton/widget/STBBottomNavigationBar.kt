package mrpapermoon.customebutton.widget

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import mrpapermoon.customebutton.R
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
                enabled = tab.enabled,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

@get:DrawableRes
private val STBBottomNavigationTab.icon: Int
    get() = when (this) {
        STBBottomNavigationTab.Home -> R.drawable.home_24
        STBBottomNavigationTab.Contacts -> R.drawable.contacts_24
        STBBottomNavigationTab.Profile -> R.drawable.profile_24
    }

@get:StringRes
private val STBBottomNavigationTab.label: Int
    get() = when (this) {
        STBBottomNavigationTab.Home -> R.string.nav_home
        STBBottomNavigationTab.Contacts -> R.string.nav_people
        STBBottomNavigationTab.Profile -> R.string.nav_profile
    }
