package xyz.teamgravity.coresdkandroid.serialization

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test

class JsonConstTest {

    @Test
    fun coreJson_ignoresUnknownKeys() {
        val note = CoreJson.decodeFromString<Note>("""{"title":"Groceries","pages":2,"pinned":true}""")

        assertThat(note).isEqualTo(
            Note(
                title = "Groceries",
                pages = 2
            )
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    @Serializable
    data class Note(
        val title: String,
        val pages: Int
    )
}
