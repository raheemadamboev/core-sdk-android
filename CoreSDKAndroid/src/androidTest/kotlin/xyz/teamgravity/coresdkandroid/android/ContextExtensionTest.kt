package xyz.teamgravity.coresdkandroid.android

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.LaunchCatcher
import xyz.teamgravity.coresdkandroid.test.R
import java.util.Locale

class ContextExtensionTest {

    private companion object {
        const val URL = "https://play.google.com/store/apps/dev?id=5173702047357476752"
        const val UNHANDLED_ACTION = "xyz.teamgravity.coresdkandroid.test.UNHANDLED"
    }

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale: Locale = Locale.getDefault()
    private val configuration: Configuration = Configuration(context.resources.configuration)

    @AfterEach
    fun restoreLocale() {
        Locale.setDefault(locale)
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    }

    private fun Context.withNightMode(mode: Int): Context {
        val configuration = Configuration(resources.configuration)
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        return createConfigurationContext(configuration)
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
    fun isSystemInDarkMode_followsUiModeManager() {
        val manager = requireNotNull(context.getSystemService<UiModeManager>())

        assertThat(context.isSystemInDarkMode()).isEqualTo(manager.nightMode == UiModeManager.MODE_NIGHT_YES)
    }

    @Test
    fun isSystemInDarkMode_ignoresNightModeOfApp() {
        val system = context.isSystemInDarkMode()

        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_YES).isSystemInDarkMode()).isEqualTo(system)
        assertThat(context.withNightMode(Configuration.UI_MODE_NIGHT_NO).isSystemInDarkMode()).isEqualTo(system)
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
    fun getDrawableResourceIdFromName_returnsZeroForMissingName() {
        assertThat(context.getDrawableResourceIdFromName("ic_missing")).isEqualTo(0)
    }

    @Test
    fun getRawResourceIdFromName_findsRawFileWithOrWithoutExtension() {
        assertThat(context.getRawResourceIdFromName("data_test")).isEqualTo(R.raw.data_test)
        assertThat(context.getRawResourceIdFromName("data_test.json")).isEqualTo(R.raw.data_test)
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
