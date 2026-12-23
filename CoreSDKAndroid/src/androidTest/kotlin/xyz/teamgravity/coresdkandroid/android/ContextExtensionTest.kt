package xyz.teamgravity.coresdkandroid.android

import android.app.UiAutomation
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isSameInstanceAs
import assertk.assertions.isTrue
import assertk.assertions.single
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.LaunchCatcher
import xyz.teamgravity.coresdkandroid.test.R
import java.util.Locale

class ContextExtensionTest {

    private companion object {
        const val URL = "https://play.google.com/store/apps/dev?id=5173702047357476752"
        const val UNHANDLED_ACTION = "xyz.teamgravity.coresdkandroid.test.UNHANDLED"
        const val TIMEOUT_MILLIS = 5_000L
        const val POLL_MILLIS = 50L
    }

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale: Locale = Locale.getDefault()
    private val configuration: Configuration = Configuration(context.resources.configuration)
    private val automation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
    private val power: PowerManager = requireNotNull(context.getSystemService<PowerManager>())
    private val uiMode: UiModeManager = requireNotNull(context.getSystemService<UiModeManager>())
    private val systemDark: Boolean = context.isDarkMode()
    private val nightMode: String = shell("cmd uimode night").substringAfter(": ")
    private val batterySaver: Int = if (power.isPowerSaveMode) 1 else 0

    @AfterEach
    fun restoreSettingsAndLocale() {
        shell("cmd uimode night $nightMode")
        // Goes before the battery, because battery saver that charging interrupts comes back at the next unplug.
        shell("cmd power set-mode $batterySaver")
        shell("dumpsys battery reset")
        // The next test must not start while a change is still on its way.
        await { context.isDarkMode() == systemDark }

        Locale.setDefault(locale)
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    }

