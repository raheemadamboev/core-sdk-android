package xyz.teamgravity.coresdkandroid.android

import android.os.Build
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class BuildUtilTest {

    @Test
    fun atLeastChecks_followSdkInt() {
        val checks = listOf(
            BuildUtil.atLeast27() to Build.VERSION_CODES.O_MR1,
            BuildUtil.atLeast28() to Build.VERSION_CODES.P,
            BuildUtil.atLeast29() to Build.VERSION_CODES.Q,
            BuildUtil.atLeast30() to Build.VERSION_CODES.R,
            BuildUtil.atLeast31() to Build.VERSION_CODES.S,
            BuildUtil.atLeast32() to Build.VERSION_CODES.S_V2,
            BuildUtil.atLeast33() to Build.VERSION_CODES.TIRAMISU,
            BuildUtil.atLeast34() to Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            BuildUtil.atLeast35() to Build.VERSION_CODES.VANILLA_ICE_CREAM,
            BuildUtil.atLeast36() to Build.VERSION_CODES.BAKLAVA,
            BuildUtil.atLeast37() to Build.VERSION_CODES.CINNAMON_BUN
        )

        checks.forEach { (check, level) ->
            assertThat(check, "atLeast$level").isEqualTo(Build.VERSION.SDK_INT >= level)
        }
    }

    @Test
    fun atLeastMinorChecks_followSdkIntFull() {
        val full = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) Build.VERSION.SDK_INT_FULL else 0

        assertThat(BuildUtil.atLeast36Minor1()).isEqualTo(full >= Build.VERSION_CODES_FULL.BAKLAVA_1)
        assertThat(BuildUtil.atLeast37Minor1()).isEqualTo(full >= Build.VERSION_CODES_FULL.CINNAMON_BUN_1)
        assertThat(BuildUtil.atLeast37Minor2()).isEqualTo(full >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2)
    }
}
