package xyz.teamgravity.coresdkandroid.android

import android.content.Intent
import android.graphics.Point
import android.os.Bundle
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class IntentExtensionTest {

    private companion object {
        const val KEY = "note"
    }

    private val intent: Intent = Intent()

    @Test
    fun getSerializableCompat_returnsValue() {
        intent.putExtra(KEY, "Groceries")

        assertThat(intent.getSerializableCompat<String>(KEY)).isEqualTo("Groceries")
    }

    @Test
    fun getSerializableCompat_returnsNullForMissingKeyOrOtherType() {
        assertThat(intent.getSerializableCompat<String>(KEY)).isNull()

        intent.putExtra(KEY, 7)
        assertThat(intent.getSerializableCompat<String>(KEY)).isNull()
    }

    @Test
    fun getParcelableCompat_returnsValue() {
        intent.putExtra(KEY, Point(1, 2))

        assertThat(intent.getParcelableCompat<Point>(KEY)).isEqualTo(Point(1, 2))
    }

    @Test
    fun getParcelableCompat_returnsNullForMissingKeyOrOtherType() {
        assertThat(intent.getParcelableCompat<Point>(KEY)).isNull()

        intent.putExtra(KEY, Bundle())
        assertThat(intent.getParcelableCompat<Point>(KEY)).isNull()
    }

    @Test
    fun getParcelableArrayListCompat_returnsValues() {
        intent.putParcelableArrayListExtra(KEY, arrayListOf(Point(1, 2), Point(3, 4)))

        assertThat(intent.getParcelableArrayListCompat<Point>(KEY)).isNotNull().containsExactly(Point(1, 2), Point(3, 4))
    }

    @Test
    fun getParcelableArrayListCompat_returnsNullForMissingKey() {
        assertThat(intent.getParcelableArrayListCompat<Point>(KEY)).isNull()
    }
}
