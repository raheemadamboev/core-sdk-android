package xyz.teamgravity.coresdkandroid.android

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class FloatExtensionTest {

    @Test
    fun orZero_returnsValue() {
        val value: Float? = 1.5F

        assertThat(value.orZero()).isEqualTo(1.5F)
    }

    @Test
    fun orZero_returnsZeroForNull() {
        val value: Float? = null

        assertThat(value.orZero()).isEqualTo(0F)
    }
}
