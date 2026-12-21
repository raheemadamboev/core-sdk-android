package xyz.teamgravity.coresdkandroid.android

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class IntExtensionTest {

    @Test
    fun orZero_returnsValue() {
        val value: Int? = 7

        assertThat(value.orZero()).isEqualTo(7)
    }

    @Test
    fun orZero_returnsZeroForNull() {
        val value: Int? = null

        assertThat(value.orZero()).isEqualTo(0)
    }
}
