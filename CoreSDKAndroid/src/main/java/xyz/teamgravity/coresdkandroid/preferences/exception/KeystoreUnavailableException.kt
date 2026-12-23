package xyz.teamgravity.coresdkandroid.preferences.exception

import java.io.IOException

/**
 * Reports that the Android Keystore could not be used right now. Stored data is intact, and a later attempt may work.
 * DataStore keeps a file that fails to load with an IOException.
 *
 * @param cause
 * The last error from the Keystore.
 */
internal class KeystoreUnavailableException(
    cause: Throwable?
) : IOException("The Android Keystore is unavailable.", cause)
