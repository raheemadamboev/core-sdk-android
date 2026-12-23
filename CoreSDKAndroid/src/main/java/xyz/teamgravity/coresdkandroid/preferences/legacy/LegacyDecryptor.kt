package xyz.teamgravity.coresdkandroid.preferences.legacy

import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.GeneralSecurityException

/**
 * Decrypts what releases before 1.0.49 encrypted.
 */
internal interface LegacyDecryptor {

    /**
     * Decrypts [encrypted] with the key of the old releases.
     *
     * @param iv
     * Initialization vector the value was encrypted with.
     * @param encrypted
     * Encrypted bytes, without the initialization vector.
     * @return The original bytes.
     * @throws KeystoreKeyMissingException
     * When the old key does not exist.
     * @throws GeneralSecurityException
     * When the bytes were not encrypted with the old key, or the key cannot be used right now.
     */
    fun decrypt(
        iv: ByteArray,
        encrypted: ByteArray
    ): ByteArray
}
