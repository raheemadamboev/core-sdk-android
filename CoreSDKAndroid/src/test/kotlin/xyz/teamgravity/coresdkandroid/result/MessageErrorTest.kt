package xyz.teamgravity.coresdkandroid.result

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class MessageErrorTest {

    @Test
    fun create_returnsErrorWithoutMessagesByDefault() {
        assertThat(MessageError.create<Int>()).isEqualTo(Result.Error(MessageError(emptyList())))
    }

    @Test
    fun create_returnsErrorWithMessages() {
        val result = MessageError.create<Int>(listOf("Name is empty.", "Email is invalid."))

        assertThat(result.errorOrNull()?.errors).isEqualTo(listOf("Name is empty.", "Email is invalid."))
    }
}
