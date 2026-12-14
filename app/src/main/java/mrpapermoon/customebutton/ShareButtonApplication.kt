package mrpapermoon.customebutton

import android.app.Application
import androidx.work.Configuration
import dev.zacsweers.metro.createGraphFactory
import mrpapermoon.customebutton.data.backend.BackendConfig
import mrpapermoon.customebutton.di.AndroidAppGraph

class ShareButtonApplication : Application(), Configuration.Provider {
    internal val graph by lazy {
        createGraphFactory<AndroidAppGraph.Factory>().create(
            context = this,
            config = BackendConfig(BuildConfig.BUTTON_API_ORIGIN),
        )
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(graph.workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        graph.pushSyncScheduler
    }
}
