package xyz.teamgravity.coresdkandroid.android

/**
 * Turns a number that may be null into one that is not.
 *
 * @return This number, or 0 when it is null.
 */
fun Long?.orZero(): Long {
    return this ?: 0L
}