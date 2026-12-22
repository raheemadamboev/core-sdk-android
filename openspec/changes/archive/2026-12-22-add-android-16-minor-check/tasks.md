# Tasks

## 1. Guard the 37 minor checks with their own major check

- [x] 1.1 In `BuildUtil.kt`, guard `atLeast37Minor1()` and `atLeast37Minor2()` with `atLeast37()` instead of `atLeast36()`; verify that lint reports no `NewApi` and that `BuildUtilTest` passes on the Pixel 9a. Done before the change was proposed.

## 2. Add the Android 16 minor check

- [x] 2.1 Add `atLeast36Minor1()` to `BuildUtil.kt`, after `atLeast36()`: `atLeast36() && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1`, annotated `@ChecksSdkIntAtLeast(Build.VERSION_CODES_FULL.BAKLAVA_1)`, with KDoc in the style of the 37 minor checks (Baklava, Android 16 QPR2); verify with a temporary file in `src/main` that lint accepts `Notification.hasSummarizedContent()` (API 36.1) inside the new check and reports it as needing API 36.1 inside `atLeast36()`, then delete the file
- [x] 2.2 In `BuildUtilTest.kt`, rename `atLeast37MinorChecks_followSdkIntFull` to `atLeastMinorChecks_followSdkIntFull` and add an assertion that `atLeast36Minor1()` equals `full >= Build.VERSION_CODES_FULL.BAKLAVA_1`; verify that `BuildUtilTest` passes on the Pixel 9a

## 3. Check the library

- [x] 3.1 Run `./gradlew :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:lint`; verify no Kotlin warnings and no lint findings besides the existing `NewerVersionAvailable` and `AppBundleLocaleChanges`
- [x] 3.2 Run `verifyDebugCombinedCoverage` on the Pixel 9a; verify that it passes and that `BuildUtil.kt` has no missed lines

## Workflow follow-up

- Offer the matching edit to the `BuildUtil` line of `core-sdk.md` in the shared `gravity-android-project` skill: `atLeast36Minor1()` (API 36.1) from 1.0.49.
- Archive the change once it is reviewed.
