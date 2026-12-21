package xyz.teamgravity.coresdkandroid.android

import android.graphics.Point
import android.os.Bundle
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class BundleExtensionTest {

    private companion object {
        const val KEY = "note"
    }

    private val bundle: Bundle = Bundle()

    @Test
    fun getSerializableCompat_returnsValue() {
        bundle.putSerializable(KEY, "Groceries")

        assertThat(bundle.getSerializableCompat<String>(KEY)).isEqualTo("Groceries")
    }

    @Test
    fun getSerializableCompat_returnsNullForMissingKeyOrOtherType() {
        assertThat(bundle.getSerializableCompat<String>(KEY)).isNull()

        bundle.putSerializable(KEY, 7)
        assertThat(bundle.getSerializableCompat<String>(KEY)).isNull()
    }

    @Test
    fun getParcelableCompat_returnsValue() {
        bundle.putParcelable(KEY, Point(1, 2))

        assertThat(bundle.getParcelableCompat<Point>(KEY)).isEqualTo(Point(1, 2))
    }

    @Test
    fun getParcelableCompat_returnsNullForMissingKeyOrOtherType() {
        assertThat(bundle.getParcelableCompat<Point>(KEY)).isNull()

        bundle.putParcelable(KEY, Bundle())
        assertThat(bundle.getParcelableCompat<Point>(KEY)).isNull()
    }

    @Test
    fun getParcelableArrayListCompat_returnsValues() {
        bundle.putParcelableArrayList(KEY, arrayListOf(Point(1, 2), Point(3, 4)))

        assertThat(bundle.getParcelableArrayListCompat<Point>(KEY)).isNotNull().containsExactly(Point(1, 2), Point(3, 4))
    }

    @Test
    fun getParcelableArrayListCompat_returnsNullForMissingKey() {
        assertThat(bundle.getParcelableArrayListCompat<Point>(KEY)).isNull()
    }
}
