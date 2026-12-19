package mrpapermoon.customebutton.ui

import androidx.datastore.core.IOException
import androidx.sqlite.SQLiteException
import kotlinx.coroutines.CancellationException
import mrpapermoon.customebutton.data.backend.ApiFailure
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.repository.ButtonRepository

/**
 * Logs a recoverable exception and returns the [UiError] category the UI can display.
 *
 * [operation] supplies the diagnostic message to [logNonFatal]. Cancellation and any [Throwable]
 * outside the [Exception] hierarchy propagate without evaluating [operation].
 *
 * @throws CancellationException if the receiver signals coroutine cancellation.
 */
@Throws(CancellationException::class)
internal fun Throwable.reportFailure(operation: () -> String): UiError {
    if (this !is Exception || this is CancellationException) throw this
    logNonFatal(this, operation)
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