    // Runs the command to its end, because the output closes only then.
    private fun shell(command: String): String {
        return ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).bufferedReader().use { it.readText() }.trim()
    }

    private fun await(condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        while (!condition() && SystemClock.uptimeMillis() < end) SystemClock.sleep(POLL_MILLIS)
    }

    // Android updates the system's resources before the app's, so once the app has the new state, the system has it too.
    private fun awaitSystem(dark: Boolean) {
        await { context.isDarkMode() == dark }
        assertThat(context.isDarkMode()).isEqualTo(dark)
    }

    private fun makeSystemDark() {
        shell("cmd uimode night yes")
        awaitSystem(true)
    }

    private fun makeSystemLight() {
        shell("cmd power set-mode 0")
        shell("cmd uimode night no")
        awaitSystem(false)
    }

    // While the screen is on, Android waits for it to turn off before it applies a schedule, so the system keeps the
    // state it had at any time of the day.
    private fun followSchedule() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        shell("input keyevent KEYCODE_WAKEUP")
        await { power.isInteractive }
        shell("cmd uimode night custom_schedule")
        assertThat(uiMode.nightMode).isEqualTo(UiModeManager.MODE_NIGHT_CUSTOM)
    }

    // Battery saver does not start while the phone charges, and Android notices the unplugging a moment later, so the
    // command is repeated until it works.
    private fun turnOnBatterySaver() {
        shell("dumpsys battery unplug")
        await {
            shell("cmd power set-mode 1")
            return@await power.isPowerSaveMode
        }
        assertThat(power.isPowerSaveMode).isTrue()
    }

    private fun Context.configurationWithNightMode(mode: Int): Configuration {
        val configuration = Configuration(resources.configuration)
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        return configuration
    }

    private fun Context.withNightMode(mode: Int): Context {
        return createConfigurationContext(configurationWithNightMode(mode))
    }

    // Changes the app's own resources in place, as AppCompat does, and changes them back after the block.
    @Suppress("DEPRECATION")
    private fun withNightModeInApp(
        mode: Int,
        block: () -> Unit
    ) {
        val original = Configuration(context.resources.configuration)
        context.resources.updateConfiguration(context.configurationWithNightMode(mode), context.resources.displayMetrics)
        try {
            block()
        } finally {
            context.resources.updateConfiguration(original, context.resources.displayMetrics)
        }
    }

    @Test
    fun safelyStartActivity_startsActivity() {
        val intent = Intent(Intent.ACTION_VIEW, URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        var errors = 0

        val intents = LaunchCatcher().catch {
            context.safelyStartActivity(
                intent = intent,
                onError = { errors++ }
            )
        }

        assertThat(intents).single().isSameInstanceAs(intent)
        assertThat(errors).isEqualTo(0)
    }

    @Test
    fun safelyStartActivity_callsOnErrorWhenNoActivityHandlesIntent() {
        val intent = Intent(UNHANDLED_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        var errors = 0

        context.safelyStartActivity(
            intent = intent,
            onError = { errors++ }
        )

        assertThat(errors).isEqualTo(1)
    }

    @Test
    fun safelyStartActivity_callsOnErrorWhenLaunchIsNotAllowed() {
        val intent = Intent(Intent.ACTION_VIEW, URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        var errors = 0

        LaunchCatcher(denied = { true }).catch {
            context.safelyStartActivity(
                intent = intent,
                onError = { errors++ }
            )
        }

        assertThat(errors).isEqualTo(1)
    }

    @Test
    fun isDarkMode_followsNightModeOfConfiguration() {
        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_YES).isDarkMode()).isTrue()
        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_NO).isDarkMode()).isFalse()
    }

    @Test
    fun isSystemInDarkMode_returnsTrueWhenDarkThemeIsOn() {
        makeSystemDark()

        assertThat(context.isSystemInDarkMode()).isTrue()
    }

    @Test
    fun isSystemInDarkMode_returnsFalseWhenDarkThemeIsOff() {
        makeSystemLight()

        assertThat(context.isSystemInDarkMode()).isFalse()
    }

    @Test
    fun isSystemInDarkMode_returnsTrueWhenSystemIsDarkOnSchedule() {
        makeSystemDark()
        followSchedule()

        assertThat(context.isSystemInDarkMode()).isTrue()
    }

    @Test
    fun isSystemInDarkMode_returnsFalseWhenSystemIsLightOnSchedule() {
        makeSystemLight()
        followSchedule()

        assertThat(context.isSystemInDarkMode()).isFalse()
    }

    @Test
    fun isSystemInDarkMode_returnsTrueWhenBatterySaverMakesSystemDark() {
        makeSystemLight()
        turnOnBatterySaver()
        awaitSystem(true)

        assertThat(context.isSystemInDarkMode()).isTrue()
    }

    @Test
    fun isSystemInDarkMode_ignoresNightModeOfAppOnLightSystem() {
        makeSystemLight()

        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_YES).isSystemInDarkMode()).isFalse()
        withNightModeInApp(Configuration.UI_MODE_NIGHT_YES) {
            assertThat(context.isDarkMode()).isTrue()
            assertThat(context.isSystemInDarkMode()).isFalse()
        }
    }

    @Test
    fun isSystemInDarkMode_ignoresNightModeOfAppOnDarkSystem() {
        makeSystemDark()

        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_NO).isSystemInDarkMode()).isTrue()
        withNightModeInApp(Configuration.UI_MODE_NIGHT_NO) {
            assertThat(context.isDarkMode()).isFalse()
            assertThat(context.isSystemInDarkMode()).isTrue()
        }
    }

    @Test
    fun setLocale_changesResourcesAndDefaultLocale() {
        context.setLocale("fr")

        assertThat(context.resources.configuration.locales[0]).isEqualTo(Locale.FRENCH)
        assertThat(Locale.getDefault()).isEqualTo(Locale.FRENCH)
    }

    @Test
    fun changeLocale_returnsContextWithLocale() {
        val localized = context.changeLocale("de")

        assertThat(localized.resources.configuration.locales[0]).isEqualTo(Locale.GERMAN)
        assertThat(Locale.getDefault()).isEqualTo(Locale.GERMAN)
    }

    @Test
    fun changeLocale_keepsResourcesOfReceiver() {
        context.changeLocale("de")

        assertThat(context.resources.configuration.locales[0]).isEqualTo(configuration.locales[0])
    }

    @Test
    fun getDrawableResourceIdFromName_findsDrawableWithOrWithoutExtension() {
        assertThat(context.getDrawableResourceIdFromName("ic_test")).isEqualTo(R.drawable.ic_test)
        assertThat(context.getDrawableResourceIdFromName("ic_test.png")).isEqualTo(R.drawable.ic_test)
    }

    @Test
    fun getDrawableResourceIdFromName_findsDrawableWithSpaceAfterDot() {
        assertThat(context.getDrawableResourceIdFromName("ic_test. png")).isEqualTo(R.drawable.ic_test)
    }

    @Test
    fun getDrawableResourceIdFromName_returnsZeroForMissingName() {
        assertThat(context.getDrawableResourceIdFromName("ic_missing")).isEqualTo(0)
    }

    @Test
    fun getRawResourceIdFromName_findsRawFileWithOrWithoutExtension() {
        assertThat(context.getRawResourceIdFromName("data_test")).isEqualTo(R.raw.data_test)
        assertThat(context.getRawResourceIdFromName("data_test.json")).isEqualTo(R.raw.data_test)
    }

    @Test
    fun getRawResourceIdFromName_findsRawFileWithSpaceAfterDot() {
        assertThat(context.getRawResourceIdFromName("data_test. json")).isEqualTo(R.raw.data_test)
    }

    @Test
    fun getRawResourceIdFromName_returnsZeroForMissingName() {
        assertThat(context.getRawResourceIdFromName("data_missing.json")).isEqualTo(0)
    }

    @Test
    fun getDrawableFromName_returnsDrawable() {
        assertThat(context.getDrawableFromName("ic_test.png")).isNotNull()
    }

    @Test
    fun getDrawableFromName_returnsNullForMissingName() {
        assertThat(context.getDrawableFromName("ic_missing")).isNull()
    }
}
