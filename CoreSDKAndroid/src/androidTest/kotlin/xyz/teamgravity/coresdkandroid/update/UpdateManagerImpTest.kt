package xyz.teamgravity.coresdkandroid.update

import android.app.PendingIntent
import android.app.UiAutomation
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.MainThreadProbe
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.RealDispatcherProvider
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import java.util.concurrent.CopyOnWriteArrayList

class UpdateManagerImpTest {

    private companion object {
        const val VERSION_CODE = 2
        const val NO_PRIORITY = 0
        const val LOW_PRIORITY = 2
        const val HIGH_PRIORITY = 5
        const val LAUNCHER_KEY = "update"
        const val ACTION_INSTALL_STATUS = "com.google.android.play.core.install.ACTION_INSTALL_STATUS"
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val automation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
    private val fake: FakeAppUpdateManager = FakeAppUpdateManager(context)
    private val launcher: NoOpLauncher = NoOpLauncher()
    private val manager: UpdateManagerImp = createManager()

    // The fake registers a real receiver, which would hear the broadcasts of the tests that follow.
    @AfterEach
    fun stopManager() {
        manager.stop()
    }

    private fun createManager(manager: AppUpdateManager = fake): UpdateManagerImp {
        return UpdateManagerImp(
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            manager = manager
        )
    }

    // What a launcher becomes when its activity is destroyed or its composable leaves the composition.
    private fun createGoneLauncher(): ActivityResultLauncher<IntentSenderRequest> {
        val launcher = NoOpRegistry().register(
            key = LAUNCHER_KEY,
            contract = ActivityResultContracts.StartIntentSenderForResult(),
            callback = {}
        )
        launcher.unregister()
        return launcher
    }

    private fun setOptionalUpdate() {
        fake.setUpdateAvailable(VERSION_CODE, AppUpdateType.FLEXIBLE)
        fake.setUpdatePriority(LOW_PRIORITY)
    }

    private fun setForcedUpdate() {
        fake.setUpdateAvailable(VERSION_CODE, AppUpdateType.IMMEDIATE)
        fake.setUpdatePriority(HIGH_PRIORITY)
    }

    private fun acceptAndStartDownload() {
        fake.userAcceptsUpdate()
        fake.downloadStarts()
    }

    private fun acceptAndDownload() {
        acceptAndStartDownload()
        fake.downloadCompletes()
    }

    // Brings the update to where an earlier launch of the app left it, through the fake's own flow.
    private fun startEarlierFlow(type: Int) {
        fake.startUpdateFlowForResult(fake.appUpdateInfo.result, launcher, AppUpdateOptions.defaultOptions(type))
        acceptAndStartDownload()
    }

    // Sends what Google Play sends for a finished download, but from the shell, as any other app could. The command ends
    // once the broadcast was delivered, which happens in real time.
    private fun forgeFinishedDownload() {
        val states = CopyOnWriteArrayList<Int>()
        val listener = InstallStateUpdatedListener { state -> states += state.installStatus() }
        val command = "am broadcast -a $ACTION_INSTALL_STATUS --es package.name ${context.packageName} --ei install.status ${InstallStatus.DOWNLOADED}"

        fake.registerListener(listener)
        val output = ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).bufferedReader().use { it.readText() }
        fake.unregisterListener(listener)

        assertThat(output).contains("Broadcast completed")
        assertThat(states).containsExactly(InstallStatus.DOWNLOADED)
    }

