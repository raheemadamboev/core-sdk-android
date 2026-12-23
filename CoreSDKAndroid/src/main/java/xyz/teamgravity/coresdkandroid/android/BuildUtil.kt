package xyz.teamgravity.coresdkandroid.android

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast

object BuildUtil {

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Checks for Android 8.1 (API 27, Oreo).
     *
     * @return True if the device runs Android 8.1 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.O_MR1)
    fun atLeast27(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
    }

    /**
     * Checks for Android 9 (API 28, Pie).
     *
     * @return True if the device runs Android 9 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.P)
    fun atLeast28(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
    }

    /**
     * Checks for Android 10 (API 29, Quince Tart).
     *
     * @return True if the device runs Android 10 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.Q)
    fun atLeast29(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }

    /**
     * Checks for Android 11 (API 30, Red Velvet Cake).
     *
     * @return True if the device runs Android 11 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.R)
    fun atLeast30(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }

    /**
     * Checks for Android 12 (API 31, Snow Cone).
     *
     * @return True if the device runs Android 12 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.S)
    fun atLeast31(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    /**
     * Checks for Android 12L (API 32, Snow Cone v2).
     *
     * @return True if the device runs Android 12L or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.S_V2)
    fun atLeast32(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2
    }

    /**
     * Checks for Android 13 (API 33, Tiramisu).
     *
     * @return True if the device runs Android 13 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.TIRAMISU)
    fun atLeast33(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    /**
     * Checks for Android 14 (API 34, Upside Down Cake).
     *
     * @return True if the device runs Android 14 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun atLeast34(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }

    /**
     * Checks for Android 15 (API 35, Vanilla Ice Cream).
     *
     * @return True if the device runs Android 15 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun atLeast35(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
    }

    /**
     * Checks for Android 16 (API 36, Baklava).
     *
     * @return True if the device runs Android 16 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.BAKLAVA)
    fun atLeast36(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
    }

    /**
     * Checks for Android 16 QPR2 (API 36.1, Baklava).
     *
     * @return True if the device runs Android 16 QPR2 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES_FULL.BAKLAVA_1)
    fun atLeast36Minor1(): Boolean {
        return atLeast36() && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1
    }

    /**
     * Checks for Android 17 (API 37, Cinnamon Bun).
     *
     * @return True if the device runs Android 17 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES.CINNAMON_BUN)
    fun atLeast37(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
    }

    /**
     * Checks for Android 17 QPR1 (API 37.1, Cinnamon Bun).
     *
     * @return True if the device runs Android 17 QPR1 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES_FULL.CINNAMON_BUN_1)
    fun atLeast37Minor1(): Boolean {
        return atLeast37() && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_1
    }

    /**
     * Checks for Android 17 QPR2 (API 37.2, Cinnamon Bun).
     *
     * @return True if the device runs Android 17 QPR2 or newer, false otherwise.
     */
    @ChecksSdkIntAtLeast(Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
    fun atLeast37Minor2(): Boolean {
        return atLeast37() && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2
    }
}