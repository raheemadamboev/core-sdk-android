package xyz.teamgravity.coresdkandroid.preferences.aead

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotEqualTo
import assertk.assertions.isTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.KeyStore
import javax.crypto.AEADBadTagException

class KeystoreAeadTest {

    private companion object {
        const val ALIAS = "xyz.teamgravity.coresdkandroid.preferences"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val VALUE = "Pin 7350"
        const val ASSOCIATED_DATA = "CoreSDKAndroid_EncryptedPreferences"
        const val OTHER_ASSOCIATED_DATA = "CoreSDKAndroid_Preferences"
    }

    private val keystore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    private val aead: KeystoreAead = KeystoreAead()

    @BeforeEach
    fun startWithoutKey() {
        keystore.deleteEntry(ALIAS)
    }

    @AfterEach
    fun deleteKey() {
        keystore.deleteEntry(ALIAS)
    }

    private fun encrypt(): ByteArray {
        return aead.encrypt(VALUE.toByteArray(), ASSOCIATED_DATA.toByteArray())
    }

    @Test
    fun encrypt_createsKeyOnFirstUse() {
        assertThat(keystore.containsAlias(ALIAS)).isFalse()

        encrypt()

        assertThat(keystore.containsAlias(ALIAS)).isTrue()
    }

    @Test
    fun decrypt_returnsEncryptedValue() {
        val ciphertext = encrypt()

        val plaintext = aead.decrypt(ciphertext, ASSOCIATED_DATA.toByteArray())

        assertThat(ciphertext.toString(Charsets.ISO_8859_1)).isNotEqualTo(VALUE)
        assertThat(String(plaintext)).isEqualTo(VALUE)
    }

    @Test
    fun decrypt_failsForOtherAssociatedData() {
        val ciphertext = encrypt()

        assertFailure { aead.decrypt(ciphertext, OTHER_ASSOCIATED_DATA.toByteArray()) }.isInstanceOf<AEADBadTagException>()
    }

    @Test
    fun decrypt_throwsWithoutKeyAndCreatesNone() {
        val ciphertext = encrypt()
        keystore.deleteEntry(ALIAS)

        assertFailure { aead.decrypt(ciphertext, ASSOCIATED_DATA.toByteArray()) }.isInstanceOf<KeystoreKeyMissingException>()
        assertThat(keystore.containsAlias(ALIAS)).isFalse()
    }
}
