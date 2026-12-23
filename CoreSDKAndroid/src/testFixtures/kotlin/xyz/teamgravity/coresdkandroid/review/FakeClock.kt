package xyz.teamgravity.coresdkandroid.review

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class FakeClock(
    var instant: Instant = Instant.parse(START)
) : Clock {

    private companion object {
        const val START = "2026-01-01T09:00:00Z"
    }

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun now(): Instant {
        return instant
    }

    fun advanceBy(duration: Duration) {
        instant += duration
    }
}
