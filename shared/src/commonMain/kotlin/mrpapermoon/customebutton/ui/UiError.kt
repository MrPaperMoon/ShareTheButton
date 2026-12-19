package mrpapermoon.customebutton.ui

/** Safe presentation categories. Technical details stay in the diagnostic log. */
enum class UiError {
    /** A remote operation failed and can be tried again later. */
    Server,
    /** The submitted values need correction. */
    Input,
    /** The action is unavailable in the current session or resource state. */
    State,
}
