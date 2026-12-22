package xyz.teamgravity.coresdkandroid.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.MainThreadProbe
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.RealDispatcherProvider
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider

class UpdateManagerImpTest {

    private companion object {
        const val VERSION_CODE = 2
        const val LOW_PRIORITY = 2
        const val HIGH_PRIORITY = 5
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val fake: FakeAppUpdateManager = FakeAppUpdateManager(InstrumentationRegistry.getInstrumentation().targetContext)
    private val launcher: NoOpLauncher = NoOpLauncher()
    private val manager: UpdateManagerImp = createManager()

    private fun createManager(): UpdateManagerImp {
        return UpdateManagerImp(
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            manager = fake
        )
    }

    private fun setOptionalUpdate() {
        fake.setUpdateAvailable(VERSION_CODE, AppUpdateType.FLEXIBLE)
        fake.setUpdatePriority(LOW_PRIORITY)
    }

    private fun setForcedUpdate() {
        fake.setUpdateAvailable(VERSION_CODE, AppUpdateType.IMMEDIATE)
        fake.setUpdatePriority(HIGH_PRIORITY)
    }

    private fun acceptAndDownload() {
        fake.userAcceptsUpdate()
        fake.downloadStarts()
        fake.downloadCompletes()
    }

    // Brings the update to where an earlier launch of the app left it, through the fake's own flow.
    private fun startEarlierFlow(type: Int) {
        fake.startUpdateFlowForResult(fake.appUpdateInfo.result, launcher, AppUpdateOptions.defaultOptions(type))
        fake.userAcceptsUpdate()
        fake.downloadStarts()
    }

    @Test
    fun constructor_buildsManagerThatAsksGooglePlay() = runTest {
        val manager = UpdateManagerImp(
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            context = InstrumentationRegistry.getInstrumentation().targetContext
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
    fun monitor_asksToStartInterruptedDownload() = runTest {
        setForcedUpdate()
        startEarlierFlow(AppUpdateType.IMMEDIATE)

        manager.event.test {
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(UpdateManager.UpdateEvent.StartDownload)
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
