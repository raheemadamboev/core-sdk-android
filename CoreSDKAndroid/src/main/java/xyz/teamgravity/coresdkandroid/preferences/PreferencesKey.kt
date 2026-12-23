package xyz.teamgravity.coresdkandroid.preferences

/**
 * Names a value in [Preferences] and says how it is stored. Reading the value as another type than it was stored with
 * throws a [ClassCastException].
 */
interface PreferencesKey {
    /**
     * Name that the value is stored under, unique in the app. A value stored under another name is not found.
     */
    val key: String
    /**
     * Value to use while nothing is stored, or null for none. A getter of another type uses null instead.
     */
    val default: Any?
    /**
     * True if the value is stored encrypted, false otherwise. A value stored with the other setting is not found.
     */
    val encrypted: Boolean
}