package xyz.teamgravity.coresdkandroid.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import xyz.teamgravity.coresdkandroid.android.safelyStartActivity

/**
 * Opens the system settings for the language of this app. Needs the context of an activity, and does nothing when the
 * device has no such settings.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun Context.navigateAppLocaleSettings() {
    val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
    intent.data = Uri.fromParts("package", packageName, null)
    safelyStartActivity(intent)
}

/**
 * Opens the system settings for wireless connections, such as Wi-Fi and Bluetooth. Needs the context of an activity,
 * and does nothing when the device has no such settings.
 */
fun Context.navigateWirelessSettings() {
    val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
    safelyStartActivity(intent)
}