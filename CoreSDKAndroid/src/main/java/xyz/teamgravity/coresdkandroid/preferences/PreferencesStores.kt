package xyz.teamgravity.coresdkandroid.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.SupervisorJob
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.aead.KeystoreAead
import xyz.teamgravity.coresdkandroid.preferences.legacy.LegacyDecryptorImp

/**
 * Holds the two DataStores behind [PreferencesImp].
 *
 * @property plain
 * Values of plain keys.
 * @property encrypted
 * Values of encrypted keys.
 */
internal class PreferencesStores(
    val plain: DataStore<DataStorePreferences>,
    val encrypted: DataStore<DataStorePreferences>
) {

    companion object {

        private const val PLAIN_NAME = "CoreSDKAndroid_Preferences"
        private const val ENCRYPTED_NAME = "CoreSDKAndroid_EncryptedPreferences"

        /**
         * Creates both DataStores on files in the app's own storage. A process can have only one pair at a time, because
         * DataStore does not allow two instances on the same file.
         *
         * @param dispatcher
         * Dispatchers for DataStore work.
         * @param context
         * Context that owns the files.
         * @return DataStores that open their files on the first read or write.
         */
        fun create(
            dispatcher: DispatcherProvider,
            context: Context
        ): PreferencesStores {
            val application = context.applicationContext
            val plain = PreferencesStoreFactory.createStore(
                context = dispatcher.io + SupervisorJob(),
                file = { application.preferencesDataStoreFile(PLAIN_NAME) }
            )
            val encrypted = PreferencesStoreFactory.createEncryptedStore(
                store = plain,
                aead = KeystoreAead(),
                associatedData = ENCRYPTED_NAME.toByteArray(),
                decryptor = LegacyDecryptorImp(),
                context = dispatcher.io + SupervisorJob(),
                file = { application.preferencesDataStoreFile(ENCRYPTED_NAME) }
            )
            return PreferencesStores(
                plain = plain,
                encrypted = encrypted
            )
        }
    }
}
