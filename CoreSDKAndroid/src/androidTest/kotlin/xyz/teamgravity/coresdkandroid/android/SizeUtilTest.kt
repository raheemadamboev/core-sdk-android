package xyz.teamgravity.coresdkandroid.android

import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test
import kotlin.math.roundToInt

class SizeUtilTest {

    private companion object {
        const val TOLERANCE = 0.001F
    }

    private val density: Float = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density

    @Test
    fun dpToPx_multipliesByDisplayDensity() {
        assertThat(SizeUtil.dpToPx(10.5F)).isEqualTo((10.5F * density).roundToInt())
        assertThat(SizeUtil.dpToPx(16)).isEqualTo((16 * density).roundToInt())
    }

    @Test
    fun pxToDp_dividesByDisplayDensity() {
        assertThat(SizeUtil.pxToDp(42.5F)).isCloseTo(42.5F / density, TOLERANCE)
        assertThat(SizeUtil.pxToDp(42)).isCloseTo(42 / density, TOLERANCE)
    }

    @Test
    fun pxToDp_reversesDpToPx() {
        assertThat(SizeUtil.pxToDp(SizeUtil.dpToPx(48))).isCloseTo(48F, 1F / density)
    }
}
