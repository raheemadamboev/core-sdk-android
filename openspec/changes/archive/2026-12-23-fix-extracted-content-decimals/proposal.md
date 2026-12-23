# Proposal

## Why

`JsonElement.extractedContent` and `JsonObject.toExtractedMap()` return every decimal number as a `Float`, so most decimals change their value as soon as an app uses them as a `Double`: a price of `19.99` becomes `19.989999771118164`, and `1234567.89` becomes `1234567.875`. No Gravity app calls them yet and 1.0.49 is not released, so the returned type can change now without breaking an app.

## What Changes

- **BREAKING**: `extractedContent` returns a `Double` for every number that is not an `Int` or a `Long`. It returned a `Float` since 1.0.47. `toExtractedMap()` changes the same way, because it uses `extractedContent`.
- A `Double` converted with `toJsonElement()` or `toJsonObject()` and extracted again is the same `Double`.
- A `Float` converted and extracted again comes back as a `Double`.
- Whole numbers stay an `Int`, or a `Long` when they do not fit. A number too large for a `Double`, such as `1e400`, stays infinite.
- The KDoc of `extractedContent` describes the new type.

## Capabilities

### New Capabilities

- `serialization`: conversion between JSON elements and plain Kotlin values. This change specifies only how numbers are extracted.

### Modified Capabilities

None.

## Impact

- **Code:** `SerializationExtension.kt` and `SerializationExtensionTest.kt` in the `serialization` package.
- **API:** the signatures stay the same, only the type behind `Any?` changes. Code that casts a decimal to `Float` fails with a `ClassCastException`. No project in `~/Gravity/projects` uses the package.
- **Dependencies:** none.
- **Docs outside the repo:** the `serialization` row of `core-sdk.md` in the `gravity-android-project` skill can name the new type.
