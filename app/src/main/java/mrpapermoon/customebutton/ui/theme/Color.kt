package mrpapermoon.customebutton.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Primary accent in the dark scheme. */
internal val Purple80 = Color(0xFFD0BCFF)
/** Secondary accent in the dark scheme. */
internal val PurpleGrey80 = Color(0xFFCCC2DC)
/** Tertiary accent in the dark scheme. */
internal val Pink80 = Color(0xFFEFB8C8)

/** Primary accent in the light scheme. */
internal val Purple40 = Color(0xFF6650A4)
/** Secondary accent in the light scheme. */
internal val PurpleGrey40 = Color(0xFF625B71)
/** Tertiary accent in the light scheme. */
internal val Pink40 = Color(0xFF7D5260)

/** Dark foreground candidate for button labels. */
internal val ButtonContent = Color(0xFF302530)
/** Default translucent color of the shimmer band. */
internal val ShimmerHighlight = Color.White.copy(alpha = 0.35f)

/** Light foreground candidate for button labels. */
internal val ButtonLightContent = Color.White

/** Keeps the brand text color on light surfaces and a 4.5:1 contrast on custom button colors. */
internal val Color.contentColor: Color
    get() {
        val background = luminance() + 0.05f
        val darkContrast = background / (ButtonContent.luminance() + 0.05f)
        val lightContrast = 1.05f / background
        return when {
            darkContrast >= 4.5f -> ButtonContent
            lightContrast >= 4.5f -> ButtonLightContent
            else -> Color.Black
        }
    }

/** Shared accent for contacts and their invitations. */
internal val ContactColor = Color(0xFF9DE0C3)
