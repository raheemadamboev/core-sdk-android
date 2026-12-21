package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import assertk.assertThat
import assertk.assertions.isSameInstanceAs
import assertk.assertions.isTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class AndroidDispatcherProviderTest {

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val provider: AndroidDispatcherProvider = AndroidDispatcherProvider()

    @Test
    fun io_isDispatchersIo() {
        assertThat(provider.io).isSameInstanceAs(Dispatchers.IO)
    }

    @Test
    fun default_isDispatchersDefault() {
        assertThat(provider.default).isSameInstanceAs(Dispatchers.Default)
    }

    @Test
    fun main_isDispatchersMain() {
        assertThat(provider.main).isSameInstanceAs(Dispatchers.Main)
    }

    @Test
    fun main_runsOnDispatcherOfMainDispatcherExtension() {
        var ran = false

        CoroutineScope(provider.main).launch { ran = true }

        assertThat(ran).isTrue()
    }
}
