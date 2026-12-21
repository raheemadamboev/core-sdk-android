package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isSameInstanceAs
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.coroutines.EmptyCoroutineContext

class UnconfinedTestDispatcherProviderTest {

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val scheduler: TestCoroutineScheduler = main.dispatcher.scheduler
    private val provider: UnconfinedTestDispatcherProvider = UnconfinedTestDispatcherProvider(scheduler)

    @Test
    fun dispatchers_useGivenScheduler() {
        listOf(provider.main, provider.io, provider.default).forEach { dispatcher ->
            assertThat((dispatcher as TestDispatcher).scheduler).isSameInstanceAs(scheduler)
        }
    }

    @Test
    fun dispatchers_areOneUnconfinedDispatcher() {
        assertThat(provider.io).isSameInstanceAs(provider.main)
        assertThat(provider.default).isSameInstanceAs(provider.main)
        assertThat(provider.main.isDispatchNeeded(EmptyCoroutineContext)).isFalse()
    }
}
