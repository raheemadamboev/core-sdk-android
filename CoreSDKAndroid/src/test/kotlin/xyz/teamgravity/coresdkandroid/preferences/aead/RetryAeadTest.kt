package xyz.teamgravity.coresdkandroid.preferences.aead

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.cause
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThanOrEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isSameInstanceAs
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.preferences.FakeAead
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreUnavailableException
import java.security.ProviderException
import javax.crypto.BadPaddingException
import javax.crypto.KeyGenerator
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

class RetryAeadTest {

    private companion object {
        const val VALUE = "1, 2, 3, 4"
        val ASSOCIATED_DATA = "file".toByteArray()
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    private val aead: FakeAead = FakeAead()
    private val retry: RetryAead = RetryAead(aead)

    private fun encrypt(): ByteArray {
        return retry.encrypt(VALUE.toByteArray(), ASSOCIATED_DATA)
    }

    @Test
    fun encrypt_retriesOneError() {
        aead.failures = 1

        assertThat(String(retry.decrypt(encrypt(), ASSOCIATED_DATA))).isEqualTo(VALUE)
    }

    @Test
    fun encrypt_waitsBeforeRetry() {
        aead.failures = 1

        assertThat(measureTime { encrypt() }).isGreaterThanOrEqualTo(100.milliseconds)
    }

    @Test
    fun encrypt_throwsUnavailableWhenErrorLasts() {
        aead.failures = 2

        assertFailure { encrypt() }.isInstanceOf(KeystoreUnavailableException::class)
    }

    @Test
    fun decrypt_retriesOneError() {
        val encrypted = encrypt()
        aead.failures = 1

        assertThat(String(retry.decrypt(encrypted, ASSOCIATED_DATA))).isEqualTo(VALUE)
    }

    @Test
    fun decrypt_throwsUnavailableWhenErrorLasts() {
        val encrypted = encrypt()
        aead.failures = 2

        assertFailure { retry.decrypt(encrypted, ASSOCIATED_DATA) }
            .isInstanceOf(KeystoreUnavailableException::class)
            .cause().isSameInstanceAs(aead.error)
    }

    @Test
    fun decrypt_throwsUnavailableForUncheckedErrors() {
        val encrypted = encrypt()
        listOf(ProviderException(), NullPointerException(), IllegalStateException()).forEach { error ->
            aead.error = error
            aead.failures = 2

            assertFailure { retry.decrypt(encrypted, ASSOCIATED_DATA) }.isInstanceOf(KeystoreUnavailableException::class)
        }
    }

    @Test
    fun decrypt_passesOnWrongKeyWithoutRetry() {
        val encrypted = encrypt()
        aead.key = KeyGenerator.getInstance("AES").generateKey()
        aead.calls = 0

        assertFailure { retry.decrypt(encrypted, ASSOCIATED_DATA) }.isInstanceOf(BadPaddingException::class)
        assertThat(aead.calls).isEqualTo(1)
    }

    @Test
    fun decrypt_passesOnMissingKeyWithoutRetry() {
        val encrypted = encrypt()
        aead.key = null
        aead.calls = 0

        assertFailure { retry.decrypt(encrypted, ASSOCIATED_DATA) }.isInstanceOf(KeystoreKeyMissingException::class)
        assertThat(aead.calls).isEqualTo(1)
    }
}
