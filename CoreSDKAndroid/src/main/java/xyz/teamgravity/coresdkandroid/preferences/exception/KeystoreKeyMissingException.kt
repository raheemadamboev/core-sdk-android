package xyz.teamgravity.coresdkandroid.preferences.exception

import java.security.GeneralSecurityException

/**
 * Reports that a key does not exist in the Android Keystore, so nothing encrypted with it can be read again.
 */
internal class KeystoreKeyMissingException : GeneralSecurityException("The key does not exist in the Android Keystore.")
