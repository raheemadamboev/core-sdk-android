package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/**
 * Replaces [Dispatchers.Main] with [dispatcher] before each JUnit 5 test and restores it afterwards.
 *
 * @property dispatcher
 * Dispatcher that stands in for [Dispatchers.Main]. A new [UnconfinedTestDispatcher] by default.
 */
class MainDispatcherExtension(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : BeforeEachCallback, AfterEachCallback {

    override fun beforeEach(context: ExtensionContext) {
        Dispatchers.setMain(dispatcher)
    }

    override fun afterEach(context: ExtensionContext) {
        Dispatchers.resetMain()
    }
}
