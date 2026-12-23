# Tasks

## 1. Return decimals as a Double

- [x] 1.1 In `SerializationExtensionTest.kt`, replace `extractedContent_returnsNumbersWithTheirSmallestType` with tests for the scenarios in `specs/serialization/spec.md`: an `Int` and a `Long` for whole numbers; a `Double` for `19.99`, `3.141592653589793`, `1234567.89` and `5.0`; a `Double` for `12345678901234567890`; infinity for `1e400` and `-1e400`; a `Double` inside an object, inside an array and from `toExtractedMap()`; a round trip of `3.141592653589793` and `Double.MAX_VALUE` through `toJsonElement()`. Parse the numbers from JSON text with `CoreJson`, because `JsonPrimitive(Double)` cannot hold `1e400`. Verify with `./gradlew :CoreSDKAndroid:testDebugUnitTest --tests '*SerializationExtensionTest'` that the whole number test passes and the others fail because they get a `Float`
- [x] 1.2 In `SerializationExtension.kt`, remove the `floatOrNull` step and its import from `extractedContent`, and replace its KDoc with the text in `design.md`; verify that the command from 1.1 passes

## 2. Check the whole library

- [x] 2.1 Run `./gradlew :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint :CoreSDKAndroid:assembleRelease`; verify that it succeeds and lint reports nothing new
- [x] 2.2 Delete `.handoff/002-extracted-content-loses-decimals.md`; verify that `.handoff/` no longer lists it

## Workflow follow-up

- Offer Raheem an edit of the `serialization` row in `~/.claude-shared/skills/gravity-android-project/references/core-sdk.md`: decimals are a `Double` from 1.0.49. Change it only after his yes.
- Archive the change after Raheem has reviewed and committed the code.
