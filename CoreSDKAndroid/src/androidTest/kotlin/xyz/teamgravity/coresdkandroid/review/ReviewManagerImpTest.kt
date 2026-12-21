package xyz.teamgravity.coresdkandroid.review

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.google.android.play.core.review.testing.FakeReviewManager
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.LaunchCatcher
import xyz.teamgravity.coresdkandroid.android.TestActivity
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import kotlin.time.Duration.Companion.days
import com.google.android.play.core.review.ReviewManager as PlayReviewManager

class ReviewManagerImpTest {

    private companion object {
        const val INSTALL_DAYS = 3
        const val LAUNCH_TIMES = 10
        const val REMIND_INTERVAL = 1
        const val LATER_DAYS = 365
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences: FakePreferences = FakePreferences()
    private val clock: FakeClock = FakeClock()

    private lateinit var scenario: ActivityScenario<TestActivity>

    @BeforeEach
    fun launchActivity() {
        scenario = ActivityScenario.launch(TestActivity::class.java)
    }

    @AfterEach
    fun closeActivity() {
        scenario.close()
    }

    private fun createManager(manager: PlayReviewManager): ReviewManagerImp {
        return ReviewManagerImp(
            preferences = preferences,
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            clock = clock,
            manager = manager
        )
    }

    private fun storeLastLaunchBeforeEligible() {
        preferences.values.value = mapOf<String, Any>(
            ReviewPreferences.InstallDate.key to (clock.now() - 30.days).toEpochMilliseconds(),
            ReviewPreferences.LaunchTimes.key to LAUNCH_TIMES - 1
        )
    }

    private fun review(manager: ReviewManagerImp): List<Intent> {
        return LaunchCatcher().catch {
            scenario.onActivity { activity -> manager.review(activity) }
        }
    }

    private fun monitor(manager: ReviewManagerImp) {
        repeat(LAUNCH_TIMES) {
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = LAUNCH_TIMES,
                remindInterval = REMIND_INTERVAL
            )
        }
    }

    @Test
    fun constructor_buildsManagerFromContext() = runTest {
        val manager = ReviewManagerImp(
            preferences = preferences,
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            clock = clock,
            context = context
        )

        manager.remindLater()

        assertThat(preferences.values.value[ReviewPreferences.IntervalDate.key]).isEqualTo(clock.now().toEpochMilliseconds())
    }

    @Test
    fun review_opensNothingWhenFlowSucceeds() {
        val manager = createManager(FakeReviewManager(context))

        val intents = review(manager)

        assertThat(intents).isEmpty()
    }

    @Test
    fun review_opensPlayStorePageWhenFlowFails() {
        val manager = createManager(FakePlayReviewManager())

        val intents = review(manager)

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Intent.ACTION_VIEW to "market://details?id=${context.packageName}")
    }

    @Test
    fun monitor_isNeverEligibleAfterSuccessfulReview() = runTest {
        val manager = createManager(FakeReviewManager(context))
        storeLastLaunchBeforeEligible()
        review(manager)

        manager.event.test {
            clock.advanceBy(LATER_DAYS.days)
            monitor(manager)

            expectNoEvents()
        }
    }

    @Test
    fun monitor_isNeverEligibleAfterFailedReview() = runTest {
        val manager = createManager(FakePlayReviewManager())
        storeLastLaunchBeforeEligible()
        review(manager)

        manager.event.test {
            clock.advanceBy(LATER_DAYS.days)
            monitor(manager)

            expectNoEvents()
        }
    }
}
