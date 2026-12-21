package xyz.teamgravity.coresdkandroid.review

import app.cash.turbine.Event
import app.cash.turbine.test
import app.cash.turbine.turbineScope
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.Preferences
import xyz.teamgravity.coresdkandroid.preferences.PreferencesKey
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toKotlinInstant

class ReviewManagerImpTest {

    private companion object {
        const val INSTALL_DAYS = 3
        const val LAUNCH_TIMES = 10
        const val REMIND_INTERVAL = 1
        const val DEFAULT_INSTALL_DAYS = 3
        const val DEFAULT_LAUNCH_TIMES = 10
        const val DEFAULT_REMIND_INTERVAL = 1
        const val EAST_ZONE = "Pacific/Kiritimati"
        const val WEST_ZONE = "Etc/GMT+12"
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val preferences: FakePreferences = FakePreferences()
    private val clock: FakeClock = FakeClock()
    private val manager: ReviewManagerImp = ReviewManagerImp(
        preferences = preferences,
        dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
        clock = clock,
        manager = FakePlayReviewManager()
    )
    private val zone: TimeZone = TimeZone.getDefault()

    @AfterEach
    fun restoreZone() {
        TimeZone.setDefault(zone)
    }

    private fun monitor() {
        manager.monitor(
            installDays = INSTALL_DAYS,
            launchTimes = LAUNCH_TIMES,
            remindInterval = REMIND_INTERVAL
        )
    }

    private fun monitor(times: Int) {
        repeat(times) { monitor() }
    }

    private fun storeLastLaunchBeforeEligible() {
        preferences.values.value = mapOf<String, Any>(
            ReviewPreferences.InstallDate.key to (clock.now() - 30.days).toEpochMilliseconds(),
            ReviewPreferences.LaunchTimes.key to LAUNCH_TIMES - 1
        )
    }

    private fun localTime(time: LocalDateTime): Instant {
        return time.atZone(ZoneId.systemDefault()).toInstant().toKotlinInstant()
    }

    @Test
    fun monitor_isNotEligibleBeforeEnoughLaunches() = runTest {
        manager.event.test {
            monitor()
            clock.advanceBy(INSTALL_DAYS.days)
            monitor(LAUNCH_TIMES - 2)

            expectNoEvents()
            assertThat(preferences.values.value[ReviewPreferences.LaunchTimes.key]).isEqualTo(LAUNCH_TIMES - 1)
        }
    }

    @Test
    fun monitor_isEligibleAtEnoughLaunches() = runTest {
        manager.event.test {
            monitor()
            clock.advanceBy(INSTALL_DAYS.days)
            monitor(LAUNCH_TIMES - 1)

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_startsInstallWaitAtFirstLaunch() = runTest {
        manager.event.test {
            monitor(LAUNCH_TIMES)

            expectNoEvents()
            assertThat(preferences.values.value[ReviewPreferences.InstallDate.key]).isEqualTo(clock.now().toEpochMilliseconds())
        }
    }

    @Test
    fun monitor_waitsInstallDaysAfterFirstLaunchOfAppThatAdoptsIt() = runTest {
        manager.event.test {
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = 1,
                remindInterval = REMIND_INTERVAL
            )
            clock.advanceBy(INSTALL_DAYS.days - 1.milliseconds)
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = 1,
                remindInterval = REMIND_INTERVAL
            )
            expectNoEvents()

            clock.advanceBy(1.milliseconds)
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = 1,
                remindInterval = REMIND_INTERVAL
            )
            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_keepsStartOfInstallWait() = runTest {
        val start = clock.now()

        monitor()
        clock.advanceBy(1.days)
        monitor()

        assertThat(preferences.values.value[ReviewPreferences.InstallDate.key]).isEqualTo(start.toEpochMilliseconds())
    }

    @Test
    fun monitor_isNotEligibleJustShortOfInstallWait() = runTest {
        manager.event.test {
            monitor(LAUNCH_TIMES)
            clock.advanceBy(INSTALL_DAYS.days - 1.milliseconds)
            monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_isEligibleWhenInstallWaitIsReached() = runTest {
        manager.event.test {
            monitor(LAUNCH_TIMES)
            clock.advanceBy(72.hours)
            monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_countsRealTimeWhenZoneMovesEast() = runTest {
        TimeZone.setDefault(TimeZone.getTimeZone(WEST_ZONE))
        manager.event.test {
            monitor(LAUNCH_TIMES)
            TimeZone.setDefault(TimeZone.getTimeZone(EAST_ZONE))
            clock.advanceBy(INSTALL_DAYS.days - 1.milliseconds)
            monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_countsRealTimeWhenZoneMovesWest() = runTest {
        TimeZone.setDefault(TimeZone.getTimeZone(EAST_ZONE))
        manager.event.test {
            monitor(LAUNCH_TIMES)
            TimeZone.setDefault(TimeZone.getTimeZone(WEST_ZONE))
            clock.advanceBy(INSTALL_DAYS.days)
            monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_isEligibleWhenEveryConditionIsMet() = runTest {
        storeLastLaunchBeforeEligible()

        manager.event.test {
            monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_isEligibleAgainOnLaterLaunch() = runTest {
        storeLastLaunchBeforeEligible()

        manager.event.test {
            monitor()
            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)

            monitor()
            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun remindLater_storesCurrentMoment() = runTest {
        manager.remindLater()

        assertThat(preferences.values.value[ReviewPreferences.IntervalDate.key]).isEqualTo(clock.now().toEpochMilliseconds())
    }

    @Test
    fun monitor_isNotEligibleWithinRemindInterval() = runTest {
        storeLastLaunchBeforeEligible()
        manager.remindLater()

        manager.event.test {
            clock.advanceBy(REMIND_INTERVAL.days - 1.milliseconds)
            monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_isEligibleWhenRemindIntervalPassed() = runTest {
        storeLastLaunchBeforeEligible()
        manager.remindLater()

        manager.event.test {
            clock.advanceBy(REMIND_INTERVAL.days)
            monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_isNotEligibleAfterMidnightWhenPostponedBeforeIt() = runTest {
        clock.instant = localTime(LocalDateTime.of(2026, 1, 1, 23, 59))
        storeLastLaunchBeforeEligible()
        manager.remindLater()

        manager.event.test {
            clock.instant = localTime(LocalDateTime.of(2026, 1, 2, 0, 1))
            monitor()

            expectNoEvents()
        }
    }

    @Test
    fun monitor_isNeverEligibleAfterDeny() = runTest {
        storeLastLaunchBeforeEligible()
        manager.deny()

        manager.event.test {
            clock.advanceBy(365.days)
            monitor(LAUNCH_TIMES)

            expectNoEvents()
            assertThat(preferences.values.value[ReviewPreferences.LaunchTimes.key]).isEqualTo(LAUNCH_TIMES - 1)
        }
    }

    @Test
    fun event_reachesOneOfTwoListeners() = runTest {
        storeLastLaunchBeforeEligible()

        turbineScope {
            val first = manager.event.testIn(backgroundScope)
            val second = manager.event.testIn(backgroundScope)

            monitor()

            val events = first.cancelAndConsumeRemainingEvents() + second.cancelAndConsumeRemainingEvents()
            assertThat(events).containsExactly(Event.Item(ReviewManager.ReviewEvent.Eligible))
        }
    }

    @Test
    fun event_waitsForListenerThatStartsLate() = runTest {
        storeLastLaunchBeforeEligible()

        monitor()

        manager.event.test {
            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_continuesCountOfEarlierRelease() = runTest {
        val installDate = (clock.now() - 4.days).toEpochMilliseconds()
        preferences.values.value = mapOf<String, Any>(
            ReviewPreferences.InstallDate.key to installDate,
            ReviewPreferences.LaunchTimes.key to 5
        )

        manager.event.test {
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = 6,
                remindInterval = REMIND_INTERVAL
            )

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
            assertThat(preferences.values.value[ReviewPreferences.LaunchTimes.key]).isEqualTo(6)
            assertThat(preferences.values.value[ReviewPreferences.InstallDate.key]).isEqualTo(installDate)
        }
    }

    @Test
    fun monitor_isNeverEligibleWhenDeniedInEarlierRelease() = runTest {
        storeLastLaunchBeforeEligible()
        preferences.values.value += ReviewPreferences.ShouldCheck.key to false

        manager.event.test {
            monitor(LAUNCH_TIMES)

            expectNoEvents()
        }
    }

    @Test
    fun monitor_countsTenLaunchesByDefault() = runTest {
        manager.event.test {
            manager.monitor()
            clock.advanceBy(DEFAULT_INSTALL_DAYS.days)
            repeat(DEFAULT_LAUNCH_TIMES - 2) { manager.monitor() }
            expectNoEvents()

            manager.monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_waitsThreeDaysByDefault() = runTest {
        manager.event.test {
            repeat(DEFAULT_LAUNCH_TIMES) { manager.monitor() }
            clock.advanceBy(DEFAULT_INSTALL_DAYS.days - 1.milliseconds)
            manager.monitor()
            expectNoEvents()

            clock.advanceBy(1.milliseconds)
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_remindsAfterOneDayByDefault() = runTest {
        preferences.values.value = mapOf<String, Any>(
            ReviewPreferences.InstallDate.key to (clock.now() - 30.days).toEpochMilliseconds(),
            ReviewPreferences.LaunchTimes.key to DEFAULT_LAUNCH_TIMES - 1
        )
        manager.remindLater()

        manager.event.test {
            clock.advanceBy(DEFAULT_REMIND_INTERVAL.days - 1.milliseconds)
            manager.monitor()
            expectNoEvents()

            clock.advanceBy(1.milliseconds)
            manager.monitor()

            assertThat(awaitItem()).isEqualTo(ReviewManager.ReviewEvent.Eligible)
        }
    }

    @Test
    fun monitor_stopsWhenShouldCheckIsMissing() = runTest {
        storeLastLaunchBeforeEligible()
        val manager = ReviewManagerImp(
            preferences = MissingShouldCheckPreferences(preferences),
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            clock = clock,
            manager = FakePlayReviewManager()
        )

        manager.event.test {
            manager.monitor(
                installDays = INSTALL_DAYS,
                launchTimes = LAUNCH_TIMES,
                remindInterval = REMIND_INTERVAL
            )

            expectNoEvents()
            assertThat(preferences.values.value[ReviewPreferences.LaunchTimes.key]).isEqualTo(LAUNCH_TIMES - 1)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private class MissingShouldCheckPreferences(
        private val preferences: FakePreferences
    ) : Preferences by preferences {

        override fun getBoolean(
            key: PreferencesKey,
            default: Boolean?
        ): Flow<Boolean?> {
            if (key == ReviewPreferences.ShouldCheck) return flowOf(null)
            return preferences.getBoolean(
                key = key,
                default = default
            )
        }
    }
}
