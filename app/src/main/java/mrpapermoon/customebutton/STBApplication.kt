package mrpapermoon.customebutton

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import dev.zacsweers.metro.createGraphFactory
import mrpapermoon.customebutton.data.backend.BackendConfig
import mrpapermoon.customebutton.di.STBAndroidGraph

class STBApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(graph(this).workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        graph(this).pushSyncScheduler
    }

    internal companion object {
        private var instance: STBAndroidGraph? = null

        /** Returns the process graph, retaining only the application context of [context]. */
        @Synchronized
        fun graph(context: Context): STBAndroidGraph =
            instance ?: createGraphFactory<STBAndroidGraph.Factory>().create(
                context = context.applicationContext,
                config = BackendConfig(BuildConfig.BUTTON_API_ORIGIN),
            ).also { instance = it }
    }
}
