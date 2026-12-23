package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import assertk.assertThat
import assertk.assertions.isSameInstanceAs
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class TestDispatcherProviderTest {

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val provider: TestDispatcherProvider = TestDispatcherProvider(main.dispatcher)

    @Test
    fun dispatchers_areGivenDispatcher() {
        assertThat(provider.main).isSameInstanceAs(main.dispatcher)
        assertThat(provider.io).isSameInstanceAs(main.dispatcher)
        assertThat(provider.default).isSameInstanceAs(main.dispatcher)
    }
}
