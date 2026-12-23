package xyz.teamgravity.coresdkandroid.preferences

import androidx.datastore.core.DataStore
import java.io.IOException

class FakeDataStore(
    private val store: DataStore<DataStorePreferences>
) : DataStore<DataStorePreferences> by store {

    var writeError: IOException? = null

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override suspend fun updateData(transform: suspend (t: DataStorePreferences) -> DataStorePreferences): DataStorePreferences {
        writeError?.let { throw it }
        return store.updateData(transform)
    }
}
