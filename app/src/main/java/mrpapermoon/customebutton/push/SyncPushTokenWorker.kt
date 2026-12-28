package mrpapermoon.customebutton.push

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import mrpapermoon.customebutton.logging.logNonFatal
import mrpapermoon.customebutton.usecase.SyncPushTokenUseCase
import mrpapermoon.customebutton.util.runCatchingExceptions

class SyncPushTokenWorker(
    context: Context,
    params: WorkerParameters,
    private val syncPushToken: SyncPushTokenUseCase,
    private val notifications: ButtonNotifications,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return runCatchingExceptions {
            syncPushToken(notifications.enabled)
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 3) return Result.retry()
            logNonFatal { "Could not register this installation for notifications" }
            Result.failure()
        }
    }

    @Inject
    class Factory(
        private val syncPushToken: SyncPushTokenUseCase,
        private val notifications: ButtonNotifications,
    ) : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters,
        ): SyncPushTokenWorker? {
            if (workerClassName != SyncPushTokenWorker::class.java.name) return null
            return SyncPushTokenWorker(appContext, workerParameters, syncPushToken, notifications)
        }
    }
}
