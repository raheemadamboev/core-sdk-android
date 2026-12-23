package xyz.teamgravity.coresdkandroid.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object TimeUtil {

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Converts a moment to its date in the default time zone of the device.
     *
     * @param millis
     * Moment in epoch milliseconds.
     * @return Date at that moment.
     */
    fun fromLongToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    /**
     * Converts a moment to its date and time in the default time zone of the device.
     *
     * @param millis
     * Moment in epoch milliseconds.
     * @return Date and time at that moment.
     */
    fun fromLongToLocalDateTime(millis: Long): LocalDateTime {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    }

    /**
     * Converts a date to the moment it starts in the default time zone of the device.
     *
     * @param date
     * Date to convert.
     * @return Start of the day in epoch milliseconds.
     */
    fun fromLocalDateToLong(date: LocalDate): Long {
        return fromLocalDateTimeToLong(date.atStartOfDay())
    }

    /**
     * Converts a date and time to its moment in the default time zone of the device.
     *
     * @param date
     * Date and time to convert.
     * @return Moment in epoch milliseconds.
     */
    fun fromLocalDateTimeToLong(date: LocalDateTime): Long {
        return date.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}