package xyz.teamgravity.coresdkandroid.review

import assertk.assertThat
import assertk.assertions.containsExactly
import org.junit.jupiter.api.Test

class ReviewPreferencesTest {

    @Test
    fun entries_keepTheirKeysDefaultsAndEncryption() {
        val entries = ReviewPreferences.entries.map { entry -> Triple(entry.key, entry.default, entry.encrypted) }

        assertThat(entries).containsExactly(
            Triple("xyz.teamgravity.coresdkandroid.review.InstallDate", null, false),
            Triple("xyz.teamgravity.coresdkandroid.review.IntervalDate", null, false),
            Triple("xyz.teamgravity.coresdkandroid.review.LaunchTimes", 0, false),
            Triple("xyz.teamgravity.coresdkandroid.review.ShouldCheck", true, false)
        )
    }
}
