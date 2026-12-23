package xyz.teamgravity.coresdkandroid.android

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class LongExtensionTest {

    @Test
    fun orZero_returnsValue() {
        val value: Long? = 7L

        assertThat(value.orZero()).isEqualTo(7L)
    }

    @Test
    fun orZero_returnsZeroForNull() {
        val value: Long? = null

        assertThat(value.orZero()).isEqualTo(0L)
    }
}
