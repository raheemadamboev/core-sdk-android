package xyz.teamgravity.coresdkandroid.preferences.legacy

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.io.TempDir
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.PreferencesTestStores
import xyz.teamgravity.coresdkandroid.preferences.exception.KeystoreUnavailableException
import java.io.File
import java.io.IOException

class LegacyMigrationTest {

    private companion object {
        const val VALUE = "1, 2, 3, 4"
        const val NEW_VALUE = "5, 6, 7, 8"
        val PIN = stringPreferencesKey("pin")
        val TOKEN = stringPreferencesKey("token")
    }

    @JvmField
    @RegisterExtension
    val main: MainDispatcherExtension = MainDispatcherExtension()

    @TempDir
    lateinit var folder: File

    private val stores: PreferencesTestStores by lazy {
        PreferencesTestStores(
            dispatcher = UnconfinedTestDispatcherProvider(main.dispatcher.scheduler),
            folder = folder
        )
    }

    private suspend fun storeOldPin() {
        stores.store.edit { it[PIN] = stores.decryptor.encrypt(VALUE) }
    }

    private suspend fun readPin(): String? {
        return stores.encryptedStore.data.first()[PIN]
    }

    private suspend fun readOldPin(): String? {
        return stores.store.data.first()[PIN]
    }

    @Test
    fun migrate_movesValuesOnFirstRead() = runTest {
        storeOldPin()
        stores.store.edit { it[TOKEN] = stores.decryptor.encrypt("") }

        val preferences = stores.encryptedStore.data.first()

        assertThat(preferences).isEqualTo(preferencesOf(PIN to VALUE, TOKEN to ""))
        assertThat(stores.store.data.first()).isEqualTo(preferencesOf())
    }

    @Test
    fun migrate_keepsValueAfterRestart() = runTest {
        storeOldPin()
        readPin()
        stores.restart()

        assertThat(readPin()).isEqualTo(VALUE)
    }

    @Test
    fun migrate_keepsNewValueWhenFirstAccessIsWrite() = runTest {
        storeOldPin()

        stores.encryptedStore.edit { it[PIN] = NEW_VALUE }
        stores.restart()

        assertThat(readPin()).isEqualTo(NEW_VALUE)
        assertThat(readOldPin()).isNull()
    }

    @Test
    fun migrate_leavesPlainValues() = runTest {
        val plain = preferencesOf(
            stringPreferencesKey("string") to "User",
            stringPreferencesKey("empty") to "",
            stringPreferencesKey("base64") to "AAAAEA==",
            stringPreferencesKey("other-key") to FakeLegacyDecryptor().encrypt("Encrypted by someone else"),
            intPreferencesKey("int") to 7,
            longPreferencesKey("long") to Long.MAX_VALUE,
            booleanPreferencesKey("boolean") to true
        )
        stores.store.updateData { plain }
        storeOldPin()

        assertThat(stores.encryptedStore.data.first()).isEqualTo(preferencesOf(PIN to VALUE))
        assertThat(stores.store.data.first()).isEqualTo(plain)
    }

    @Test
    fun migrate_finishesWhenOldCopyWasNotDeleted() = runTest {
        storeOldPin()
        stores.store.writeError = IOException("Disk error.")
        assertFailure { readPin() }.isInstanceOf(IOException::class)
        assertThat(stores.encryptedFile.length() > 0).isEqualTo(true)
        stores.restart()

        assertThat(readOldPin()).isNotNull()
        assertThat(readPin()).isEqualTo(VALUE)
        assertThat(readOldPin()).isNull()
    }

    @Test
    fun migrate_prefersNewValueWhenBothExist() = runTest {
        stores.encryptedStore.edit { it[PIN] = NEW_VALUE }
        stores.restart()
        storeOldPin()

        assertThat(readPin()).isEqualTo(NEW_VALUE)
        assertThat(readOldPin()).isNull()
    }

    @Test
    fun migrate_triesAgainWhenOldKeyIsUnavailable() = runTest {
        storeOldPin()
        stores.decryptor.failures = 2

        assertFailure { readPin() }.isInstanceOf(KeystoreUnavailableException::class)
        assertThat(readOldPin()).isNotNull()
        assertThat(readPin()).isEqualTo(VALUE)
    }

    @Test
    fun migrate_refusesWritesWhileOldKeyIsUnavailable() = runTest {
        storeOldPin()
        stores.decryptor.failures = 2

        assertFailure { stores.encryptedStore.edit { it.remove(PIN) } }.isInstanceOf(KeystoreUnavailableException::class)
        assertThat(readPin()).isEqualTo(VALUE)
    }

    @Test
    fun migrate_keepsOldCopyWhenNewFileCannotBeWritten() = runTest {
        storeOldPin()
        stores.aead.failures = 2

        assertFailure { readPin() }.isInstanceOf(IOException::class)
        assertThat(readOldPin()).isNotNull()
        assertThat(readPin()).isEqualTo(VALUE)
    }

    @Test
    fun migrate_leavesValueWhenOldKeyIsMissing() = runTest {
        storeOldPin()
        stores.decryptor.key = null

        assertThat(readPin()).isNull()
        assertThat(readOldPin()).isNotNull()

        stores.encryptedStore.edit { it[PIN] = NEW_VALUE }
        stores.restart()
        assertThat(readPin()).isEqualTo(NEW_VALUE)
    }

    @Test
    fun migrate_doesNotBringBackRemovedValue() = runTest {
        storeOldPin()
        readPin()

        stores.encryptedStore.edit { it.remove(PIN) }
        stores.restart()

        assertThat(readPin()).isNull()
    }
}
