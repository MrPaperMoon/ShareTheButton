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

/** App colors selected by the system's dark theme setting. */
val ColorScheme: ColorScheme
    @Composable
    get() {
        val darkTheme = isSystemInDarkTheme()
        return if (darkTheme) DarkColorScheme else LightColorScheme
    }

/**
 * Applies the app's [ColorScheme] and [Typography] to [content].
 *
 * The color scheme follows the system setting even when the caller provides [darkTheme].
 */
// TODO: support darkTheme
@Composable
fun STBTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content
    )
}
