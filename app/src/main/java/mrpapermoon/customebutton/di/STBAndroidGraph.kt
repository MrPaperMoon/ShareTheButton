package mrpapermoon.customebutton.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.WorkerFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import mrpapermoon.customebutton.data.FirebaseAuthRepository
import mrpapermoon.customebutton.data.FirebasePushRepository
import mrpapermoon.customebutton.data.SessionRepositoryImpl
import mrpapermoon.customebutton.data.backend.BackendApiClient
import mrpapermoon.customebutton.data.backend.BackendButtonRepository
import mrpapermoon.customebutton.data.backend.BackendConfig
import mrpapermoon.customebutton.data.backend.BackendContactRepository
import mrpapermoon.customebutton.data.backend.BackendDeviceRepository
import mrpapermoon.customebutton.data.backend.BackendNotificationHistoryRepository
import mrpapermoon.customebutton.data.backend.BackendProfileRepository
import mrpapermoon.customebutton.data.backend.createAndroidBackendApiClient
import mrpapermoon.customebutton.push.PushSyncScheduler
import mrpapermoon.customebutton.push.SyncPushTokenWorker
import mrpapermoon.customebutton.qr.QrGenerator
import mrpapermoon.customebutton.qr.ZxingQrGenerator
import mrpapermoon.customebutton.repository.AndroidClipboardRepository
import mrpapermoon.customebutton.repository.AuthRepository
import mrpapermoon.customebutton.repository.ButtonRepository
import mrpapermoon.customebutton.repository.ClipboardRepository
import mrpapermoon.customebutton.repository.ContactRepository
import mrpapermoon.customebutton.repository.DeviceRepository
import mrpapermoon.customebutton.repository.PressButton
import mrpapermoon.customebutton.repository.NotificationHistoryRepository
import mrpapermoon.customebutton.repository.ProfileRepository
import mrpapermoon.customebutton.repository.PushRepository
import mrpapermoon.customebutton.repository.SessionRepository
import mrpapermoon.customebutton.usecase.AndroidShareInvitationUseCase
import mrpapermoon.customebutton.usecase.ShareInvitationUseCase

private val Context.sessionStore by preferencesDataStore(name = "backend_session")

@DependencyGraph(AppScope::class)
interface STBAndroidGraph : STBGraph {
    val pushSyncScheduler: PushSyncScheduler
    val workerFactory: WorkerFactory

    @Binds
    fun bindWorkerFactory(factory: SyncPushTokenWorker.Factory): WorkerFactory

    @Binds
    fun bindAuth(repository: FirebaseAuthRepository): AuthRepository

    @Binds
    fun bindPush(repository: FirebasePushRepository): PushRepository

    @Binds
    fun bindSession(repository: SessionRepositoryImpl): SessionRepository

    @Binds
    fun bindButtons(repository: BackendButtonRepository): ButtonRepository

    @Binds
    fun bindContacts(repository: BackendContactRepository): ContactRepository

    @Binds
    fun bindNotificationHistory(repository: BackendNotificationHistoryRepository): NotificationHistoryRepository

    @Binds
    fun bindProfiles(repository: BackendProfileRepository): ProfileRepository

    @Binds
    fun bindDevices(repository: BackendDeviceRepository): DeviceRepository

    @Provides
    @SingleIn(AppScope::class)
    fun provideApi(config: BackendConfig, auth: AuthRepository): BackendApiClient =
        createAndroidBackendApiClient(config, auth)

    @Provides
    fun providePreferences(context: Context): DataStore<Preferences> = context.sessionStore

    @Provides
    fun provideAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    fun provideMessaging(): FirebaseMessaging = FirebaseMessaging.getInstance()

    @Provides
    fun providePressButton(repository: BackendButtonRepository): PressButton = PressButton(repository::press)

    @Provides
    fun provideClipboard(context: Context): ClipboardRepository = AndroidClipboardRepository(context)

    @Provides
    fun provideShareInvitation(context: Context): ShareInvitationUseCase = AndroidShareInvitationUseCase(context)

    @Provides
    fun provideQrGenerator(): QrGenerator = ZxingQrGenerator()

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides context: Context,
            @Provides config: BackendConfig,
        ): STBAndroidGraph
    }
}
