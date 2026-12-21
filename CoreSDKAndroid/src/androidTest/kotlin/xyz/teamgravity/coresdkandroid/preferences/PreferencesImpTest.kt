package xyz.teamgravity.coresdkandroid.preferences

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.AndroidDispatcherProvider
import java.io.File
import java.security.KeyStore

class PreferencesImpTest {

    private companion object {
        const val ALIAS = "xyz.teamgravity.coresdkandroid.preferences"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val PLAIN_FILE = "datastore/CoreSDKAndroid_Preferences.preferences_pb"
        const val ENCRYPTED_FILE = "datastore/CoreSDKAndroid_EncryptedPreferences.preferences_pb"
        const val SECRET = "Pin 7350"

        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

        // DataStore allows one active instance per file in a process, so every test shares this one, with the
        // dispatchers that apps use.
        val preferences: PreferencesImp by lazy {
            PreferencesImp(
                dispatcher = AndroidDispatcherProvider(),
                context = context
            )
        }

        @JvmStatic
        @AfterAll
        fun deleteKey() {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(ALIAS)
        }
    }

    @Test
    fun upserts_storeEveryTypeUnderPlainAndEncryptedKeys() = runTest {
        listOf(false, true).forEach { encrypted ->
            val string = TestKey(
                key = "string-$encrypted",
                encrypted = encrypted
            )
            val int = TestKey(
                key = "int-$encrypted",
                encrypted = encrypted
            )
            val long = TestKey(
                key = "long-$encrypted",
                encrypted = encrypted
            )
            val boolean = TestKey(
                key = "boolean-$encrypted",
                encrypted = encrypted
            )

            preferences.upsertString(string, "User")
            preferences.upsertInt(int, -7)
            preferences.upsertLong(long, Long.MAX_VALUE)
            preferences.upsertBoolean(boolean, false)

            assertThat(preferences.getString(string).first()).isEqualTo("User")
            assertThat(preferences.getInt(int).first()).isEqualTo(-7)
            assertThat(preferences.getLong(long).first()).isEqualTo(Long.MAX_VALUE)
            assertThat(preferences.getBoolean(boolean).first()).isEqualTo(false)
        }
    }

    @Test
    fun upserts_writeTheirFilesInDataStoreFolder() = runTest {
        preferences.upsertString(
            TestKey(
                key = "plain-file",
                encrypted = false
            ),
            "Plain"
        )
        preferences.upsertString(
            TestKey(
                key = "encrypted-file",
                encrypted = true
            ),
            SECRET
        )

        val plain = File(context.filesDir, PLAIN_FILE)
        val encrypted = File(context.filesDir, ENCRYPTED_FILE)
        assertThat(plain.isFile).isTrue()
        assertThat(encrypted.isFile).isTrue()
        assertThat(encrypted.readBytes().toString(Charsets.ISO_8859_1)).doesNotContain(SECRET)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private class TestKey(
        override val key: String,
        override val encrypted: Boolean
    ) : PreferencesKey {

        override val default: Any? = null
    }
}
