package xyz.teamgravity.coresdkandroid.coroutine

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension

class ReentrantMutexTest {

    private companion object {
        const val WORK_MILLIS = 1_000L
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val mutex: Mutex = Mutex()

    @Test
    fun withReentrantLock_holdsLockWhileBlockRuns() = runTest {
        val locked = mutex.withReentrantLock { mutex.isLocked }

        assertThat(locked).isTrue()
        assertThat(mutex.isLocked).isFalse()
    }

    @Test
    fun withReentrantLock_runsNestedLockWithoutDeadlock() = runTest {
        val value = mutex.withReentrantLock {
            mutex.withReentrantLock { 7 }
        }

        assertThat(value).isEqualTo(7)
    }

    @Test
    fun withReentrantLock_makesOtherCoroutineWait() = runTest {
        val steps = mutableListOf<String>()

        val first = launch {
            mutex.withReentrantLock {
                steps += "first started"
                delay(WORK_MILLIS)
                steps += "first finished"
            }
        }
        val second = launch {
            mutex.withReentrantLock {
                steps += "second started"
            }
        }
        joinAll(first, second)

        assertThat(steps).containsExactly("first started", "first finished", "second started")
    }
}
