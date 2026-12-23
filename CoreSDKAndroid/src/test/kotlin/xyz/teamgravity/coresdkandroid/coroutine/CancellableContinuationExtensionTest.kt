package xyz.teamgravity.coresdkandroid.coroutine

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import kotlin.coroutines.resume

class CancellableContinuationExtensionTest {

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    @Test
    fun safelyResume_resumesActiveContinuationWithValue() = runTest {
        val result = suspendCancellableCoroutine<String?> { continuation -> continuation.safelyResume("Note") }

        assertThat(result).isEqualTo("Note")
    }

    @Test
    fun safelyResume_resumesActiveContinuationWithNull() = runTest {
        val result = suspendCancellableCoroutine<String?> { continuation -> continuation.safelyResume(null) }

        assertThat(result).isNull()
    }

    @Test
    fun safelyResume_skipsInactiveContinuation() = runTest {
        val result = suspendCancellableCoroutine<String?> { continuation ->
            continuation.resume("Note")
            continuation.safelyResume("Other")
        }

        assertThat(result).isEqualTo("Note")
    }

    @Test
    fun safelyResume_resumesActiveBooleanContinuation() = runTest {
        val result = suspendCancellableCoroutine<Boolean> { continuation -> continuation.safelyResume(true) }

        assertThat(result).isTrue()
    }

    @Test
    fun safelyResume_skipsInactiveBooleanContinuation() = runTest {
        val result = suspendCancellableCoroutine<Boolean> { continuation ->
            continuation.resume(false)
            continuation.safelyResume(true)
        }

        assertThat(result).isFalse()
    }

    @Test
    fun safelyResume_resumesActiveUnitContinuation() = runTest {
        val result = suspendCancellableCoroutine<Unit> { continuation -> continuation.safelyResume() }

        assertThat(result).isEqualTo(Unit)
    }

    @Test
    fun safelyResume_skipsInactiveUnitContinuation() = runTest {
        val result = runCatching {
            suspendCancellableCoroutine<Unit> { continuation ->
                continuation.resume(Unit)
                continuation.safelyResume()
            }
        }

        assertThat(result.isSuccess).isTrue()
    }
}
