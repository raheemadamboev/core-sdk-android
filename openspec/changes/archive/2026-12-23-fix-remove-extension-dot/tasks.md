# Tasks

## 1. Remove the dot together with the extension

- [x] 1.1 In `StringExtensionTest.kt`, next to `removeExtension_removesLastExtension`, add tests for the scenarios in `specs/file-names/spec.md` that have none yet: `notes. txt`, two spaces and a tab after the dot, `notes.tar. gz`, `. txt`, `notes .txt`, and `notes.` followed by a space. Verify with `./gradlew :CoreSDKAndroid:testDebugUnitTest --tests '*StringExtensionTest'` that only the tests with a space or tab between the dot and the extension fail, because the dot stays
- [x] 1.2 In `StringExtension.kt`, replace the body of `removeExtension()` with the one in `design.md` and leave its KDoc; verify that the command from 1.1 passes
- [x] 1.3 In `ContextExtensionTest.kt`, add device tests that `getDrawableResourceIdFromName("ic_test. png")` and `getRawResourceIdFromName("data_test. json")` find their resources; verify on the Pixel 9a with `ANDROID_SERIAL=55181JEBF01123 ./gradlew :CoreSDKAndroid:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=xyz.teamgravity.coresdkandroid.android.ContextExtensionTest`

## 2. Check the whole library

- [x] 2.1 Run `./gradlew :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint :CoreSDKAndroid:assembleRelease`; verify that it succeeds and lint reports nothing new
- [x] 2.2 Delete `.handoff/003-remove-extension-keeps-dot-before-space.md`; verify that `.handoff/` no longer lists it

## Workflow follow-up

- Archive the change after Raheem has reviewed and committed the code.
