# Tasks

The tests are device tests in `ContextExtensionTest.kt`, because the settings and the resources need Android. Run them with:

```bash
ANDROID_SERIAL=55181JEBF01123 ./gradlew :CoreSDKAndroid:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=xyz.teamgravity.coresdkandroid.android.ContextExtensionTest
```

## 1. Return the state of the system

- [x] 1.1 In `ContextExtensionTest.kt`, replace `isSystemInDarkMode_followsUiModeManager` with tests for the dark theme on, off, a schedule while the system is dark, a schedule while it is light, and battery saver, as `design.md` describes; run each command to its end, poll for the state with a timeout, skip the schedule tests below Android 13, and restore the night mode, battery saver and the battery state in `@AfterEach`; verify that the tests for the schedule in the dark and for battery saver fail against the current code, that the others pass, and that `adb shell cmd uimode night` and `adb shell settings get global low_power` return the same as before the run
- [x] 1.2 In `ContextExtension.kt`, make `isSystemInDarkMode()` check the night bits of `Resources.getSystem().configuration.uiMode`, keep the `Context` receiver with `@Suppress("UnusedReceiverParameter")`, and remove the `getSystemService` import that nothing else uses; verify that every test from 1.1 passes
- [x] 1.3 Extend `isSystemInDarkMode_ignoresNightModeOfApp` so that it also changes the app's own resources in place, on a light and on a dark system; verify that it passes, and that it fails when the function reads `resources` instead of `Resources.getSystem()`
- [x] 1.4 Rewrite the KDoc of `isSystemInDarkMode()`: the state of the system right now, whatever theme the app uses, and that after `UiModeManager.setApplicationNightMode()` it is the app's own choice; verify that the sentence about schedules is gone and that `android studio analyze-file` finds no broken link, if Android Studio is open

## 2. Check the whole library

- [x] 2.1 Run `./gradlew :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint`; verify that every test passes, with no Kotlin warnings and no new lint findings
- [x] 2.2 Run `verifyDebugCombinedCoverage` on the Pixel 9a; verify that it passes, which also shows that the changed settings do not disturb the other device tests
- [x] 2.3 Compare the signature of `isSystemInDarkMode` in the built classes with the last commit before this change; verify that it is still `isSystemInDarkMode(Context): boolean` in `ContextExtensionKt`
- [x] 2.4 Delete `.handoff/001-system-dark-mode-ignores-schedule.md`; verify that notes 002 and 003 are still there

## Workflow follow-up

- Offer the matching edit to the `android` row of `core-sdk.md` in the shared `gravity-android-project` skill: from 1.0.49 `isSystemInDarkMode()` returns the current state of the system, and the app's own choice after `setApplicationNightMode()`.
- Mention the fix in the 1.0.49 release notes.
- Archive the change once it is reviewed.
