package xyz.teamgravity.coresdkandroid.collection

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class ListExtensionTest {

    @Test
    fun equalsIgnoreOrder_isTrueForSameItemsInAnotherOrder() {
        assertThat(listOf(1, 2, 3).equalsIgnoreOrder(listOf(3, 1, 2))).isTrue()
    }

    @Test
    fun equalsIgnoreOrder_isFalseForDifferentSizes() {
        assertThat(listOf(1, 2).equalsIgnoreOrder(listOf(1, 2, 2))).isFalse()
    }

    @Test
    fun equalsIgnoreOrder_isFalseForDifferentItems() {
        assertThat(listOf(1, 2, 3).equalsIgnoreOrder(listOf(1, 2, 4))).isFalse()
    }

    @Test
    fun equalsIgnoreOrder_isTrueForEmptyLists() {
        assertThat(emptyList<Int>().equalsIgnoreOrder(emptyList())).isTrue()
    }
}
