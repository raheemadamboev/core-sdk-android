package xyz.teamgravity.coresdkandroid.time

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class LocalDateExtensionTest {

    @Test
    fun atEndOfDay_returnsLastMomentOfDate() {
        val date = LocalDate.of(2026, 1, 15)

        assertThat(date.atEndOfDay()).isEqualTo(LocalDateTime.of(2026, 1, 15, 23, 59, 59, 999_999_999))
    }

    @Test
    fun isToday_isTrueOnlyForToday() {
        val today = LocalDate.now()

        assertThat(today.isToday).isTrue()
        assertThat(today.minusDays(1).isToday).isFalse()
        assertThat(today.plusDays(1).isToday).isFalse()
    }

    @Test
    fun isYesterday_isTrueOnlyForYesterday() {
        val today = LocalDate.now()

        assertThat(today.minusDays(1).isYesterday).isTrue()
        assertThat(today.isYesterday).isFalse()
        assertThat(today.minusDays(2).isYesterday).isFalse()
    }
}
