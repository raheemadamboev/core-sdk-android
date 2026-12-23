package xyz.teamgravity.coresdkandroid.android

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.graphics.toColorInt

object ColorUtil {

    @ColorInt
    private fun safelyParseColor(
        color: String?,
        @ColorInt onDefault: () -> Int
    ): Int {
        if (color.isNullOrBlank()) return onDefault()
        return try {
            color.toColorInt()
        } catch (_: IllegalArgumentException) {
            onDefault()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Parses a color in the format `#RRGGBB` or `#AARRGGBB`, or by its name, such as `red`.
     *
     * @param color
     * Text of the color.
     * @param default
     * Text of the color to use when [color] is null, blank or invalid.
     * @return Color as an ARGB int, or [Color.TRANSPARENT] when neither text is a valid color.
     */
    @ColorInt
    fun parseColor(
        color: String?,
        default: String? = null
    ): Int = safelyParseColor(
        color = color,
        onDefault = {
            safelyParseColor(
                color = default,
                onDefault = { Color.TRANSPARENT }
            )
        }
    )
}