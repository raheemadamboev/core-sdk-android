package xyz.teamgravity.coresdkandroid.preferences.legacy

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator

class LegacyDecryptorImpTest {

    private companion object {
        const val ALIAS = "secret"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_CBC}/${KeyProperties.ENCRYPTION_PADDING_PKCS7}"
        const val VALUE = "Pin 7350"
        const val BLOCK_SIZE = 16
    }

    private val keystore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    private val decryptor: LegacyDecryptorImp = LegacyDecryptorImp()

    @BeforeEach
    fun startWithoutKey() {
        keystore.deleteEntry(ALIAS)
    }

    @AfterEach
    fun deleteKey() {
        keystore.deleteEntry(ALIAS)
    }

    // Creates the key and encrypts the value the way releases before 1.0.49 did.
    private fun encryptLikeOldRelease(): Cipher {
        val key = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setUserAuthenticationRequired(false)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
        }.generateKey()
        return Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
    }

    @Test
    fun decrypt_readsValueOfOldRelease() {
        val cipher = encryptLikeOldRelease()
        val encrypted = cipher.doFinal(VALUE.toByteArray())

        val plaintext = decryptor.decrypt(
            iv = cipher.iv,
            encrypted = encrypted
        )

        assertThat(String(plaintext)).isEqualTo(VALUE)
    }

    @Test
    fun decrypt_throwsWithoutKeyAndCreatesNone() {
        assertFailure {
            decryptor.decrypt(
                iv = ByteArray(BLOCK_SIZE),
                encrypted = ByteArray(BLOCK_SIZE)
            )
        }.isInstanceOf<KeystoreKeyMissingException>()
        assertThat(keystore.containsAlias(ALIAS)).isFalse()
    }
}
