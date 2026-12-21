package xyz.teamgravity.coresdkandroid.review

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import xyz.teamgravity.coresdkandroid.preferences.Preferences
import xyz.teamgravity.coresdkandroid.preferences.PreferencesKey

class FakePreferences : Preferences {

    val values: MutableStateFlow<Map<String, Any>> = MutableStateFlow(emptyMap())

    private fun upsert(
        key: PreferencesKey,
        value: Any?
    ) {
        values.update { map -> if (value == null) map - key.key else map + (key.key to value) }
    }

    private inline fun <reified T> get(
        key: PreferencesKey,
        default: T?
    ): Flow<T?> {
        return values.map { map -> map[key.key] as? T ?: default }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Upsert
    ///////////////////////////////////////////////////////////////////////////

    override suspend fun upsertString(
        key: PreferencesKey,
        value: String?
    ) {
        upsert(
            key = key,
            value = value
        )
    }

    override suspend fun upsertInt(
        key: PreferencesKey,
        value: Int?
    ) {
        upsert(
            key = key,
            value = value
        )
    }

    override suspend fun upsertLong(
        key: PreferencesKey,
        value: Long?
    ) {
        upsert(
            key = key,
            value = value
        )
    }

    override suspend fun upsertBoolean(
        key: PreferencesKey,
        value: Boolean?
    ) {
        upsert(
            key = key,
            value = value
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Get
    ///////////////////////////////////////////////////////////////////////////

    override fun getString(
        key: PreferencesKey,
        default: String?
    ): Flow<String?> {
        return get(
            key = key,
            default = default
        )
    }

    override fun getInt(
        key: PreferencesKey,
        default: Int?
    ): Flow<Int?> {
        return get(
            key = key,
            default = default
        )
    }

    override fun getLong(
        key: PreferencesKey,
        default: Long?
    ): Flow<Long?> {
        return get(
            key = key,
            default = default
        )
    }

    override fun getBoolean(
        key: PreferencesKey,
        default: Boolean?
    ): Flow<Boolean?> {
        return get(
            key = key,
            default = default
        )
    }
}
