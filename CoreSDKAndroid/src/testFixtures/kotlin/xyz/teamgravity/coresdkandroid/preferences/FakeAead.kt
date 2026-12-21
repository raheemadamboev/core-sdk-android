package xyz.teamgravity.coresdkandroid.preferences

import com.google.crypto.tink.Aead
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class FakeAead : Aead {

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }

    var key: SecretKey? = null
    var error: Exception = GeneralSecurityException("Keystore is busy.")
    var failures: Int = 0
    var encryptFailures: Int = 0
    var calls: Int = 0

    private fun onCall() {
        calls++
        if (failures == 0) return
        failures--
        throw error
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        onCall()
        if (encryptFailures > 0) {
            encryptFailures--
            throw error
        }
        val key = key ?: KeyGenerator.getInstance("AES").generateKey().also { key = it }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(associatedData)
        return cipher.iv + cipher.doFinal(plaintext)
    }

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?
    ): ByteArray {
        onCall()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key ?: throw KeystoreKeyMissingException(), GCMParameterSpec(TAG_BITS, ciphertext, 0, IV_SIZE))
        cipher.updateAAD(associatedData)
        return cipher.doFinal(ciphertext, IV_SIZE, ciphertext.size - IV_SIZE)
    }
}
