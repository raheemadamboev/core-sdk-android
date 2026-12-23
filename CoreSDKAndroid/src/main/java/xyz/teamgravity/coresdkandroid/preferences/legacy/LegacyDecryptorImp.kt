package xyz.teamgravity.coresdkandroid.preferences.legacy

import android.security.keystore.KeyProperties
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec

/**
 * Uses AES in CBC mode and PKCS7 padding with the key that old releases kept in the Android Keystore. It never creates
 * or deletes that key.
 */
internal class LegacyDecryptorImp : LegacyDecryptor {

    private companion object {
        const val TRANSFORMATION = "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_CBC}/${KeyProperties.ENCRYPTION_PADDING_PKCS7}"
        const val ALIAS = "secret"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun decrypt(
        iv: ByteArray,
        encrypted: ByteArray
    ): ByteArray {
        val keystore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val key = keystore.getKey(ALIAS, null) ?: throw KeystoreKeyMissingException()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        return cipher.doFinal(encrypted)
    }
}
