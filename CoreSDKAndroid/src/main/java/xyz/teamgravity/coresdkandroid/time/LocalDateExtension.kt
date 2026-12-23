package xyz.teamgravity.coresdkandroid.time

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Adds the last time of the day to the date.
 *
 * @return This date at 23:59:59.999999999.
 */
fun LocalDate.atEndOfDay(): LocalDateTime {
    return LocalDateTime.of(this, LocalTime.MAX)
}

val LocalDate.isToday: Boolean
    get() = isEqual(LocalDate.now())

val LocalDate.isYesterday: Boolean
    get() = isEqual(LocalDate.now().minusDays(1))