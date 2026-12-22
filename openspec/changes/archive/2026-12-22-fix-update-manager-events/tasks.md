# Tasks

All tests are device tests in `UpdateManagerImpTest.kt`, because the Play classes need Android. Run them with:

```bash
ANDROID_SERIAL=55181JEBF01123 ./gradlew :CoreSDKAndroid:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=xyz.teamgravity.coresdkandroid.update.UpdateManagerImpTest
```

## 1. Send the right events

- [x] 1.1 In `UpdateManagerImp.kt`, handle the result of `monitor()` on `dispatcher.main`, set `updateAvailableNotified` and `updateDownloadedNotified` only when `trySend` succeeded, and return after `DOWNLOADED` in every case; verify with new tests that a check after `Downloaded` announces nothing, that an optional update and a finished download that nobody received are announced on the next check, and that the existing tests still pass
- [x] 1.2 Remember the `Type` that was started, and use it for an update in progress in `monitor()` and `downloadAppUpdate()`, with the reported priority as the fallback; send `StartDownload` only for `Forced`; verify with new tests that a running optional download announces nothing, that a forced update whose priority changed to 0 is resumed with `AppUpdateType.IMMEDIATE`, and that a new instance sends `StartDownload` with priority 5 and nothing with priority 0
- [x] 1.3 Register the listener when `monitor()` finds an optional update in progress; verify with new tests that a new instance announces `Downloaded` when the download finishes after its check, and that a check after `stop()` announces the finished download
- [x] 1.4 Update the KDoc of `StartDownload`, `Downloaded`, `monitor()`, `stop()` and `UpdateManagerImp` to match; verify that it says that only forced updates are resumed, that an event counts as announced once the app received it, and that a check follows a running download again

## 2. Believe only Google Play

- [x] 2.1 Make the listener ask Play for its info and announce `Downloaded` through the same code as `monitor()`; verify with new tests that a broadcast forged with `am broadcast` through `uiAutomation.executeShellCommand` announces nothing, that the real finished download is still announced once after it, and that a confirmation that fails leaves the announcement to the next check. The broadcast arrives in real time, so these tests cannot use the virtual clock; reading the output of the command to its end waits for the delivery

## 3. Survive a screen that is gone

- [x] 3.1 In `downloadAppUpdate()`, catch the `IllegalStateException` of the call to Play only, reset `updateAvailableNotified` in that case, and register the listener and remember the type only when the flow started; verify with new tests, using an `AppUpdateManager` that calls `launch()` as the real client does and a launcher unregistered from a real `ActivityResultRegistry`, that no exception reaches the default handler, that the optional update is announced again on the next check, and that it is not announced again when Play refuses the flow

## 4. Check the whole library

- [x] 4.1 Run `./gradlew :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint`; verify that every test passes, with no Kotlin warnings and no new lint findings
- [x] 4.2 Run `verifyDebugCombinedCoverage` on the Pixel 9a; verify that it passes and that `UpdateManagerImp.kt` has no missed lines
- [x] 4.3 Compare the public API of `UpdateManager` and `UpdateManagerImp` with the last commit before this change; verify that nothing differs
- [x] 4.4 Update the `UpdateManagerImp` parts of the architecture section in `CLAUDE.md`: the listener is only a hint, the started type is remembered, and events count as announced when they were delivered; verify that they match the code
- [x] 4.5 Delete `update-monitor-restarts-flexible-update.md`, `update-launch-crashes-after-activity-is-gone.md` and `update-listener-trusts-any-install-broadcast.md` from `.handoff`; verify that the other notes are still there

## Workflow follow-up

- Before the release, try a real flexible update through Play's internal app sharing on the Pixel 9a, and an update with priority 5 through an internal test track, because internal app sharing has no priority. Log `updateAvailability()`, `installStatus()` and `updatePriority()` during the download and when the listener reports `DOWNLOADED`. This settles the two unknowns under Risks in `design.md`. It needs uploads that only Raheem can make.
- Offer the matching edit to the `update` part of `core-sdk.md` in the shared `gravity-android-project` skill: from 1.0.49 `StartDownload` means a forced update only.
- Mention the crash fix and the fewer `StartDownload` events in the 1.0.49 release notes.
- Archive the change once it is reviewed.
