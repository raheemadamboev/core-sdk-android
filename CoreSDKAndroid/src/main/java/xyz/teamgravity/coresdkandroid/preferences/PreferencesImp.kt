package xyz.teamgravity.coresdkandroid.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences.Key
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreUnavailableException
import java.io.IOException

/**
 * Keeps the values in two Jetpack DataStore files, and encrypts the one for encrypted keys as a whole with a key from
 * the Android Keystore. A process can have only one instance, because DataStore does not allow two on the same file.
 * The first use of an encrypted key moves the values that releases before 1.0.49 encrypted, all of them as Strings.
 */
class PreferencesImp internal constructor(
    private val dispatcher: DispatcherProvider,
    private val stores: PreferencesStores
) : Preferences {

    /**
     * Keeps both files in the app's own storage.
     */
    constructor(
        dispatcher: DispatcherProvider,
        context: Context
    ) : this(
        dispatcher = dispatcher,
        stores = PreferencesStores.create(
            dispatcher = dispatcher,
            context = context
        )
    )

    private fun isKeystoreUnavailable(t: Throwable): Boolean {
        if (t is KeystoreUnavailableException) return true
        // DataStore wraps the error when a read or write fails, and only suppresses it when replacing a corrupt file fails.
        return (listOfNotNull(t.cause) + t.suppressed).any { isKeystoreUnavailable(it) }
    }

    private suspend fun <T : Any> upsertImp(
        key: Key<T>,
        value: T?,
        encrypted: Boolean
    ) {
        withContext(dispatcher.io) {
            try {
                getStore(encrypted).edit { preferences ->
                    if (value == null) {
                        preferences.remove(key)
                    } else {
                        preferences[key] = value
                    }
                }
            } catch (e: IOException) {
                if (!isKeystoreUnavailable(e)) throw e
                Timber.e(e, "upsertImp(): the Android Keystore is unavailable! Aborted the operation.")
            }
        }
    }

    private fun <T : Any> getImp(
        key: Key<T>,
        default: T?,
        encrypted: Boolean
    ): Flow<T?> {
        return getStore(encrypted).data
            .catch { emit(handleIOException(it)) }
            .map { it[key] ?: default }
            .flowOn(dispatcher.io)
    }

    private fun getStore(encrypted: Boolean): DataStore<DataStorePreferences> {
        return if (encrypted) stores.encrypted else stores.plain
    }

    private fun handleIOException(t: Throwable): DataStorePreferences {
        return if (t is IOException) emptyPreferences() else throw t
    }

    ///////////////////////////////////////////////////////////////////////////
    // Upsert
    ///////////////////////////////////////////////////////////////////////////

    override suspend fun upsertString(
        key: PreferencesKey,
        value: String?
    ) {
        upsertImp(
            key = stringPreferencesKey(key.key),
            value = value,
            encrypted = key.encrypted
        )
    }

    override suspend fun upsertInt(
        key: PreferencesKey,
        value: Int?
    ) {
        upsertImp(
            key = intPreferencesKey(key.key),
            value = value,
            encrypted = key.encrypted
        )
    }

    override suspend fun upsertLong(
        key: PreferencesKey,
        value: Long?
    ) {
        upsertImp(
            key = longPreferencesKey(key.key),
            value = value,
            encrypted = key.encrypted
        )
    }

    override suspend fun upsertBoolean(
        key: PreferencesKey,
        value: Boolean?
    ) {
        upsertImp(
            key = booleanPreferencesKey(key.key),
            value = value,
            encrypted = key.encrypted
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Get
    ///////////////////////////////////////////////////////////////////////////

    override fun getString(
        key: PreferencesKey,
        default: String?
    ): Flow<String?> {
        return getImp(
            key = stringPreferencesKey(key.key),
            default = default,
            encrypted = key.encrypted
        )
    }

    override fun getInt(
        key: PreferencesKey,
        default: Int?
    ): Flow<Int?> {
        return getImp(
            key = intPreferencesKey(key.key),
            default = default,
            encrypted = key.encrypted
        )
    }

    override fun getLong(
        key: PreferencesKey,
        default: Long?
    ): Flow<Long?> {
        return getImp(
            key = longPreferencesKey(key.key),
            default = default,
            encrypted = key.encrypted
        )
    }

    override fun getBoolean(
        key: PreferencesKey,
        default: Boolean?
    ): Flow<Boolean?> {
        return getImp(
            key = booleanPreferencesKey(key.key),
            default = default,
            encrypted = key.encrypted
        )
    }
}