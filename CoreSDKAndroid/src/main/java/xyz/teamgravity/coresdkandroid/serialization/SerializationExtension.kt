package xyz.teamgravity.coresdkandroid.serialization

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.serializer
import kotlin.reflect.full.createType

/**
 * Converts a value to JSON: null, a number, boolean, string, enum, list, array, map or serializable object. The keys of
 * a map become text. Throws for a `Set` and any other class with type parameters, and for a class that is not
 * serializable.
 *
 * @return JSON of the value, or the value itself when it is a [JsonElement] already.
 */
fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is Number -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    is Array<*> -> JsonArray(map { it.toJsonElement() })
    is List<*> -> JsonArray(map { it.toJsonElement() })
    is Map<*, *> -> JsonObject(map { it.key.toString() to it.value.toJsonElement() }.toMap())
    else -> Json.encodeToJsonElement(serializer(this::class.createType()), this)
}

/**
 * Value of the element as a string, boolean, number, list, map or null. A whole number is an `Int`, or a `Long` when it
 * does not fit. Every other number is a `Float`, which loses the digits that do not fit.
 */
val JsonElement.extractedContent: Any?
    get() {
        return when (this) {
            is JsonPrimitive -> {
                if (jsonPrimitive.isString) return jsonPrimitive.content
                return jsonPrimitive.booleanOrNull
                    ?: jsonPrimitive.intOrNull
                    ?: jsonPrimitive.longOrNull
                    ?: jsonPrimitive.floatOrNull
                    ?: jsonPrimitive.doubleOrNull
                    ?: jsonPrimitive.contentOrNull
            }

            is JsonArray -> jsonArray.map { it.extractedContent }
            is JsonObject -> jsonObject.entries.associate { it.key to it.value.extractedContent }
        }
    }

/**
 * Converts the object to a map of plain Kotlin values.
 *
 * @return Map with the [extractedContent] of every value.
 */
fun JsonObject.toExtractedMap(): Map<String, Any?> {
    return mapValues { it.value.extractedContent }
}

/**
 * Converts the map to a JSON object. Accepts the same values as [toJsonElement], and throws for the others.
 *
 * @return Object with the JSON of every value.
 */
fun Map<String, Any?>.toJsonObject(): JsonObject {
    return JsonObject(mapValues { it.value.toJsonElement() })
}