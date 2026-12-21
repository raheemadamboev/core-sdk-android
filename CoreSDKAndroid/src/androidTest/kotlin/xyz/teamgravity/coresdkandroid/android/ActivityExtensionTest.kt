package xyz.teamgravity.coresdkandroid.android

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.SystemClock
import android.view.WindowInsets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
import assertk.assertions.isTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicReference

class ActivityExtensionTest {

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val POLL_MILLIS = 50L
    }

    private lateinit var scenario: ActivityScenario<TestActivity>

    @BeforeEach
    fun launchActivity() {
        scenario = ActivityScenario.launch(TestActivity::class.java)
    }

    @AfterEach
    fun closeActivity() {
        scenario.close()
    }

    private fun run(block: (activity: TestActivity) -> Unit) {
        scenario.onActivity { activity -> block(activity) }
    }

    private fun <T> read(block: (activity: TestActivity) -> T): T {
        val value = AtomicReference<T>()
        scenario.onActivity { activity -> value.set(block(activity)) }
        return value.get()
    }

    private fun <T> readWhen(
        condition: (value: T) -> Boolean,
        block: (activity: TestActivity) -> T
    ): T {
        val end = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        var value = read(block)
        while (!condition(value) && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(POLL_MILLIS)
            value = read(block)
        }
        return value
    }

    private fun TestActivity.lightBars(): Pair<Boolean, Boolean> {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        return controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
    }

    private fun TestActivity.barBackground(): BarBackground {
        val decor = window.decorView
        return BarBackground(
            color = (decor.background as? ColorDrawable)?.color,
            paddingTop = decor.paddingTop,
            statusBarTop = decor.rootWindowInsets?.getInsets(WindowInsets.Type.statusBars())?.top
        )
    }

    private fun TestActivity.isKeyboardVisible(): Boolean {
        return ViewCompat.getRootWindowInsets(window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }

    @Test
    fun setLightBars_makesBothBarsLight() {
        val bars = read { activity ->
            activity.setDarkBars()
            activity.setLightBars()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(true to true)
    }

    @Test
    fun setDarkBars_makesBothBarsDark() {
        val bars = read { activity ->
            activity.setLightBars()
            activity.setDarkBars()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(false to false)
    }

    @Test
    fun setLightStatusBar_changesOnlyStatusBar() {
        val bars = read { activity ->
            activity.setDarkBars()
            activity.setLightStatusBar()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(true to false)
    }

    @Test
    fun setDarkStatusBar_changesOnlyStatusBar() {
        val bars = read { activity ->
            activity.setLightBars()
            activity.setDarkStatusBar()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(false to true)
    }

    @Test
    fun setLightNavigationBar_changesOnlyNavigationBar() {
        val bars = read { activity ->
            activity.setDarkBars()
            activity.setLightNavigationBar()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(false to true)
    }

    @Test
    fun setDarkNavigationBar_changesOnlyNavigationBar() {
        val bars = read { activity ->
            activity.setLightBars()
            activity.setDarkNavigationBar()
            activity.lightBars()
        }

        assertThat(bars).isEqualTo(true to false)
    }

    @Test
    fun setStatusNavigationBarColor_paintsWindowBehindStatusBar() {
        run { activity ->
            activity.setStatusNavigationBarColor(Color.RED)
            activity.window.decorView.requestApplyInsets()
        }

        val background = readWhen(
            condition = { value -> value.color == Color.RED && value.paddingTop == value.statusBarTop },
            block = { activity -> activity.barBackground() }
        )

        assertThat(background.color).isEqualTo(Color.RED)
        assertThat(background.paddingTop).isGreaterThan(0)
        assertThat(background.paddingTop).isEqualTo(background.statusBarTop)
    }

    @Test
    fun setStatusNavigationBarColorResource_paintsWindowWithColorOfResource() {
        val color = read { activity -> activity.getColor(android.R.color.holo_green_dark) }
        run { activity ->
            activity.setStatusNavigationBarColorResource(android.R.color.holo_green_dark)
            activity.window.decorView.requestApplyInsets()
        }

        val background = readWhen(
            condition = { value -> value.color == color },
            block = { activity -> activity.barBackground() }
        )

        assertThat(background.color).isEqualTo(color)
    }

    @Test
    fun setNavigationBarTransparent_stopsEnforcingContrast() {
        val enforced = read { activity ->
            activity.window.isNavigationBarContrastEnforced = true
            activity.setNavigationBarTransparent()
            activity.window.isNavigationBarContrastEnforced
        }

        assertThat(enforced).isFalse()
    }

    @Test
    fun showKeyboard_showsKeyboardForFocusedField() {
        run { activity ->
            activity.field.requestFocus()
            activity.showKeyboard()
        }

        val visible = readWhen(
            condition = { value -> value },
            block = { activity -> activity.isKeyboardVisible() }
        )

        assertThat(visible).isTrue()
    }

    @Test
    fun hideKeyboard_hidesKeyboard() {
        run { activity ->
            activity.field.requestFocus()
            activity.showKeyboard()
        }
        readWhen(
            condition = { value -> value },
            block = { activity -> activity.isKeyboardVisible() }
        )

        run { activity -> activity.hideKeyboard() }
        val visible = readWhen(
            condition = { value -> !value },
            block = { activity -> activity.isKeyboardVisible() }
        )

        assertThat(visible).isFalse()
    }

    @Test
    fun overrideEnterTransitions_keepActivityResumed() {
        run { activity ->
            activity.overridePre34EnterTransition(
                enterAnim = android.R.anim.fade_in,
                exitAnim = android.R.anim.fade_out
            )
            activity.overridePost34EnterTransition(
                enterAnim = android.R.anim.fade_in,
                exitAnim = android.R.anim.fade_out
            )
        }

        assertThat(scenario.state).isEqualTo(Lifecycle.State.RESUMED)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private data class BarBackground(
        val color: Int?,
        val paddingTop: Int,
        val statusBarTop: Int?
    )
}
