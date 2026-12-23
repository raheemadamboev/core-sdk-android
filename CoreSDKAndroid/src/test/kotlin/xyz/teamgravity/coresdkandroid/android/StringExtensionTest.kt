package xyz.teamgravity.coresdkandroid.android

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class StringExtensionTest {

    @Test
    fun capitalize_upperCasesFirstLetter() {
        assertThat("groceries list".capitalize()).isEqualTo("Groceries list")
    }

    @Test
    fun capitalize_keepsStringThatDoesNotStartWithLowerCase() {
        assertThat("Groceries".capitalize()).isEqualTo("Groceries")
        assertThat("1 note".capitalize()).isEqualTo("1 note")
        assertThat("".capitalize()).isEqualTo("")
    }

    @Test
    fun toFloatOrZero_parsesNumber() {
        assertThat("1.5".toFloatOrZero()).isEqualTo(1.5F)
    }

    @Test
    fun toFloatOrZero_returnsZeroForNullOrInvalid() {
        assertThat(null.toFloatOrZero()).isEqualTo(0F)
        assertThat("one".toFloatOrZero()).isEqualTo(0F)
    }

    @Test
    fun removeTrailingZeros_removesZerosAfterDecimalPoint() {
        assertThat("1.500".removeTrailingZeros()).isEqualTo("1.5")
        assertThat("-2.0".removeTrailingZeros()).isEqualTo("-2")
        assertThat("+0.250".removeTrailingZeros()).isEqualTo("0.25")
    }

    @Test
    fun removeTrailingZeros_keepsZerosOfWholeNumber() {
        assertThat("100".removeTrailingZeros()).isEqualTo("100")
    }

    @Test
    fun removeTrailingZeros_keepsTextThatIsNotNumber() {
        assertThat("1.50 kg".removeTrailingZeros()).isEqualTo("1.50 kg")
    }

    @Test
    fun removeTrailingZeros_returnsEmptyForNull() {
        assertThat(null.removeTrailingZeros()).isEqualTo("")
    }

    @Test
    fun ifNullOrBlank_returnsDefaultForNullOrBlank() {
        assertThat(null.ifNullOrBlank { "Untitled" }).isEqualTo("Untitled")
        assertThat("  ".ifNullOrBlank { "Untitled" }).isEqualTo("Untitled")
    }

    @Test
    fun ifNullOrBlank_returnsText() {
        assertThat("Groceries".ifNullOrBlank { "Untitled" }).isEqualTo("Groceries")
    }

    @Test
    fun extension_returnsTextAfterLastDot() {
        assertThat("notes.txt".extension()).isEqualTo("txt")
        assertThat("notes.tar.gz".extension()).isEqualTo("gz")
        assertThat(" notes.txt ".extension()).isEqualTo("txt")
    }

    @Test
    fun extension_returnsNullWithoutExtension() {
        assertThat("notes".extension()).isNull()
        assertThat("notes. ".extension()).isNull()
    }

    @Test
    fun removeExtension_removesLastExtension() {
        assertThat("notes.txt".removeExtension()).isEqualTo("notes")
        assertThat("notes.tar.gz".removeExtension()).isEqualTo("notes.tar")
        assertThat(" notes.txt ".removeExtension()).isEqualTo("notes")
    }

    @Test
    fun removeExtension_removesDotAndSpacesAfterIt() {
        assertThat("notes. txt".removeExtension()).isEqualTo("notes")
        assertThat("notes.  txt".removeExtension()).isEqualTo("notes")
        assertThat("notes.\ttxt".removeExtension()).isEqualTo("notes")
        assertThat("notes.tar. gz".removeExtension()).isEqualTo("notes.tar")
    }

    @Test
    fun removeExtension_returnsEmptyWhenNothingIsBeforeDot() {
        assertThat(". txt".removeExtension()).isEqualTo("")
    }

    @Test
    fun removeExtension_keepsSpaceBeforeDot() {
        assertThat("notes .txt".removeExtension()).isEqualTo("notes ")
    }

    @Test
    fun removeExtension_keepsNameWithoutExtension() {
        assertThat("notes".removeExtension()).isEqualTo("notes")
        assertThat("notes. ".removeExtension()).isEqualTo("notes. ")
    }

    @Test
    fun isJsonExtension_isTrueForJsonInAnyCase() {
        assertThat("notes.json".isJsonExtension()).isTrue()
        assertThat("notes.JSON".isJsonExtension()).isTrue()
    }

    @Test
    fun isJsonExtension_isFalseForOtherOrMissingExtension() {
        assertThat("notes.txt".isJsonExtension()).isFalse()
        assertThat("json".isJsonExtension()).isFalse()
        assertThat(null.isJsonExtension()).isFalse()
    }

    @Test
    fun isPdfExtension_isTrueForPdfInAnyCase() {
        assertThat("notes.pdf".isPdfExtension()).isTrue()
        assertThat("notes.Pdf".isPdfExtension()).isTrue()
    }

    @Test
    fun isPdfExtension_isFalseForOtherOrMissingExtension() {
        assertThat("notes.txt".isPdfExtension()).isFalse()
        assertThat("pdf".isPdfExtension()).isFalse()
        assertThat(null.isPdfExtension()).isFalse()
    }
}
