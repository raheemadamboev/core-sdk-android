package xyz.teamgravity.coresdkandroid.review

import android.app.Activity
import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.android.orZero
import xyz.teamgravity.coresdkandroid.connect.ConnectUtil
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.Preferences
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private typealias PlayReviewManager = com.google.android.play.core.review.ReviewManager

/**
 * Keeps the moment of the first [monitor] call, the launch count, the moment the user chose to be reminded later and
 * whether to keep asking in [preferences], and shows the review through the Play In-App Review API. It counts the waits
 * in 24-hour periods of [clock] since the stored moment, whatever the calendar date or time zone. When the review flow
 * fails, it opens the app's Play Store page instead. After [review] or [deny], it never asks again.
 *
 * @property preferences
 * Storage for the review state.
 * @property dispatcher
 * Dispatchers for storage, Play review requests and opening activities.
 * @property clock
 * Source of the current moment.
 * @property manager
 * Play client that requests and launches the review flow.
 */
class ReviewManagerImp internal constructor(
    private val preferences: Preferences,
    private val dispatcher: DispatcherProvider,
    private val clock: Clock,
    private val manager: PlayReviewManager
) : ReviewManager {

    /**
     * Creates the Play review client from [context].
     *
     * @param preferences
     * Storage for the review state.
     * @param dispatcher
     * Dispatchers for storage, Play review requests and opening activities.
     * @param clock
     * Source of the current moment.
     * @param context
     * Context used to create the Play review client.
     */
    constructor(
        preferences: Preferences,
        dispatcher: DispatcherProvider,
        clock: Clock,
        context: Context
    ) : this(
        preferences = preferences,
        dispatcher = dispatcher,
        clock = clock,
        manager = ReviewManagerFactory.create(context)
    )

    private val scope: CoroutineScope = CoroutineScope(dispatcher.io + SupervisorJob())

    private val _event = Channel<ReviewManager.ReviewEvent>()
    override val event: Flow<ReviewManager.ReviewEvent> = _event.receiveAsFlow()

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun monitor(
        installDays: Int,
        launchTimes: Int,
        remindInterval: Int
    ) {
        scope.launch {
            val shouldCheck = preferences.getBoolean(ReviewPreferences.ShouldCheck).first()
            if (shouldCheck == null) {
                Timber.e("monitor(): shouldCheck is null! Aborted the operation.")
                return@launch
            }

            if (!shouldCheck) {
                Timber.i("monitor(): shouldCheck is false. Aborted the operation.")
                return@launch
            }

            val now = clock.now()
            val installTime = run {
                val value = preferences.getLong(ReviewPreferences.InstallDate).first()
                if (value == null) {
                    Timber.d("monitor(): installTime is null. Put current time.")
                    preferences.upsertLong(ReviewPreferences.InstallDate, now.toEpochMilliseconds())
                }
                value?.let(Instant::fromEpochMilliseconds) ?: now
            }

            val currentLaunchTimes = preferences.getInt(ReviewPreferences.LaunchTimes).first().orZero() + 1
            preferences.upsertInt(ReviewPreferences.LaunchTimes, currentLaunchTimes)
            if (currentLaunchTimes < launchTimes) return@launch
            if (now - installTime < installDays.days) return@launch

            val intervalTime = preferences.getLong(ReviewPreferences.IntervalDate).first()?.let(Instant::fromEpochMilliseconds)
            if (intervalTime != null && now - intervalTime < remindInterval.days) return@launch

            _event.send(ReviewManager.ReviewEvent.Eligible)
        }
    }

    override fun remindLater() {
        scope.launch {
            preferences.upsertLong(ReviewPreferences.IntervalDate, clock.now().toEpochMilliseconds())
        }
    }

    override fun deny() {
        scope.launch {
            preferences.upsertBoolean(ReviewPreferences.ShouldCheck, false)
        }
    }

    override fun review(activity: Activity) {
        scope.launch {
            preferences.upsertBoolean(ReviewPreferences.ShouldCheck, false)
            try {
                val request = manager.requestReviewFlow().await()
                withContext(dispatcher.main) {
                    manager.launchReviewFlow(activity, request).await()
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Timber.e(e)
                withContext(dispatcher.main) {
                    ConnectUtil.viewAppPlayStorePage(activity)
                }
            }
        }
    }
}
