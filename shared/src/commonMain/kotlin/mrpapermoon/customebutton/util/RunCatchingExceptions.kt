package mrpapermoon.customebutton.util

import kotlin.coroutines.cancellation.CancellationException

/** Captures ordinary exceptions while propagating coroutine cancellation and [Error]. */
inline fun <T> runCatchingExceptions(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}
