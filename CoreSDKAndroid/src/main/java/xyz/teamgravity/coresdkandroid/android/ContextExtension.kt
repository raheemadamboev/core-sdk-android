package xyz.teamgravity.coresdkandroid.android

import android.annotation.SuppressLint
import android.app.UiModeManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.core.content.ContextCompat
import timber.log.Timber
import java.util.Locale

/**
 * Starts an activity, and calls [onError] instead of throwing when that fails. Still throws when this context is not an
 * activity and [intent] lacks [Intent.FLAG_ACTIVITY_NEW_TASK].
 *
 * @param intent
 * Intent of the activity to start.
 * @param onError
 * Called when no activity can handle [intent] or the app is not allowed to start it. Does nothing by default.
 */
fun Context.safelyStartActivity(
    intent: Intent,
    onError: () -> Unit = {}
) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Timber.e(e)
        onError()
    } catch (e: SecurityException) {
        Timber.e(e)
        onError()
    }
}

/**
 * Checks if this context is in dark mode, which includes a theme that the app chose for it.
 *
 * @return True if the resources of this context use dark mode, false otherwise.
 */
fun Context.isDarkMode(): Boolean {
    return (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

/**
 * Checks if the system is in dark mode right now, whatever theme the app uses. After
 * [UiModeManager.setApplicationNightMode] it checks the app's own choice instead.
 *
 * @return True if dark mode is on, false otherwise.
 */
@Suppress("UnusedReceiverParameter")
fun Context.isSystemInDarkMode(): Boolean {
    return (Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

/**
 * Changes the language of this context's resources in place, and the default locale of the whole app.
 *
 * @param locale
 * BCP 47 tag of the language, such as `en`, `fr` or `zh-Hant`.
 */
fun Context.setLocale(locale: String) {
    val locale = Locale.forLanguageTag(locale)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    @Suppress("DEPRECATION")
    resources.updateConfiguration(config, resources.displayMetrics)
}

/**
 * Creates a copy of this context in another language, and leaves the resources of this one as they are. Also changes
 * the default locale of the whole app.
 *
 * @param locale
 * BCP 47 tag of the language, such as `en`, `fr` or `zh-Hant`.
 * @return New context whose resources use [locale].
 */
fun Context.changeLocale(locale: String): Context {
    val locale = Locale.forLanguageTag(locale)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}

/**
 * Finds a drawable resource of the app by its name.
 *
 * @param name
 * Name of the drawable, with or without a file extension.
 * @return Resource id of the drawable, or 0 when there is none with this name.
 */
@DrawableRes
@SuppressLint("DiscouragedApi")
fun Context.getDrawableResourceIdFromName(name: String): Int {
    return resources.getIdentifier(name.removeExtension(), "drawable", packageName)
}

/**
 * Finds a raw resource of the app by its name.
 *
 * @param name
 * Name of the raw file, with or without a file extension.
 * @return Resource id of the raw file, or 0 when there is none with this name.
 */
@RawRes
@SuppressLint("DiscouragedApi")
fun Context.getRawResourceIdFromName(name: String): Int {
    return resources.getIdentifier(name.removeExtension(), "raw", packageName)
}

/**
 * Loads a drawable of the app by its name.
 *
 * @param name
 * Name of the drawable, with or without a file extension.
 * @return Drawable, or null when there is none with this name.
 */
fun Context.getDrawableFromName(name: String): Drawable? {
    return try {
        ContextCompat.getDrawable(this, getDrawableResourceIdFromName(name))
    } catch (e: Resources.NotFoundException) {
        Timber.e(e)
        null
    }
}