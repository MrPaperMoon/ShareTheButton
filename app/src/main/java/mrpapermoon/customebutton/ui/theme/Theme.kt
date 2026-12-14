package mrpapermoon.customebutton.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

val ColorScheme: ColorScheme
    @Composable
    get() {
        val darkTheme = isSystemInDarkTheme()
        return if (darkTheme) DarkColorScheme else LightColorScheme
    }

/**
 * Applies the app Material color scheme and typography.
 *
 * @param darkTheme Whether to use the dark scheme. Defaults to the platform preference.
 * @param content Content rendered inside the theme.
 */
@Composable
fun CustomeButtonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content
    )
}
