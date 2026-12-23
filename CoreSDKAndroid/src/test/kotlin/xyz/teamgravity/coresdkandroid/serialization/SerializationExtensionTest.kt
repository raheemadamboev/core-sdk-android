package xyz.teamgravity.coresdkandroid.serialization

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isSameInstanceAs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test

class SerializationExtensionTest {

    private fun extract(json: String): Any? {
        return CoreJson.parseToJsonElement(json).extractedContent
    }

    @Test
    fun toJsonElement_returnsJsonNullForNull() {
        assertThat(null.toJsonElement()).isEqualTo(JsonNull)
    }

    @Test
    fun toJsonElement_returnsJsonElementItself() {
        val element = JsonPrimitive("Note")

        assertThat(element.toJsonElement()).isSameInstanceAs(element)
    }

    @Test
    fun toJsonElement_returnsPrimitiveForNumbers() {
        assertThat(7.toJsonElement()).isEqualTo(JsonPrimitive(7))
        assertThat(Long.MAX_VALUE.toJsonElement()).isEqualTo(JsonPrimitive(Long.MAX_VALUE))
        assertThat(1.5.toJsonElement()).isEqualTo(JsonPrimitive(1.5))
    }

    @Test
    fun toJsonElement_returnsPrimitiveForBoolean() {
        assertThat(true.toJsonElement()).isEqualTo(JsonPrimitive(true))
    }

    @Test
    fun toJsonElement_returnsPrimitiveForString() {
        assertThat("Note".toJsonElement()).isEqualTo(JsonPrimitive("Note"))
    }

    @Test
    fun toJsonElement_returnsArrayForArray() {
        assertThat(arrayOf<Any?>(1, "Note", null).toJsonElement()).isEqualTo(JsonArray(listOf(JsonPrimitive(1), JsonPrimitive("Note"), JsonNull)))
    }

    @Test
    fun toJsonElement_returnsArrayForList() {
        assertThat(listOf(true, listOf(2)).toJsonElement()).isEqualTo(JsonArray(listOf(JsonPrimitive(true), JsonArray(listOf(JsonPrimitive(2))))))
    }

    @Test
    fun toJsonElement_returnsObjectWithStringKeysForMap() {
        val element = mapOf(1 to "Note", "pages" to 2).toJsonElement()

        assertThat(element).isEqualTo(JsonObject(mapOf("1" to JsonPrimitive("Note"), "pages" to JsonPrimitive(2))))
    }

    @Test
    fun toJsonElement_encodesSerializableClass() {
        val element = Note(
            title = "Groceries",
            pages = 2
        ).toJsonElement()

        assertThat(element).isEqualTo(JsonObject(mapOf("title" to JsonPrimitive("Groceries"), "pages" to JsonPrimitive(2))))
    }

    @Test
    fun extractedContent_keepsStringsAsStrings() {
        assertThat(JsonPrimitive("true").extractedContent).isEqualTo("true")
        assertThat(JsonPrimitive("7").extractedContent).isEqualTo("7")
    }

    @Test
    fun extractedContent_returnsBoolean() {
        assertThat(JsonPrimitive(false).extractedContent).isEqualTo(false)
    }

    @Test
    fun extractedContent_returnsIntOrLongForWholeNumbers() {
        assertThat(extract("7")).isEqualTo(7)
        assertThat(extract("9223372036854775807")).isEqualTo(Long.MAX_VALUE)
    }

    @Test
    fun extractedContent_returnsDoubleForDecimals() {
        assertThat(extract("19.99")).isEqualTo(19.99)
        assertThat(extract("3.141592653589793")).isEqualTo(3.141592653589793)
        assertThat(extract("1234567.89")).isEqualTo(1234567.89)
        assertThat(extract("5.0")).isEqualTo(5.0)
    }

    @Test
    fun extractedContent_returnsDoubleForWholeNumberTooLargeForLong() {
        assertThat(extract("12345678901234567890")).isEqualTo(1.2345678901234567E19)
    }

    @Test
    fun extractedContent_returnsInfinityForNumberTooLargeForDouble() {
        assertThat(extract("1e400")).isEqualTo(Double.POSITIVE_INFINITY)
        assertThat(extract("-1e400")).isEqualTo(Double.NEGATIVE_INFINITY)
    }

    @Test
    fun extractedContent_returnsDoubleInsideObjectAndArray() {
        assertThat(extract("""{"price":19.99}""")).isEqualTo(mapOf("price" to 19.99))
        assertThat(extract("[19.99]")).isEqualTo(listOf(19.99))
    }

    @Test
    fun extractedContent_returnsSameDoubleAfterToJsonElement() {
        assertThat(3.141592653589793.toJsonElement().extractedContent).isEqualTo(3.141592653589793)
        assertThat(Double.MAX_VALUE.toJsonElement().extractedContent).isEqualTo(Double.MAX_VALUE)
    }

    @Test
    fun extractedContent_returnsNullForJsonNull() {
        assertThat(JsonNull.extractedContent).isNull()
    }

    @Test
    fun extractedContent_returnsListForArray() {
        val element = JsonArray(listOf(JsonPrimitive(1), JsonPrimitive("Note"), JsonNull))

        assertThat(element.extractedContent).isEqualTo(listOf(1, "Note", null))
    }

    @Test
    fun extractedContent_returnsMapForObject() {
        val element = JsonObject(mapOf("title" to JsonPrimitive("Groceries"), "tags" to JsonArray(listOf(JsonPrimitive(true)))))

        assertThat(element.extractedContent).isEqualTo(mapOf("title" to "Groceries", "tags" to listOf(true)))
    }

    @Test
    fun toExtractedMap_extractsEveryValue() {
        val element = JsonObject(mapOf("title" to JsonPrimitive("Groceries"), "pages" to JsonPrimitive(2), "deleted" to JsonNull))

        assertThat(element.toExtractedMap()).isEqualTo(mapOf("title" to "Groceries", "pages" to 2, "deleted" to null))
    }

    @Test
    fun toExtractedMap_returnsDoubleForDecimals() {
        val element = CoreJson.parseToJsonElement("""{"price":19.99}""").jsonObject

        assertThat(element.toExtractedMap()).isEqualTo(mapOf("price" to 19.99))
    }

    @Test
    fun toJsonObject_convertsEveryValue() {
        val element = mapOf("title" to "Groceries", "pages" to 2, "deleted" to null).toJsonObject()

        assertThat(element).isEqualTo(JsonObject(mapOf("title" to JsonPrimitive("Groceries"), "pages" to JsonPrimitive(2), "deleted" to JsonNull)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Misc
    ///////////////////////////////////////////////////////////////////////////

    @Serializable
    data class Note(
        val title: String,
        val pages: Int
    )
}
