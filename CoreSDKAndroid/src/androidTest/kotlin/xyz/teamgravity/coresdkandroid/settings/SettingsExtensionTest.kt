package xyz.teamgravity.coresdkandroid.settings

import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ActivityScenario
import assertk.assertThat
import assertk.assertions.containsExactly
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.LaunchCatcher
import xyz.teamgravity.coresdkandroid.android.TestActivity

class SettingsExtensionTest {

    private lateinit var scenario: ActivityScenario<TestActivity>

    @BeforeEach
    fun launchActivity() {
        scenario = ActivityScenario.launch(TestActivity::class.java)
    }

    @AfterEach
    fun closeActivity() {
        scenario.close()
    }

    private fun catchLaunches(block: (activity: TestActivity) -> Unit): List<Intent> {
        return LaunchCatcher().catch {
            scenario.onActivity { activity -> block(activity) }
        }
    }

    @Test
    fun navigateAppLocaleSettings_opensLocaleSettingsOfApp() {
        var packageName = ""

        val intents = catchLaunches { activity ->
            packageName = activity.packageName
            activity.navigateAppLocaleSettings()
        }

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Settings.ACTION_APP_LOCALE_SETTINGS to "package:$packageName")
    }

    @Test
    fun navigateWirelessSettings_opensWirelessSettings() {
        val intents = catchLaunches { activity -> activity.navigateWirelessSettings() }

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Settings.ACTION_WIRELESS_SETTINGS to null)
    }
}
