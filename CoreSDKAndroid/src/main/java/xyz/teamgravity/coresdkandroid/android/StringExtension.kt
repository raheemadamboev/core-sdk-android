package xyz.teamgravity.coresdkandroid.android

import java.math.BigDecimal
import java.util.Locale

/**
 * Capitalizes the first letter with the rules of the default locale.
 *
 * @return Text with a capital first letter, or the same text when it does not start with a lower case letter.
 */
fun String.capitalize(): String {
    return replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}

/**
 * Parses the text as a decimal number.
 *
 * @return Parsed number, or 0 when the text is null or not a number.
 */
fun String?.toFloatOrZero(): Float {
    return this?.toFloatOrNull().orZero()
}

/**
 * Removes the zeros at the end of a decimal number and normalizes the rest of it, so `007.50` becomes `7.5`.
 *
 * @return Normalized number, the same text when it is not a number, or an empty text when it is null.
 */
fun String?.removeTrailingZeros(): String {
    if (this == null) return ""
    if (!matches("[-+]?\\d*\\.?\\d+".toRegex())) return this
    return BigDecimal(this).stripTrailingZeros().toPlainString()
}

/**
 * Falls back to another text when this one is null or blank.
 *
 * @param defaultValue
 * Provides the other text, which may be null. Called only when it is needed.
 * @return This text, or the one from [defaultValue].
 */
inline fun String?.ifNullOrBlank(defaultValue: () -> String?): String? {
    return if (isNullOrBlank()) defaultValue() else this
}

/**
 * Finds the file extension, which is the text after the last dot.
 *
 * @return Extension without the dot and the spaces around it, or null when there is none.
 */
fun String.extension(): String? {
    val extension = substringAfterLast(
        delimiter = ".",
        missingDelimiterValue = ""
    ).trim()
    if (extension.isEmpty()) return null
    return extension
}

/**
 * Removes the file extension with its dot, and the spaces around the text.
 *
 * @return Text before the extension, or the same text when it has no extension.
 */
fun String.removeExtension(): String {
    val extension = extension() ?: return this
    val value = trim()
    return value.substring(0, value.length - (extension.length + 1))
}

/**
 * Checks for the file extension `json`, in upper or lower case.
 *
 * @return True if the text has this extension, false if it has another one, has none or is null.
 */
fun String?.isJsonExtension(): Boolean {
    if (this == null) return false
    return extension()?.equals("json", true) ?: false
}

/**
 * Checks for the file extension `pdf`, in upper or lower case.
 *
 * @return True if the text has this extension, false if it has another one, has none or is null.
 */
fun String?.isPdfExtension(): Boolean {
    if (this == null) return false
    return extension()?.equals("pdf", true) ?: false
}