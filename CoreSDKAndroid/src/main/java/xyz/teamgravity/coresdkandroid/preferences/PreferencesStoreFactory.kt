package xyz.teamgravity.coresdkandroid.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.FileStorage
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferencesFileSerializer
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.preferences.aead.RetryAead
import xyz.teamgravity.coresdkandroid.preferences.legacy.LegacyDecryptor
import xyz.teamgravity.coresdkandroid.preferences.legacy.LegacyMigration
import java.io.File
import kotlin.coroutines.CoroutineContext

/**
 * Creates the two DataStores behind [PreferencesImp].
 */
internal object PreferencesStoreFactory {

    /**
     * Creates the DataStore for the values of plain keys.
     *
     * @param context
     * Context for reading and writing the file. Its job keeps the DataStore alive.
     * @param file
     * Returns the file to use. Called on the first read or write.
     * @return DataStore that keeps its values as they are.
     */
    fun createStore(
        context: CoroutineContext,
        file: () -> File
    ): DataStore<DataStorePreferences> {
        return DataStore.Builder(
            storage = FileStorage(
                serializer = PreferencesFileSerializer,
                produceFile = file
            ),
            context = context
        ).build()
    }

    /**
     * Creates the DataStore for the values of encrypted keys. Its first read or write moves the values that old
     * releases encrypted. A file that can never be decrypted is replaced by an empty one.
     *
     * @param store
     * DataStore that may still hold values encrypted by old releases.
     * @param aead
     * Encrypts the file.
     * @param associatedData
     * Bytes that tie the encrypted data to this file. The file can be decrypted only with the same bytes.
     * @param decryptor
     * Decrypts the values of old releases.
     * @param context
     * Context for reading and writing the file. Its job keeps the DataStore alive.
     * @param file
     * Returns the file to use. Called on the first read or write.
     * @return DataStore whose file is encrypted as a whole.
     */
    fun createEncryptedStore(
        store: DataStore<DataStorePreferences>,
        aead: Aead,
        associatedData: ByteArray,
        decryptor: LegacyDecryptor,
        context: CoroutineContext,
        file: () -> File
    ): DataStore<DataStorePreferences> {
        return DataStore.Builder(
            storage = FileStorage(
                serializer = AeadSerializer(
                    aead = RetryAead(aead),
                    wrappedSerializer = PreferencesFileSerializer,
                    associatedData = associatedData
                ),
                produceFile = file
            ),
            context = context
        ).setCorruptionHandler(
            ReplaceFileCorruptionHandler { e ->
                Timber.e(e, "createEncryptedStore(): the encrypted values can never be decrypted! Started with an empty file.")
                return@ReplaceFileCorruptionHandler emptyPreferences()
            }
        ).addMigrations(
            listOf(
                LegacyMigration(
                    store = store,
                    decryptor = decryptor
                )
            )
        ).build()
    }
}
