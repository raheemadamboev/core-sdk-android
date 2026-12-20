package xyz.teamgravity.coresdkandroid.preferences.aead

import com.google.crypto.tink.Aead
import xyz.teamgravity.coresdkandroid.preferences.KeystoreUtil
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreUnavailableException

/**
 * Keeps temporary Keystore errors of [aead] from looking like corrupt data. Such an error is retried once and then
 * thrown as [KeystoreUnavailableException]. Data that can never be decrypted still fails with a
 * GeneralSecurityException.
 *
 * @property aead
 * Encryption that uses a key from the Android Keystore.
 */
internal class RetryAead(
    private val aead: Aead
) : Aead {

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        return KeystoreUtil.retry { aead.encrypt(plaintext, associatedData) }
    }

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        return KeystoreUtil.retry { aead.decrypt(ciphertext, associatedData) }
    }
}
