package xyz.teamgravity.coresdkandroid.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isSameInstanceAs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.io.TempDir
import timber.log.Timber
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.MainDispatcherExtension
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.UnconfinedTestDispatcherProvider
import java.io.File
import java.io.IOException

class PreferencesImpTest {

    private companion object {
        const val VALUE = "1, 2, 3, 4"
        const val NEW_VALUE = "5, 6, 7, 8"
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
    private val log: LogTree = LogTree()

    @BeforeEach
    fun plantLog() {
        Timber.plant(log)
    }

    @AfterEach
    fun uprootLog() {
        Timber.uproot(log)
    }

    private fun createPreferences(): PreferencesImp {
        return PreferencesImp(
            dispatcher = dispatcher,
            stores = PreferencesStores(
                plain = stores.store,
                encrypted = stores.encryptedStore
            )
        )
    }

    private suspend fun storePinAndRestart() {
        createPreferences().upsertString(
            key = Key.Pin,
            value = VALUE
        )
        stores.restart()
    }

    @Test
    fun getters_emitDefaultWhenNothingStored() = runTest {
        val preferences = createPreferences()
        listOf(false, true).forEach { encrypted ->
            assertThat(preferences.getString(TestKey("string", "Nobody", encrypted)).first()).isEqualTo("Nobody")
            assertThat(preferences.getInt(TestKey("int", 1, encrypted)).first()).isEqualTo(1)
            assertThat(preferences.getLong(TestKey("long", 2L, encrypted)).first()).isEqualTo(2L)
            assertThat(preferences.getBoolean(TestKey("boolean", true, encrypted)).first()).isEqualTo(true)
            assertThat(preferences.getString(TestKey("null", null, encrypted)).first()).isNull()
        }
    }

    @Test
    fun getters_emitStoredValuesAfterRestart() = runTest {
        listOf(false, true).forEach { encrypted ->
            val string = TestKey("string-$encrypted", null, encrypted)
            val int = TestKey("int-$encrypted", null, encrypted)
            val long = TestKey("long-$encrypted", null, encrypted)
            val boolean = TestKey("boolean-$encrypted", null, encrypted)
            createPreferences().apply {
                upsertString(string, "User")
                upsertInt(int, -7)
                upsertLong(long, Long.MAX_VALUE)
                upsertBoolean(boolean, false)
            }
            stores.restart()

            val preferences = createPreferences()
            assertThat(preferences.getString(string).first()).isEqualTo("User")
            assertThat(preferences.getInt(int).first()).isEqualTo(-7)
            assertThat(preferences.getLong(long).first()).isEqualTo(Long.MAX_VALUE)
            assertThat(preferences.getBoolean(boolean).first()).isEqualTo(false)
        }
    }

    @Test
    fun upserts_removeKeyWhenValueIsNull() = runTest {
        val preferences = createPreferences()
        listOf(false, true).forEach { encrypted ->
            val string = TestKey("string-$encrypted", null, encrypted)
            val int = TestKey("int-$encrypted", null, encrypted)
            val long = TestKey("long-$encrypted", null, encrypted)
            val boolean = TestKey("boolean-$encrypted", null, encrypted)
            preferences.apply {
                upsertString(string, "User")
                upsertInt(int, 7)
                upsertLong(long, 7L)
                upsertBoolean(boolean, true)
                upsertString(string, null)
                upsertInt(int, null)
                upsertLong(long, null)
                upsertBoolean(boolean, null)
            }
        }

        assertThat(stores.store.data.first().asMap()).hasSize(0)
        assertThat(stores.encryptedStore.data.first().asMap()).hasSize(0)
    }

    @Test
    fun getString_emitsEveryChangeOfEncryptedKey() = runTest {
        val preferences = createPreferences()

        preferences.getString(Key.Pin).test {
            assertThat(awaitItem()).isNull()
            preferences.upsertString(Key.Pin, VALUE)
            assertThat(awaitItem()).isEqualTo(VALUE)
            preferences.upsertString(Key.Pin, null)
            assertThat(awaitItem()).isNull()
        }
    }

    @Test
    fun upserts_storeValuesWithTheirType() = runTest {
        val preferences = createPreferences()
        listOf(false, true).forEach { encrypted ->
            preferences.upsertString(TestKey("string", null, encrypted), "User")
            preferences.upsertInt(TestKey("int", null, encrypted), 7)
            preferences.upsertLong(TestKey("long", null, encrypted), 7L)
            preferences.upsertBoolean(TestKey("boolean", null, encrypted), true)
        }

        val expected = preferencesOf(
            stringPreferencesKey("string") to "User",
            intPreferencesKey("int") to 7,
            longPreferencesKey("long") to 7L,
            booleanPreferencesKey("boolean") to true
        )
        assertThat(stores.store.data.first()).isEqualTo(expected)
        assertThat(stores.encryptedStore.data.first()).isEqualTo(expected)
    }

    @Test
    fun getString_emitsValueOfOldRelease() = runTest {
        stores.store.edit { it[stringPreferencesKey(Key.Pin.key)] = stores.decryptor.encrypt(VALUE) }

        assertThat(createPreferences().getString(Key.Pin).first()).isEqualTo(VALUE)
    }

    @Test
    fun plainKeys_neverUseEncryption() = runTest {
        val preferences = createPreferences()

        preferences.upsertString(Key.Name, "User")
        preferences.getString(Key.Name).first()

        assertThat(stores.aead.calls).isEqualTo(0)
        assertThat(stores.encryptedFile.exists()).isFalse()
    }

    @Test
    fun getString_emitsDefaultWhileKeystoreIsUnavailable() = runTest {
        storePinAndRestart()
        val preferences = createPreferences()
        stores.aead.failures = 2

        assertThat(preferences.getString(Key.Pin).first()).isNull()
        assertThat(preferences.getString(Key.Pin).first()).isEqualTo(VALUE)
    }

    @Test
    fun upsertString_keepsValueWhenReadFails() = runTest {
        storePinAndRestart()
        val preferences = createPreferences()
        stores.aead.failures = 2

        preferences.upsertString(Key.Pin, NEW_VALUE)

        assertThat(preferences.getString(Key.Pin).first()).isEqualTo(VALUE)
        assertRefusalLogged()
    }

    @Test
    fun upsertString_keepsValueWhenWriteFails() = runTest {
        val preferences = createPreferences()
        preferences.upsertString(Key.Pin, VALUE)
        stores.aead.failures = 2

        preferences.upsertString(Key.Pin, NEW_VALUE)

        assertThat(preferences.getString(Key.Pin).first()).isEqualTo(VALUE)
        assertRefusalLogged()
    }

    @Test
    fun upsertString_keepsValueWhenRemovalFails() = runTest {
        val preferences = createPreferences()
        preferences.upsertString(Key.Pin, VALUE)
        stores.aead.failures = 2

        preferences.upsertString(Key.Pin, null)

        assertThat(preferences.getString(Key.Pin).first()).isEqualTo(VALUE)
        assertRefusalLogged()
    }

    @Test
    fun upsertString_keepsValueWhenKeyLooksMissingAndNoneCanBeCreated() = runTest {
        storePinAndRestart()
        val preferences = createPreferences()
        val key = stores.aead.key
        stores.aead.key = null
        stores.aead.encryptFailures = 2

        preferences.upsertString(Key.Pin, NEW_VALUE)

        stores.aead.key = key
        assertThat(preferences.getString(Key.Pin).first()).isEqualTo(VALUE)
        assertRefusalLogged()
    }

    @Test
    fun upsertString_passesOnOtherErrors() = runTest {
        val error = IOException("Disk is full.")
        val preferences = PreferencesImp(
            dispatcher = dispatcher,
            stores = PreferencesStores(
                plain = stores.store,
                encrypted = FakeDataStore(stores.encryptedStore).apply { writeError = error }
            )
        )

        assertFailure { preferences.upsertString(Key.Pin, VALUE) }.isSameInstanceAs(error)
    }

    private fun assertRefusalLogged() {
        val messages = log.messages.joinToString("\n")
        assertThat(messages).contains("Aborted the operation.")
        assertThat(messages).doesNotContain(VALUE)
        assertThat(messages).doesNotContain(NEW_VALUE)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    private enum class Key(override val encrypted: Boolean) : PreferencesKey {
        Pin(true),
        Name(false);

        override val key: String = name
        override val default: Any? = null
    }

    private class TestKey(
        override val key: String,
        override val default: Any?,
        override val encrypted: Boolean
    ) : PreferencesKey

    private class LogTree : Timber.Tree() {

        val messages: MutableList<String> = mutableListOf()

        override fun log(
            priority: Int,
            tag: String?,
            message: String,
            t: Throwable?
        ) {
            messages += message
        }
    }
}
