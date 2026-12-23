package xyz.teamgravity.coresdkandroid.preferences.aead

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.InvalidKeyException

/**
 * Encrypts with an AES-256-GCM key that never leaves the Android Keystore. The first encryption creates the key.
 */
internal class KeystoreAead : Aead {

    private companion object {
        const val ALIAS = "xyz.teamgravity.coresdkandroid.preferences"
    }

    private fun getAead(): Aead? {
        return try {
            AndroidKeystore.getAead(ALIAS)
        } catch (_: InvalidKeyException) {
            // Means that the key does not exist. AndroidKeystore.hasKey() is no replacement: from Android 12 it also
            // returns false when the Keystore fails for a moment, and creating a key overwrites the existing one.
            null
        }
    }

    private fun createAead(): Aead {
        AndroidKeystore.generateNewAes256GcmKey(ALIAS)
        return AndroidKeystore.getAead(ALIAS)
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        val aead = getAead() ?: createAead()
        return aead.encrypt(plaintext, associatedData)
    }

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        val aead = getAead() ?: throw KeystoreKeyMissingException()
        return aead.decrypt(ciphertext, associatedData)
    }
}
