package xyz.teamgravity.coresdkandroid.android

import android.content.res.Resources
import kotlin.math.roundToInt

object SizeUtil {

    /**
     * Converts dp to pixels with the display density of the system.
     *
     * @param dp
     * Size in dp.
     * @return Size in pixels, rounded to the nearest whole number.
     */
    fun dpToPx(dp: Float): Int {
        return (dp * Resources.getSystem().displayMetrics.density).roundToInt()
    }

    /**
     * Converts dp to pixels with the display density of the system.
     *
     * @param dp
     * Size in dp.
     * @return Size in pixels, rounded to the nearest whole number.
     */
    fun dpToPx(dp: Int): Int {
        return dpToPx(dp.toFloat())
    }

    /**
     * Converts pixels to dp with the display density of the system.
     *
     * @param px
     * Size in pixels.
     * @return Size in dp, not rounded.
     */
    fun pxToDp(px: Float): Float {
        return px / Resources.getSystem().displayMetrics.density
    }

    /**
     * Converts pixels to dp with the display density of the system.
     *
     * @param px
     * Size in pixels.
     * @return Size in dp, not rounded.
     */
    fun pxToDp(px: Int): Float {
        return pxToDp(px.toFloat())
    }
}