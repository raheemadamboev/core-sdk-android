package xyz.teamgravity.coresdkandroid.time

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TimeUtilTest {

    private val date: LocalDate = LocalDate.of(2026, 1, 15)
    private val dateTime: LocalDateTime = LocalDateTime.of(2026, 1, 15, 9, 30, 15, 123_000_000)

    @Test
    fun fromLocalDateTimeToLong_roundTripsThroughFromLongToLocalDateTime() {
        val millis = TimeUtil.fromLocalDateTimeToLong(dateTime)

        assertThat(TimeUtil.fromLongToLocalDateTime(millis)).isEqualTo(dateTime)
    }

    @Test
    fun fromLocalDateToLong_roundTripsThroughFromLongToLocalDate() {
        val millis = TimeUtil.fromLocalDateToLong(date)

        assertThat(TimeUtil.fromLongToLocalDate(millis)).isEqualTo(date)
    }

    @Test
    fun fromLocalDateToLong_returnsStartOfDay() {
        val millis = TimeUtil.fromLocalDateToLong(date)

        assertThat(TimeUtil.fromLongToLocalDateTime(millis)).isEqualTo(date.atStartOfDay())
    }

    @Test
    fun fromLongToLocalDate_returnsDateOfMoment() {
        val millis = TimeUtil.fromLocalDateTimeToLong(dateTime)

        assertThat(TimeUtil.fromLongToLocalDate(millis)).isEqualTo(date)
    }
}