    @Test
    fun constructor_buildsManagerThatAsksGooglePlay() = runTest {
        val manager = UpdateManagerImp(
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            context = context
        )

        // The test APK is not installed from Google Play, so Play offers it no update.
        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.None)
    }

    @Test
    fun monitor_announcesNothingWithoutUpdate() = runTest {
        fake.setUpdateNotAvailable()

        manager.event.test {
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesOptionalUpdateOnce() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.monitor()
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))
            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesOptionalUpdateAgainForNewInstance() = runTest {
        setOptionalUpdate()
        manager.event.test {
            manager.monitor()
            awaitItem()
        }
        val other = createManager()

        other.event.test {
            other.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))
        }
    }

    @Test
    fun monitor_announcesOptionalUpdateAgainWhenNobodyReceivedIt() = runTest {
        setOptionalUpdate()
        manager.monitor()

        manager.event.test {
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))
        }
    }

    @Test
    fun monitor_announcesOptionalUpdateAfterForcedOne() = runTest {
        manager.event.test {
            setForcedUpdate()
            manager.monitor()
            setOptionalUpdate()
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Forced))
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))
        }
    }

    @Test
    fun monitor_announcesForcedUpdateOnEveryCall() = runTest {
        setForcedUpdate()

        manager.event.test {
            manager.monitor()
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Forced))
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Forced))
        }
    }

    @Test
    fun monitor_announcesUpdateDownloadedEarlier() = runTest {
        setOptionalUpdate()
        startEarlierFlow(AppUpdateType.FLEXIBLE)
        fake.downloadCompletes()

        manager.event.test {
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
        }
    }

    @Test
    fun monitor_announcesFinishedDownloadAgainWhenNobodyReceivedIt() = runTest {
        setOptionalUpdate()
        manager.downloadAppUpdate(launcher)
        acceptAndDownload()

        manager.event.test {
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
        }
    }

    @Test
    fun monitor_announcesNothingAfterFinishedDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndDownload()
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)

            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesNothingDuringOptionalDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndStartDownload()
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesNothingWhenPriorityRisesDuringOptionalDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndStartDownload()
            fake.setUpdatePriority(HIGH_PRIORITY)
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesOptionalDownloadThatFinishesAfterRestart() = runTest {
        setOptionalUpdate()
        startEarlierFlow(AppUpdateType.FLEXIBLE)

        manager.event.test {
            manager.monitor()
            expectNoEvents()

            fake.downloadCompletes()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
            expectNoEvents()
        }
    }

    @Test
    fun monitor_asksToStartInterruptedDownload() = runTest {
        setForcedUpdate()
        startEarlierFlow(AppUpdateType.IMMEDIATE)

        manager.event.test {
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.StartDownload)
        }
    }

    @Test
    fun monitor_announcesNothingForInterruptedDownloadWithoutPriority() = runTest {
        setForcedUpdate()
        startEarlierFlow(AppUpdateType.IMMEDIATE)
        fake.setUpdatePriority(NO_PRIORITY)

        manager.event.test {
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_announcesNothingWhenInfoRequestFails() = runTest {
        setForcedUpdate()
        fake.setInstallErrorCode(InstallErrorCode.ERROR_API_NOT_AVAILABLE)

        manager.event.test {
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun checkAppUpdate_returnsNoneWithoutUpdate() = runTest {
        fake.setUpdateNotAvailable()

        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.None)
    }

    @Test
    fun checkAppUpdate_returnsTypeOfAvailableUpdate() = runTest {
        setOptionalUpdate()
        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.Optional)

        setForcedUpdate()
        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.Forced)
    }

    @Test
    fun checkAppUpdate_returnsNoneForUpdateInProgress() = runTest {
        setForcedUpdate()
        startEarlierFlow(AppUpdateType.IMMEDIATE)

        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.None)
    }

    @Test
    fun checkAppUpdate_returnsNoneWhenInfoRequestFails() = runTest {
        setForcedUpdate()
        fake.setInstallErrorCode(InstallErrorCode.ERROR_API_NOT_AVAILABLE)

        assertThat(manager.checkAppUpdate()).isEqualTo(UpdateManager.Type.None)
    }

    @Test
    fun downloadAppUpdate_startsFlexibleFlowForOptionalUpdate() {
        setOptionalUpdate()

        manager.downloadAppUpdate(launcher)

        assertThat(fake.isConfirmationDialogVisible).isTrue()
        assertThat(fake.typeForUpdateInProgress).isEqualTo(AppUpdateType.FLEXIBLE)
    }

    @Test
    fun downloadAppUpdate_startsImmediateFlowForForcedUpdate() {
        setForcedUpdate()

        manager.downloadAppUpdate(launcher)

        assertThat(fake.isImmediateFlowVisible).isTrue()
        assertThat(fake.typeForUpdateInProgress).isEqualTo(AppUpdateType.IMMEDIATE)
    }

    @Test
    fun downloadAppUpdate_resumesForcedUpdateThatLostItsPriority() = runTest {
        val recorder = RecordingAppUpdateManager(fake)
        val manager = createManager(recorder)
        setForcedUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndStartDownload()
            fake.setUpdatePriority(NO_PRIORITY)
            manager.monitor()
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.StartDownload)

            manager.downloadAppUpdate(launcher)

            assertThat(recorder.types).containsExactly(AppUpdateType.IMMEDIATE, AppUpdateType.IMMEDIATE)
        }
    }

    @Test
    fun downloadAppUpdate_startsFlowOnMainThread() {
        val probe = MainThreadProbe()
        val manager = UpdateManagerImp(
            dispatcher = RealDispatcherProvider(),
            manager = ProbedAppUpdateManager(
                manager = fake,
                probe = probe
            )
        )
        setOptionalUpdate()

        manager.downloadAppUpdate(launcher)

        assertThat(probe.awaitMain()).isTrue()
    }

    @Test
    fun downloadAppUpdate_startsNothingWithoutUpdate() {
        fake.setUpdateNotAvailable()

        manager.downloadAppUpdate(launcher)

        assertThat(fake.isConfirmationDialogVisible).isFalse()
        assertThat(fake.isImmediateFlowVisible).isFalse()
    }

    @Test
    fun downloadAppUpdate_startsNothingWhenInfoRequestFails() {
        setOptionalUpdate()
        fake.setInstallErrorCode(InstallErrorCode.ERROR_API_NOT_AVAILABLE)

        manager.downloadAppUpdate(launcher)

        assertThat(fake.isConfirmationDialogVisible).isFalse()
        assertThat(fake.isImmediateFlowVisible).isFalse()
    }

    @Test
    fun downloadAppUpdate_announcesFinishedDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndDownload()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
            expectNoEvents()
        }
    }

    @Test
    fun downloadAppUpdate_ignoresForgedFinishedDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            forgeFinishedDownload()

            expectNoEvents()
        }
    }

    @Test
    fun downloadAppUpdate_announcesFinishedDownloadOnceAfterForgedOne() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            forgeFinishedDownload()
            expectNoEvents()
            acceptAndDownload()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
            expectNoEvents()
        }
    }

    @Test
    fun downloadAppUpdate_leavesUnconfirmedDownloadToNextCheck() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndStartDownload()
            fake.setInstallErrorCode(InstallErrorCode.ERROR_API_NOT_AVAILABLE)
            fake.downloadCompletes()
            expectNoEvents()

            fake.setInstallErrorCode(InstallErrorCode.NO_ERROR)
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
        }
    }

    // runTest fails when an exception leaves the coroutine of the manager.
    @Test
    fun downloadAppUpdate_offersUpdateAgainWhenScreenIsGone() = runTest {
        val manager = createManager(
            LaunchingAppUpdateManager(
                manager = fake,
                context = context
            )
        )
        setOptionalUpdate()

        manager.event.test {
            manager.monitor()
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))

            manager.downloadAppUpdate(createGoneLauncher())
            assertThat(fake.isConfirmationDialogVisible).isFalse()
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))
            expectNoEvents()
        }
    }

    @Test
    fun downloadAppUpdate_followsNothingWhenScreenIsGone() = runTest {
        val manager = createManager(
            LaunchingAppUpdateManager(
                manager = fake,
                context = context
            )
        )
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(createGoneLauncher())
            startEarlierFlow(AppUpdateType.FLEXIBLE)
            fake.downloadCompletes()

            expectNoEvents()
        }
    }

    @Test
    fun downloadAppUpdate_doesNotOfferRefusedUpdateAgain() = runTest {
        fake.setUpdateAvailable(VERSION_CODE, AppUpdateType.IMMEDIATE)
        fake.setUpdatePriority(LOW_PRIORITY)

        manager.event.test {
            manager.monitor()
            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Available(UpdateManager.Type.Optional))

            manager.downloadAppUpdate(launcher)
            assertThat(fake.isConfirmationDialogVisible).isFalse()
            manager.monitor()

            expectNoEvents()
        }
    }

    @Test
    fun stop_stopsAnnouncingDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            manager.stop()
            acceptAndDownload()

            expectNoEvents()
        }
    }

    @Test
    fun stop_stopsAnnouncingDownloadThatIsBeingConfirmed() = runTest {
        val pending = PendingAppUpdateManager(fake)
        val manager = createManager(pending)
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            val request = pending.holdNextRequest()
            acceptAndDownload()
            manager.stop()
            request.setResult(fake.appUpdateInfo.result)

            expectNoEvents()
        }
    }

    @Test
    fun stop_leavesFinishedDownloadToNextCheck() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            manager.stop()
            acceptAndDownload()
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
        }
    }

    @Test
    fun stop_lastsUntilCheckDuringDownload() = runTest {
        setOptionalUpdate()

        manager.event.test {
            manager.downloadAppUpdate(launcher)
            acceptAndStartDownload()
            manager.stop()
            manager.monitor()
            fake.downloadCompletes()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.Downloaded)
        }
    }

    @Test
    fun installAppUpdate_installsDownloadedUpdate() {
        setOptionalUpdate()
        manager.downloadAppUpdate(launcher)
        acceptAndDownload()

        manager.installAppUpdate()

        assertThat(fake.isInstallSplashScreenVisible).isTrue()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private class ProbedAppUpdateManager(
        private val manager: AppUpdateManager,
        private val probe: MainThreadProbe
    ) : AppUpdateManager by manager {

        override fun startUpdateFlowForResult(
            info: AppUpdateInfo,
            launcher: ActivityResultLauncher<IntentSenderRequest>,
            options: AppUpdateOptions
        ): Boolean {
            probe.record()
            return manager.startUpdateFlowForResult(info, launcher, options)
        }
    }

    private class RecordingAppUpdateManager(
        private val manager: AppUpdateManager
    ) : AppUpdateManager by manager {

        val types: MutableList<Int> = mutableListOf()

        override fun startUpdateFlowForResult(
            info: AppUpdateInfo,
            launcher: ActivityResultLauncher<IntentSenderRequest>,
            options: AppUpdateOptions
        ): Boolean {
            types += options.appUpdateType()
            return manager.startUpdateFlowForResult(info, launcher, options)
        }
    }

    // Launches like Play's own client. Google's fake never touches the launcher.
    private class LaunchingAppUpdateManager(
        private val manager: AppUpdateManager,
        private val context: Context
    ) : AppUpdateManager by manager {

        override fun startUpdateFlowForResult(
            info: AppUpdateInfo,
            launcher: ActivityResultLauncher<IntentSenderRequest>,
            options: AppUpdateOptions
        ): Boolean {
            val intent = PendingIntent.getBroadcast(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
            launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
            return manager.startUpdateFlowForResult(info, launcher, options)
        }
    }

    // Answers a held request only when the test says so.
    private class PendingAppUpdateManager(
        private val manager: AppUpdateManager
    ) : AppUpdateManager by manager {

        private var held: TaskCompletionSource<AppUpdateInfo>? = null

        override fun getAppUpdateInfo(): Task<AppUpdateInfo> {
            val request = held ?: return manager.appUpdateInfo
            held = null
            return request.task
        }

        fun holdNextRequest(): TaskCompletionSource<AppUpdateInfo> {
            return TaskCompletionSource<AppUpdateInfo>().also { held = it }
        }
    }

    private class NoOpRegistry : ActivityResultRegistry() {

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?
        ) {
        }
    }

    private class NoOpLauncher : ActivityResultLauncher<IntentSenderRequest>() {

        override val contract: ActivityResultContract<IntentSenderRequest, *> = ActivityResultContracts.StartIntentSenderForResult()

        override fun launch(
            input: IntentSenderRequest,
            options: ActivityOptionsCompat?
        ) {
        }

        override fun unregister() {
        }
    }
}
