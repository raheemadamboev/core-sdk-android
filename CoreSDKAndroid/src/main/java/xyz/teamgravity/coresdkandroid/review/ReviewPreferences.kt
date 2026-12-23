package xyz.teamgravity.coresdkandroid.review

import xyz.teamgravity.coresdkandroid.preferences.PreferencesKey

internal enum class ReviewPreferences(
    override val key: String,
    override val default: Any?,
    override val encrypted: Boolean
) : PreferencesKey {
    /**
     * Moment of the first counted launch in epoch milliseconds, or null before it.
     */
    InstallDate(
        key = "xyz.teamgravity.coresdkandroid.review.InstallDate",
        default = null,
        encrypted = false
    ),
    /**
     * Moment when the user last chose to be reminded later in epoch milliseconds, or null when that never happened.
     */
    IntervalDate(
        key = "xyz.teamgravity.coresdkandroid.review.IntervalDate",
        default = null,
        encrypted = false
    ),
    LaunchTimes(
        key = "xyz.teamgravity.coresdkandroid.review.LaunchTimes",
        default = 0,
        encrypted = false
    ),
    /**
     * False once the user started a review or declined, which ends the questions for good.
     */
    ShouldCheck(
        key = "xyz.teamgravity.coresdkandroid.review.ShouldCheck",
        default = true,
        encrypted = false
    );
}