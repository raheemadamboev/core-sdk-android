package xyz.teamgravity.coresdkandroid.connect

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.LaunchCatcher
import xyz.teamgravity.coresdkandroid.android.TestActivity

class ConnectUtilTest {

    private companion object {
        const val PACKAGE = "xyz.teamgravity.notepad"
        const val TEXT = "Try this app"
        const val EMAIL = "support@example.com"
        const val SUBJECT = "Feedback"
        const val CHOOSER_TITLE = "Choose an app"
        const val GRAVITY_APP_URI = "market://dev?id=5173702047357476752"
        const val GRAVITY_WEB_URI = "https://play.google.com/store/apps/dev?id=5173702047357476752"
        const val MARKET_SCHEME = "market"
    }

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val packageName: String = context.packageName

    private lateinit var scenario: ActivityScenario<TestActivity>

    @BeforeEach
    fun launchActivity() {
        scenario = ActivityScenario.launch(TestActivity::class.java)
    }

    @AfterEach
    fun closeActivity() {
        scenario.close()
    }

    private fun catchLaunches(
        withoutPlayStore: Boolean = false,
        block: (activity: TestActivity) -> Unit
    ): List<Intent> {
        val catcher = LaunchCatcher(missing = { intent -> withoutPlayStore && intent.scheme == MARKET_SCHEME })
        return catcher.catch {
            scenario.onActivity { activity -> block(activity) }
        }
    }

    private fun Intent.chosen(): Intent? {
        return getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    }

    @Test
    fun getAppPlayStorePageUrl_usesPackageOfContext() {
        val url = ConnectUtil.getAppPlayStorePageUrl(context)

        assertThat(url).isEqualTo("https://play.google.com/store/apps/details?id=$packageName")
    }

    @Test
    fun getAppPlayStorePageUrl_usesGivenPackage() {
        val url = ConnectUtil.getAppPlayStorePageUrl(
            context = context,
            packageName = PACKAGE
        )

        assertThat(url).isEqualTo("https://play.google.com/store/apps/details?id=$PACKAGE")
    }

    @Test
    fun shareText_startsChooserForPlainText() {
        val intents = catchLaunches { activity ->
            ConnectUtil.shareText(
                context = activity,
                text = TEXT,
                chooserTitle = CHOOSER_TITLE
            )
        }

        val chooser = intents.single()
        val chosen = chooser.chosen()
        assertThat(chooser.action).isEqualTo(Intent.ACTION_CHOOSER)
        assertThat(chooser.getCharSequenceExtra(Intent.EXTRA_TITLE)).isEqualTo(CHOOSER_TITLE)
        assertThat(chosen?.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(chosen?.type).isEqualTo("text/plain")
        assertThat(chosen?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()).isEqualTo(TEXT)
    }

    @Test
    fun connectViaEmail_startsChooserForEmail() {
        val intents = catchLaunches { activity ->
            ConnectUtil.connectViaEmail(
                context = activity,
                email = EMAIL,
                subject = SUBJECT,
                chooserTitle = CHOOSER_TITLE
            )
        }

        val chooser = intents.single()
        val chosen = chooser.chosen()
        assertThat(chooser.action).isEqualTo(Intent.ACTION_CHOOSER)
        assertThat(chooser.getCharSequenceExtra(Intent.EXTRA_TITLE)).isEqualTo(CHOOSER_TITLE)
        assertThat(chosen?.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(chosen?.type).isEqualTo("message/rfc822")
        assertThat(chosen?.getStringArrayExtra(Intent.EXTRA_EMAIL)).isNotNull().containsExactly(EMAIL)
        assertThat(chosen?.getStringExtra(Intent.EXTRA_SUBJECT)).isEqualTo(SUBJECT)
    }

    @Test
    fun viewAppPlayStorePage_opensAppPageInPlayStore() {
        val intents = catchLaunches { activity -> ConnectUtil.viewAppPlayStorePage(activity) }

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Intent.ACTION_VIEW to "market://details?id=$packageName")
    }

    @Test
    fun viewAppPlayStorePage_opensWebPageOfGivenPackageWithoutPlayStore() {
        val intents = catchLaunches(withoutPlayStore = true) { activity ->
            ConnectUtil.viewAppPlayStorePage(
                context = activity,
                packageName = PACKAGE
            )
        }

        assertThat(intents.map { it.action to it.dataString })
            .containsExactly(Intent.ACTION_VIEW to "https://play.google.com/store/apps/details?id=$PACKAGE")
    }

    @Test
    fun viewGravityPlayStorePage_opensGravityPageInPlayStore() {
        val intents = catchLaunches { activity -> ConnectUtil.viewGravityPlayStorePage(activity) }

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Intent.ACTION_VIEW to GRAVITY_APP_URI)
    }

    @Test
    fun viewGravityPlayStorePage_opensWebPageWithoutPlayStore() {
        val intents = catchLaunches(withoutPlayStore = true) { activity -> ConnectUtil.viewGravityPlayStorePage(activity) }

        assertThat(intents.map { it.action to it.dataString }).containsExactly(Intent.ACTION_VIEW to GRAVITY_WEB_URI)
    }
}
