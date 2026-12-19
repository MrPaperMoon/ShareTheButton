package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ButtonUiState

val ButtonUiState.isValid: Boolean
    get() {
        return !hasEmptyFields &&
                title.length <= BUTTON_LIMIT &&
                actionText.length <= BUTTON_LIMIT &&
                notificationText.length <= NOTIFICATION_LIMIT
    }