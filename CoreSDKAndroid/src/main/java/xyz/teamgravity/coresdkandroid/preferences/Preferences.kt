package xyz.teamgravity.coresdkandroid.preferences

import kotlinx.coroutines.flow.Flow
import java.io.IOException

/**
 * Keeps typed values under keys, with optional encryption per key.
 */
interface Preferences {

    ///////////////////////////////////////////////////////////////////////////
    // Upsert
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Stores a String under [key], encrypted when the key says so. A write to an encrypted key changes nothing while
     * the encryption is unavailable.
     *
     * @param key
     * Key to write.
     * @param value
     * String to store, or null to remove the key.
     * @throws IOException
     * When the write fails for another reason, such as a full disk.
     */
    suspend fun upsertString(
        key: PreferencesKey,
        value: String?
    )

    /**
     * Stores an Int under [key], encrypted when the key says so. A write to an encrypted key changes nothing while the
     * encryption is unavailable.
     *
     * @param key
     * Key to write.
     * @param value
     * Int to store, or null to remove the key.
     * @throws IOException
     * When the write fails for another reason, such as a full disk.
     */
    suspend fun upsertInt(
        key: PreferencesKey,
        value: Int?
    )

    /**
     * Stores a Long under [key], encrypted when the key says so. A write to an encrypted key changes nothing while the
     * encryption is unavailable.
     *
     * @param key
     * Key to write.
     * @param value
     * Long to store, or null to remove the key.
     * @throws IOException
     * When the write fails for another reason, such as a full disk.
     */
    suspend fun upsertLong(
        key: PreferencesKey,
        value: Long?
    )

    /**
     * Stores a Boolean under [key], encrypted when the key says so. A write to an encrypted key changes nothing while
     * the encryption is unavailable.
     *
     * @param key
     * Key to write.
     * @param value
     * Boolean to store, or null to remove the key.
     * @throws IOException
     * When the write fails for another reason, such as a full disk.
     */
    suspend fun upsertBoolean(
        key: PreferencesKey,
        value: Boolean?
    )

    ///////////////////////////////////////////////////////////////////////////
    // Get
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Observes the String stored under [key]. The flow can repeat a value when another key changes, and it ends after a
     * failed read.
     *
     * @param key
     * Key to read.
     * @param default
     * Value to emit when nothing is stored or a read fails. The default of [key] by default.
     * @return Flow that emits the current value and every change of it.
     */
    fun getString(
        key: PreferencesKey,
        default: String? = key.default as? String
    ): Flow<String?>

    /**
     * Observes the Int stored under [key]. The flow can repeat a value when another key changes, and it ends after a
     * failed read.
     *
     * @param key
     * Key to read.
     * @param default
     * Value to emit when nothing is stored or a read fails. The default of [key] by default.
     * @return Flow that emits the current value and every change of it.
     */
    fun getInt(
        key: PreferencesKey,
        default: Int? = key.default as? Int
    ): Flow<Int?>

    /**
     * Observes the Long stored under [key]. The flow can repeat a value when another key changes, and it ends after a
     * failed read.
     *
     * @param key
     * Key to read.
     * @param default
     * Value to emit when nothing is stored or a read fails. The default of [key] by default.
     * @return Flow that emits the current value and every change of it.
     */
    fun getLong(
        key: PreferencesKey,
        default: Long? = key.default as? Long
    ): Flow<Long?>

    /**
     * Observes the Boolean stored under [key]. The flow can repeat a value when another key changes, and it ends after
     * a failed read.
     *
     * @param key
     * Key to read.
     * @param default
     * Value to emit when nothing is stored or a read fails. The default of [key] by default.
     * @return Flow that emits the current value and every change of it.
     */
    fun getBoolean(
        key: PreferencesKey,
        default: Boolean? = key.default as? Boolean
    ): Flow<Boolean?>
}
