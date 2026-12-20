package xyz.teamgravity.coresdkandroid.preferences.legacy

import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import kotlin.io.encoding.Base64

class FakeLegacyDecryptor : LegacyDecryptor {

    private companion object {
        // The JVM's name for the padding that Android calls PKCS7.
        const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    }

    var key: SecretKey? = KeyGenerator.getInstance("AES").generateKey()
    var failures: Int = 0

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun decrypt(
        iv: ByteArray,
        encrypted: ByteArray
    ): ByteArray {
        if (failures > 0) {
            failures--
            throw GeneralSecurityException("Keystore is busy.")
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key ?: throw KeystoreKeyMissingException(), IvParameterSpec(iv))
        return cipher.doFinal(encrypted)
    }

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(value.toByteArray())
        return Base64.encode(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(cipher.iv.size).array() + cipher.iv + encrypted)
    }
}
