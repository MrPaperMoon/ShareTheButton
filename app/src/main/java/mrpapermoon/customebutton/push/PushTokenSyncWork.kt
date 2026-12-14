package mrpapermoon.customebutton.push

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

internal fun enqueuePushTokenSync(
    context: Context,
    policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
) {
    val work = OneTimeWorkRequestBuilder<SyncPushTokenWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("sync-push-token", policy, work)
}
