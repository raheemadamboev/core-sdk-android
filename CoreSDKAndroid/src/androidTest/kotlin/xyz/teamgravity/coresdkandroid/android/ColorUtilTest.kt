package xyz.teamgravity.coresdkandroid.android

import android.graphics.Color
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class ColorUtilTest {

    @Test
    fun parseColor_parsesValidColor() {
        assertThat(ColorUtil.parseColor("#FF0000")).isEqualTo(Color.RED)
    }

    @Test
    fun parseColor_parsesDefaultWhenColorIsInvalid() {
        val color = ColorUtil.parseColor(
            color = "#GG0000",
            default = "#0000FF"
        )

        assertThat(color).isEqualTo(Color.BLUE)
    }

    @Test
    fun parseColor_parsesNamedAndTranslucentColors() {
        assertThat(ColorUtil.parseColor("green")).isEqualTo(Color.GREEN)
        assertThat(ColorUtil.parseColor("#80FF0000")).isEqualTo(Color.argb(0x80, 0xFF, 0, 0))
    }

    @Test
    fun parseColor_parsesDefaultWhenColorIsNullOrBlank() {
        assertThat(
            ColorUtil.parseColor(
                color = null,
                default = "#0000FF"
            )
        ).isEqualTo(Color.BLUE)
        assertThat(
            ColorUtil.parseColor(
                color = " ",
                default = "#0000FF"
            )
        ).isEqualTo(Color.BLUE)
    }

    @Test
    fun parseColor_returnsTransparentWhenDefaultIsMissingOrInvalid() {
        assertThat(ColorUtil.parseColor("#GG0000")).isEqualTo(Color.TRANSPARENT)
        assertThat(
            ColorUtil.parseColor(
                color = null,
                default = "blue-ish"
            )
        ).isEqualTo(Color.TRANSPARENT)
    }
}
