package xyz.teamgravity.coresdkandroid.preferences.legacy

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences.Key
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.preferences.DataStorePreferences
import xyz.teamgravity.coresdkandroid.preferences.KeystoreUtil
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import kotlin.io.encoding.Base64

/**
 * Moves the values that releases before 1.0.49 encrypted from [store] into the encrypted DataStore. Those releases kept
 * them among the plain values, as Base64 of the IV size, the IV and the encrypted bytes. They did not record the type, so
 * every value is moved as a String.
 *
 * A value that can never be decrypted stays in [store]. When the old key is only unavailable, nothing moves and the
 * next access tries again.
 *
 * @property store
 * DataStore with the plain values and the old encrypted ones.
 * @property decryptor
 * Decrypts the old values.
 */
internal class LegacyMigration(
    private val store: DataStore<DataStorePreferences>,
    private val decryptor: LegacyDecryptor
) : DataMigration<DataStorePreferences> {

    private companion object {
        const val IV_SIZE = 16
        const val BLOCK_SIZE = 16
        const val HEADER_SIZE = Int.SIZE_BYTES + IV_SIZE
    }

    private var moved: Set<Key<String>> = emptySet()

    override suspend fun shouldMigrate(currentData: DataStorePreferences): Boolean {
        return getPayloads().isNotEmpty()
    }

    override suspend fun migrate(currentData: DataStorePreferences): DataStorePreferences {
        val preferences = currentData.toMutablePreferences()
        val keys = mutableSetOf<Key<String>>()
        getPayloads().forEach { [key, payload] ->
            if (key !in preferences) {
                preferences[key] = decrypt(payload) ?: return@forEach
            }
            keys += key
        }
        moved = keys
        return preferences.toPreferences()
    }

    override suspend fun cleanUp() {
        store.edit { preferences ->
            moved.forEach { preferences.remove(it) }
        }
    }

    private suspend fun getPayloads(): Map<Key<String>, Payload> {
        return buildMap {
            store.data.first().asMap().forEach { (key, value) ->
                val payload = (value as? String)?.let { parse(it) } ?: return@forEach
                put(stringPreferencesKey(key.name), payload)
            }
        }
    }

    private fun parse(value: String): Payload? {
        val bytes = try {
            Base64.decode(value)
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (bytes.size < HEADER_SIZE + BLOCK_SIZE) return null
        if (ByteBuffer.wrap(bytes).getInt() != IV_SIZE) return null
        if ((bytes.size - HEADER_SIZE) % BLOCK_SIZE != 0) return null
        return Payload(
            iv = bytes.copyOfRange(Int.SIZE_BYTES, HEADER_SIZE),
            encrypted = bytes.copyOfRange(HEADER_SIZE, bytes.size)
        )
    }

    private fun decrypt(payload: Payload): String? {
        return try {
            String(KeystoreUtil.retry { decryptor.decrypt(iv = payload.iv, encrypted = payload.encrypted) })
        } catch (e: GeneralSecurityException) {
            Timber.e(e, "decrypt(): an old value can never be decrypted! Left it where it is.")
            null
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private class Payload(
        val iv: ByteArray,
        val encrypted: ByteArray
    )
}
