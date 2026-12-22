package xyz.teamgravity.coresdkandroid.update

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider

/**
 * Uses the Play In-App Updates API. An update whose priority, set through the Play Developer API when the release is
 * published, is 4 or 5 is [UpdateManager.Type.Forced]; a lower one is [UpdateManager.Type.Optional]. An update in
 * progress keeps the type this instance started it with. When another instance started it, before the app was restarted
 * for example, the type comes from the priority Play reports at that moment, and is [UpdateManager.Type.Optional]
 * without one.
 *
 * Each instance announces an optional update and a finished download until the app received the event once, while a
 * forced update is announced on every [monitor] call. Any app can send the broadcast that reports a finished download,
 * so the download is announced only after Play's own update info confirms it.
 *
 * @property dispatcher
 * Dispatchers for Play update requests and starting the update flow.
 * @property manager
 * Play client that checks for updates and runs the update flow.
 */
class UpdateManagerImp internal constructor(
    private val dispatcher: DispatcherProvider,
    private val manager: AppUpdateManager
) : UpdateManager {

    /**
     * Creates the Play update client from [context].
     *
     * @param dispatcher
     * Dispatchers for Play update requests and starting the update flow.
     * @param context
     * Context used to create the Play update client.
     */
    constructor(
        dispatcher: DispatcherProvider,
        context: Context
    ) : this(
        dispatcher = dispatcher,
        manager = AppUpdateManagerFactory.create(context)
    )

    private val scope: CoroutineScope = CoroutineScope(dispatcher.io + SupervisorJob())

    private val _event = Channel<UpdateManager.UpdateEvent>()
    override val event: Flow<UpdateManager.UpdateEvent> = _event.receiveAsFlow()

    // Read and written only on dispatcher.main, so that two checks at the same time cannot send the same event twice.
    private var updateAvailableNotified: Boolean = false
    private var updateDownloadedNotified: Boolean = false
    private var updateStartedType: UpdateManager.Type? = null

    // Unregistering the listener does not stop a confirmation that is already running, so it checks this as well.
    @Volatile
    private var following: Boolean = false

    // Only a hint: any app can send the broadcast behind it.
    private val listener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) confirmDownloaded()
    }

    private fun confirmDownloaded() {
        scope.launch {
            val info = getAppUpdateInfoSafely() ?: return@launch
            withContext(dispatcher.main) {
                if (following && info.installStatus() == InstallStatus.DOWNLOADED) announceDownloaded()
            }
        }
    }

    private suspend fun getAppUpdateInfoSafely(): AppUpdateInfo? {
        return withContext(dispatcher.io) {
            try {
                return@withContext manager.appUpdateInfo.await()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Timber.e(e)
                return@withContext null
            }
        }
    }

    private fun announceDownloaded() {
        if (updateDownloadedNotified) return
        updateDownloadedNotified = _event.trySend(UpdateManager.UpdateEvent.Downloaded).isSuccess
    }

    private fun handleAppUpdateInfo(info: AppUpdateInfo) {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            Timber.i("monitor(): update is already downloaded.")
            announceDownloaded()
            return
        }

        when (info.updateAvailability()) {
            UpdateAvailability.UPDATE_AVAILABLE -> announceAvailable(getType(info))
            UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> continueUpdate(getType(info))
            else -> Timber.i("monitor(): update is not available.")
        }
    }

    // Google Play defines the priority only while an update is available, so the type that was started comes first.
    private fun getType(info: AppUpdateInfo): UpdateManager.Type {
        val type = UpdateManager.Type.fromPriority(info.updatePriority())
        if (info.updateAvailability() != UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) return type
        return updateStartedType ?: type
    }

    private fun announceAvailable(type: UpdateManager.Type) {
        if (type == UpdateManager.Type.Optional && updateAvailableNotified) return
        val received = _event.trySend(UpdateManager.UpdateEvent.Available(type)).isSuccess
        if (type == UpdateManager.Type.Optional) updateAvailableNotified = received
    }

    private fun continueUpdate(type: UpdateManager.Type) {
        if (type == UpdateManager.Type.Forced) {
            _event.trySend(UpdateManager.UpdateEvent.StartDownload)
        } else {
            follow()
        }
    }

    private fun follow() {
        following = true
        manager.registerListener(listener)
    }

    private fun startUpdate(
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        val result = info.updateAvailability()
        if (result == UpdateAvailability.UPDATE_NOT_AVAILABLE || result == UpdateAvailability.UNKNOWN) {
            Timber.w("downloadAppUpdate(): update is not available. Aborted the operation.")
            return
        }

        val type = getType(info)
        Timber.i("downloadAppUpdate(): starting <$type> update.")

        val started = try {
            manager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.defaultOptions(type.value)
            )
        } catch (e: IllegalStateException) {
            Timber.e(e, "downloadAppUpdate(): launcher is not registered anymore! Aborted the operation.")
            updateAvailableNotified = false
            return
        }

        if (!started) {
            Timber.w("downloadAppUpdate(): Google Play refused to start the update.")
            return
        }

        updateStartedType = type
        follow()
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun monitor() {
        scope.launch {
            val info = getAppUpdateInfoSafely() ?: return@launch
            withContext(dispatcher.main) {
                handleAppUpdateInfo(info)
            }
        }
    }

    override fun stop() {
        following = false
        manager.unregisterListener(listener)
    }

    override suspend fun checkAppUpdate(): UpdateManager.Type {
        val info = getAppUpdateInfoSafely() ?: return UpdateManager.Type.None
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return UpdateManager.Type.None
        return UpdateManager.Type.fromPriority(info.updatePriority())
    }

    override fun downloadAppUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        scope.launch {
            val info = getAppUpdateInfoSafely() ?: return@launch
            withContext(dispatcher.main) {
                startUpdate(
                    info = info,
                    launcher = launcher
                )
            }
        }
    }

    override fun installAppUpdate() {
        manager.completeUpdate()
    }
}
