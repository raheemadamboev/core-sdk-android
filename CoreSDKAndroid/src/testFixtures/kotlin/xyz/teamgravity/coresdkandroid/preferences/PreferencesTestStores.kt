package xyz.teamgravity.coresdkandroid.preferences

import androidx.datastore.core.DataStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import xyz.teamgravity.coresdkandroid.coroutine.dispatcher.DispatcherProvider
import xyz.teamgravity.coresdkandroid.preferences.legacy.FakeLegacyDecryptor
import java.io.File

class PreferencesTestStores(
    private val dispatcher: DispatcherProvider,
    folder: File
) {

    private companion object {
        const val ASSOCIATED_DATA = "encrypted"
    }

    val file: File = File(folder, "plain.preferences_pb")
    val encryptedFile: File = File(folder, "encrypted.preferences_pb")
    val aead: FakeAead = FakeAead()
    val decryptor: FakeLegacyDecryptor = FakeLegacyDecryptor()

    private var job: Job = SupervisorJob()

    lateinit var store: FakeDataStore
        private set
    lateinit var encryptedStore: DataStore<DataStorePreferences>
        private set

    init {
        open()
    }

    private fun open() {
        store = FakeDataStore(
            PreferencesStoreFactory.createStore(
                context = dispatcher.io + job,
                file = { file }
            )
        )
        encryptedStore = PreferencesStoreFactory.createEncryptedStore(
            store = store,
            aead = aead,
            associatedData = ASSOCIATED_DATA.toByteArray(),
            decryptor = decryptor,
            context = dispatcher.io + job,
            file = { encryptedFile }
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    suspend fun restart() {
        job.cancelAndJoin()
        job = SupervisorJob()
        open()
    }
}
