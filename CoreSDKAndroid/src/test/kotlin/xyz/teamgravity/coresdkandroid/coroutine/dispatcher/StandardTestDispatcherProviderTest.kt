package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import assertk.assertThat
import assertk.assertions.isSameInstanceAs
import assertk.assertions.isTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.coroutines.EmptyCoroutineContext

class StandardTestDispatcherProviderTest {

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension(StandardTestDispatcher())

    private val scheduler: TestCoroutineScheduler = main.dispatcher.scheduler
    private val provider: StandardTestDispatcherProvider = StandardTestDispatcherProvider(scheduler)

    @Test
    fun dispatchers_useGivenScheduler() {
        listOf(provider.main, provider.io, provider.default).forEach { dispatcher ->
            assertThat((dispatcher as TestDispatcher).scheduler).isSameInstanceAs(scheduler)
        }
    }

    @Test
    fun dispatchers_areOneStandardDispatcher() {
        assertThat(provider.io).isSameInstanceAs(provider.main)
        assertThat(provider.default).isSameInstanceAs(provider.main)
        assertThat(provider.main.isDispatchNeeded(EmptyCoroutineContext)).isTrue()
    }
}
