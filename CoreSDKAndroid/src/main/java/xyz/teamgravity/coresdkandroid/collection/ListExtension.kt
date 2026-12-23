package xyz.teamgravity.coresdkandroid.collection

/**
 * Compares two lists without looking at the order. How often an element repeats is not compared, so `[1, 1, 2]` equals
 * `[1, 2, 2]`.
 *
 * @param other
 * List to compare with.
 * @return True if both lists have the same size and contain the same elements, false otherwise.
 */
fun <T> List<T>.equalsIgnoreOrder(other: List<T>): Boolean {
    return size == other.size && toSet() == other.toSet()
}