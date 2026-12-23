package xyz.teamgravity.coresdkandroid.review

import android.app.Activity
import kotlinx.coroutines.flow.Flow

/**
 * Decides when the user is eligible to be asked for an in-app review and launches the review flow.
 */
interface ReviewManager {

    /**
     * Emits [ReviewEvent.Eligible] when the user can be asked for a review. An event waits until it is collected, and
     * only one collector gets it.
     */
    val event: Flow<ReviewEvent>

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Counts this launch and emits [ReviewEvent.Eligible] through [event] when every condition is met. Does nothing
     * after [review] or [deny].
     *
     * @param installDays
     * 24-hour periods that must pass since the first launch counted by this function, whatever the calendar date or
     * time zone. 3 by default.
     * @param launchTimes
     * Launches that must happen. 10 by default.
     * @param remindInterval
     * 24-hour periods that must pass after the user chose to be reminded later. 1 by default.
     */
    fun monitor(
        installDays: Int = Default.INSTALL_DAYS,
        launchTimes: Int = Default.LAUNCH_TIMES,
        remindInterval: Int = Default.REMIND_INTERVAL
    )

    /**
     * Postpones the question until the interval passed to [monitor] is over.
     */
    fun remindLater()

    /**
     * Ends the questions for good.
     */
    fun deny()

    /**
     * Launches the in-app review flow, or opens the app's Play Store page when the flow fails. Ends the questions for
     * good, whether or not the user writes a review.
     *
     * @param activity
     * Activity that hosts the review flow.
     */
    fun review(activity: Activity)

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Events emitted through [ReviewManager.event].
     */
    enum class ReviewEvent {

        /**
         * Every condition passed to [ReviewManager.monitor] is met, so the user can be asked for a review now.
         */
        Eligible;
    }

    private object Default {
        const val INSTALL_DAYS = 3
        const val LAUNCH_TIMES = 10
        const val REMIND_INTERVAL = 1
    }
}
