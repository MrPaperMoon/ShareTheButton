package mrpapermoon.customebutton.ui.theme

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import mrpapermoon.customebutton.R
import mrpapermoon.customebutton.entity.ButtonIcon

@get:DrawableRes
internal val ButtonIcon.drawableRes: Int
    get() = when (this) {
        ButtonIcon.Message -> R.drawable.ic_button_message
        ButtonIcon.Heart -> R.drawable.ic_button_heart
        ButtonIcon.Work -> R.drawable.ic_button_work
    }

@get:StringRes
internal val ButtonIcon.labelRes: Int
    get() = when (this) {
        ButtonIcon.Message -> R.string.icon_message
        ButtonIcon.Heart -> R.string.icon_heart
        ButtonIcon.Work -> R.string.icon_work
    }
