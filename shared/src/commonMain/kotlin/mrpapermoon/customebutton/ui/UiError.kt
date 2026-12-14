package mrpapermoon.customebutton.ui

import androidx.datastore.core.IOException
import androidx.sqlite.SQLiteException
import kotlinx.coroutines.CancellationException
import mrpapermoon.customebutton.data.backend.ApiFailure
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.repository.ButtonRepository

/** Safe presentation categories. Technical details stay in the diagnostic log. */
enum class UiError {
    /** A remote operation failed and can be tried again later. */
    Server,
    /** The submitted values need correction. */
    Input,
    /** The action is unavailable in the current session or resource state. */
    State,
}

/** Logs recoverable failures only. Flow.catch also receives fatal failures and cancellation. */
@Throws(CancellationException::class)
internal fun Throwable.reportFailure(operation: String): UiError {
    if (this !is Exception || this is CancellationException) throw this
    logNonFatal(this) { operation }
    return when (this) {
        is ApiFailure -> when (status) {
            400, 422 -> UiError.Input
            401, 403, 404, 409, 410 -> UiError.State
            else -> UiError.Server
        }
        is IllegalArgumentException -> UiError.Input
        is IOException, is SQLiteException, is IllegalStateException,
        is ButtonRepository.ButtonAlreadyExistException -> UiError.State
        else -> UiError.Server
    }
}
