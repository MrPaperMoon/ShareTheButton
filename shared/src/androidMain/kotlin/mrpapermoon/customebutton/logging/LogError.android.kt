package mrpapermoon.customebutton.logging

import com.google.firebase.crashlytics.FirebaseCrashlytics
import mrpapermoon.customebutton.data.RemoteDataException
import org.apache.logging.log4j.LogManager

private val logger = LogManager.getLogger("CustomeButton")

actual fun logNonFatal(error: Throwable, getMessage: () -> String) {
    val message = getMessage()
    val diagnostic = error.diagnostic()
    logger.error(message, diagnostic)
    runCatching {
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.log(message)
        crashlytics.recordException(diagnostic)
    }.onFailure { logger.warn("Could not record the failure in Crashlytics", it) }
}

actual fun logBreadcrumb(getMessage: () -> String) {
    val message = getMessage()
    logger.info(message)
    runCatching {
        FirebaseCrashlytics.getInstance().log(message)
    }.onFailure { logger.warn("Could not record the breadcrumb in Crashlytics", it) }
}

// SDK exception messages may contain request data. Keep stack frames, types and vetted codes.
private fun Throwable.diagnostic(): Exception {
    val details = generateSequence(this) { it.cause }.take(5).joinToString(" <- ") { failure ->
        val code = failure.message.orEmpty()
        if (failure is RemoteDataException && safeCode.matches(code)) code else failure.javaClass.name
    }
    return Exception(details).also { it.stackTrace = stackTrace }
}

private val safeCode = Regex("API returned HTTP [0-9]{3}|Firebase Auth: [A-Za-z0-9_]+")
