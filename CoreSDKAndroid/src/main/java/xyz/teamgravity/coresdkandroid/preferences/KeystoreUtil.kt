package xyz.teamgravity.coresdkandroid.preferences

import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreUnavailableException
import javax.crypto.BadPaddingException

/**
 * Tells errors that will never go away from errors that may be gone on the next attempt.
 */
internal object KeystoreUtil {

    private const val ATTEMPTS = 2
    private const val DELAY_MILLIS = 100L

    /**
     * Runs [call] and repeats it once, 100 milliseconds later, when it fails with an error that may be temporary. Blocks
     * the thread while it waits.
     *
     * @param call
     * Work that uses a key from the Android Keystore.
     * @return Result of [call].
     * @throws BadPaddingException
     * When the data was changed or was encrypted with another key.
     * @throws KeystoreKeyMissingException
     * When the key does not exist.
     * @throws KeystoreUnavailableException
     * When every attempt failed with any other error.
     */
    fun <T> retry(call: () -> T): T {
        var error: Exception? = null
        repeat(ATTEMPTS) { attempt ->
            if (attempt > 0) Thread.sleep(DELAY_MILLIS)
            try {
                return call()
            } catch (e: BadPaddingException) {
                throw e
            } catch (e: KeystoreKeyMissingException) {
                throw e
            } catch (e: Exception) {
                error = e
            }
        }
        throw KeystoreUnavailableException(error)
    }
}
