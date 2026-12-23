package xyz.teamgravity.coresdkandroid.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import assertk.all
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotInstanceOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.io.TempDir
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreKeyMissingException
import java.io.File
import java.io.IOException
import javax.crypto.KeyGenerator

class PreferencesStoreFactoryTest {

    private companion object {
        const val VALUE = "1, 2, 3, 4"
        val PIN = stringPreferencesKey("pin")
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    @TempDir
    lateinit var folder: File

    private val dispatcher: DispatcherProvider = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler)
    private val stores: PreferencesTestStores by lazy {
        PreferencesTestStores(
            dispatcher = dispatcher,
            folder = folder
        )
    }

    @Test
    fun createStore_readsFileOfOldReleases() = runTest {
        val preferences = preferencesOf(
            stringPreferencesKey("string") to "User",
            intPreferencesKey("int") to 7,
            longPreferencesKey("long") to Long.MAX_VALUE,
            booleanPreferencesKey("boolean") to true
        )
        val job: Job = SupervisorJob()
        PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatcher.io + job)) { stores.file }.updateData { preferences }
        job.cancelAndJoin()
        val bytes = stores.file.readBytes()

        assertThat(stores.store.data.first()).isEqualTo(preferences)
        assertThat(stores.file.readBytes()).isEqualTo(bytes)
    }

    @Test
    fun createEncryptedStore_hidesKeysAndValues() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }

        val content = stores.encryptedFile.readText(Charsets.ISO_8859_1)
        assertThat(content).doesNotContain(PIN.name)
        assertThat(content).doesNotContain(VALUE)
    }

    @Test
    fun createEncryptedStore_readsValueAfterRestart() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()

        assertThat(stores.encryptedStore.data.first()[PIN]).isEqualTo(VALUE)
    }

    @Test
    fun createEncryptedStore_keepsFileWhenKeystoreIsUnavailable() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()
        val bytes = stores.encryptedFile.readBytes()
        stores.aead.failures = 2

        assertFailure { stores.encryptedStore.data.first() }.all {
            isInstanceOf(IOException::class)
            isNotInstanceOf(CorruptionException::class)
        }
        assertThat(stores.encryptedFile.readBytes()).isEqualTo(bytes)
        assertThat(stores.encryptedStore.data.first()[PIN]).isEqualTo(VALUE)
    }

    @Test
    fun createEncryptedStore_startsEmptyWhenKeyIsMissing() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()
        stores.aead.key = null

        assertThat(stores.encryptedStore.data.first()).isEqualTo(emptyPreferences())
        stores.encryptedStore.edit { it[PIN] = "5, 6, 7, 8" }
        stores.restart()
        assertThat(stores.encryptedStore.data.first()[PIN]).isEqualTo("5, 6, 7, 8")
    }

    @Test
    fun createEncryptedStore_startsEmptyWhenKeyIsDifferent() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()
        stores.aead.key = KeyGenerator.getInstance("AES").generateKey()

        assertThat(stores.encryptedStore.data.first()).isEqualTo(emptyPreferences())
    }

    @Test
    fun createEncryptedStore_startsEmptyWhenFileWasChanged() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()
        val bytes = stores.encryptedFile.readBytes()
        bytes[bytes.lastIndex] = (bytes.last() + 1).toByte()
        stores.encryptedFile.writeBytes(bytes)

        assertThat(stores.encryptedStore.data.first()).isEqualTo(emptyPreferences())
    }

    @Test
    fun createEncryptedStore_keepsFileWhenKeyLooksMissingAndNoneCanBeCreated() = runTest {
        stores.encryptedStore.edit { it[PIN] = VALUE }
        stores.restart()
        val bytes = stores.encryptedFile.readBytes()
        stores.aead.error = KeystoreKeyMissingException()
        stores.aead.failures = Int.MAX_VALUE

        assertFailure { stores.encryptedStore.data.first() }.isInstanceOf(IOException::class)
        assertThat(stores.encryptedFile.readBytes()).isEqualTo(bytes)
        stores.aead.failures = 0
        assertThat(stores.encryptedStore.data.first()[PIN]).isEqualTo(VALUE)
    }
}
