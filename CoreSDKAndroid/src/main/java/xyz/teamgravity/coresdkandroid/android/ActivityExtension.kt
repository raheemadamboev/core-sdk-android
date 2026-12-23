package xyz.teamgravity.coresdkandroid.android

import android.app.Activity
import android.view.WindowInsets
import androidx.annotation.AnimRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

private fun Activity.setBarsModeImp(isLight: Boolean) {
    val window = WindowCompat.getInsetsController(window, window.decorView)
    window.isAppearanceLightStatusBars = isLight
    window.isAppearanceLightNavigationBars = isLight
}

private fun Activity.setStatusBarModeImp(isLight: Boolean) {
    val window = WindowCompat.getInsetsController(window, window.decorView)
    window.isAppearanceLightStatusBars = isLight
}

private fun Activity.setNavigationBarModeImp(isLight: Boolean) {
    val window = WindowCompat.getInsetsController(window, window.decorView)
    window.isAppearanceLightNavigationBars = isLight
}

///////////////////////////////////////////////////////////////////////////
// API
///////////////////////////////////////////////////////////////////////////

/**
 * Colors the status bar and the navigation bar with a color resource. On Android 15 and newer, the color becomes the
 * background of the window instead, and the content starts below the status bar.
 *
 * @param color
 * Resource id of the color.
 */
fun Activity.setStatusNavigationBarColorResource(@ColorRes color: Int) {
    setStatusNavigationBarColor(ContextCompat.getColor(this, color))
}

/**
 * Colors the status bar and the navigation bar. On Android 15 and newer, the color becomes the background of the window
 * instead, and the content starts below the status bar.
 *
 * @param color
 * Color as an ARGB int.
 */
fun Activity.setStatusNavigationBarColor(@ColorInt color: Int) {
    if (BuildUtil.atLeast35()) {
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            val statusBarInsets = insets.getInsets(WindowInsets.Type.statusBars())
            view.setBackgroundColor(color)
            view.setPadding(0, statusBarInsets.top, 0, 0)
            insets
        }
    } else {
        @Suppress("DEPRECATION")
        window.statusBarColor = color
        @Suppress("DEPRECATION")
        window.navigationBarColor = color
    }
}

/**
 * Overrides the animation of the activity transition that was just started. Takes effect only right after
 * `startActivity()` or `finish()`, and does nothing on Android 14 and newer.
 *
 * @param enterAnim
 * Animation resource of the activity that appears, or 0 for no animation.
 * @param exitAnim
 * Animation resource of the activity that disappears, or 0 for no animation.
 */
fun Activity.overridePre34EnterTransition(
    @AnimRes enterAnim: Int,
    @AnimRes exitAnim: Int
) {
    if (!BuildUtil.atLeast34()) {
        @Suppress("DEPRECATION")
        overridePendingTransition(enterAnim, exitAnim)
    }
}

/**
 * Overrides the animation that plays when this activity opens. Takes effect only when it is called in `onCreate()` of
 * the activity that opens, and does nothing on Android 13 and older.
 *
 * @param enterAnim
 * Animation resource of this activity, or 0 for no animation.
 * @param exitAnim
 * Animation resource of the activity that disappears, or 0 for no animation.
 */
fun Activity.overridePost34EnterTransition(
    @AnimRes enterAnim: Int,
    @AnimRes exitAnim: Int
) {
    if (BuildUtil.atLeast34()) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, enterAnim, exitAnim)
    }
}

/**
 * Makes the icons of the status bar and the navigation bar dark, for bars with a light background.
 */
fun Activity.setLightBars() {
    setBarsModeImp(true)
}

/**
 * Makes the icons of the status bar and the navigation bar light, for bars with a dark background.
 */
fun Activity.setDarkBars() {
    setBarsModeImp(false)
}

/**
 * Makes the icons of the status bar dark, for a bar with a light background.
 */
fun Activity.setLightStatusBar() {
    setStatusBarModeImp(true)
}

/**
 * Makes the icons of the status bar light, for a bar with a dark background.
 */
fun Activity.setDarkStatusBar() {
    setStatusBarModeImp(false)
}

/**
 * Makes the icons of the navigation bar dark, for a bar with a light background.
 */
fun Activity.setLightNavigationBar() {
    setNavigationBarModeImp(true)
}

/**
 * Makes the icons of the navigation bar light, for a bar with a dark background.
 */
fun Activity.setDarkNavigationBar() {
    setNavigationBarModeImp(false)
}

/**
 * Stops the system from drawing a background behind a navigation bar that is already transparent. Does not change the
 * color of the bar, and does nothing on Android 9 and older.
 */
fun Activity.setNavigationBarTransparent() {
    if (BuildUtil.atLeast29()) window.isNavigationBarContrastEnforced = false
}

/**
 * Shows the virtual keyboard.
 */
fun Activity.showKeyboard() {
    WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.ime())
}

/**
 * Hides the virtual keyboard.
 */
fun Activity.hideKeyboard() {
    WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
}