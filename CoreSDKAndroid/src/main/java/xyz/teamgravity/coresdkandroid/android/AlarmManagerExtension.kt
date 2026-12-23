package xyz.teamgravity.coresdkandroid.android

import android.app.AlarmManager

/**
 * Checks if the app may schedule exact alarms.
 *
 * @return True if the app may schedule them, which is always the case on Android 11 and older, false otherwise.
 */
fun AlarmManager.canSetExactAlarms(): Boolean {
    if (BuildUtil.atLeast31()) return canScheduleExactAlarms()
    return true
}