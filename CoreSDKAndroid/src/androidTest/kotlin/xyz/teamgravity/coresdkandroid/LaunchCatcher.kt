package xyz.teamgravity.coresdkandroid

import android.app.Activity
import android.app.Instrumentation
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry

class LaunchCatcher(
    private val missing: (intent: Intent) -> Boolean = { false },
    private val denied: (intent: Intent) -> Boolean = { false },
    private val onLaunch: (intent: Intent) -> Unit = {}
) : Instrumentation.ActivityMonitor() {

    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private val intents: MutableList<Intent> = mutableListOf()

    override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult {
        if (missing(intent)) throw ActivityNotFoundException("onStartActivity(): no activity handles <$intent>.")
        if (denied(intent)) throw SecurityException("onStartActivity(): the app may not start <$intent>.")
        intents += intent
        onLaunch(intent)
        return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    fun catch(block: () -> Unit): List<Intent> {
        instrumentation.addMonitor(this)
        try {
            block()
        } finally {
            instrumentation.removeMonitor(this)
        }
        return intents.toList()
    }
}
