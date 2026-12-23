package xyz.teamgravity.coresdkandroid.android

/**
 * Turns a number that may be null into one that is not.
 *
 * @return This number, or 0 when it is null.
 */
fun Float?.orZero(): Float {
    return this ?: 0F
}