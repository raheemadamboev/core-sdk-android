# Proposal

## Why

`UpdateManagerImp` can crash an app, start a flexible update again that is already running or finished, and lose the announcement of a finished download. All of it was reproduced on the Pixel 9a. Five apps handle its events the same way, and version 1.0.49 is not released yet and already makes them rebuild, so the fixes can ship with it.

## What Changes

**Crash**

- Starting an update no longer crashes the app when the screen that asked for it is gone by the time Google Play answers. The update is offered again on the next check.

**Wrong events**

- `StartDownload` is sent only for an interrupted forced update. Today every update in progress sends it, so a user who returns to the app during or after a flexible download gets the update started again.
- An update in progress keeps the kind it was started with. Today the kind is read from the release priority, which Google Play defines only while an update is available. When Play leaves it out, a forced update resumes as an optional one.
- A flexible download that was started before the app was restarted is announced when it finishes, and not only on the check after that.

**Lost and false events**

- `Available` and `Downloaded` count as announced only when the app received them. Today they are marked as announced even when nothing was listening, and never come again on that instance.
- `Downloaded` is sent only after Google Play confirms it. Today any app on the device can trigger it with a broadcast.

No public type or signature changes.

## Capabilities

### New Capabilities

- `update`: how the library finds an app update on Google Play, which kind it is, what it announces to the app and when, and how it starts and resumes the update. Part of it describes behavior that stays as it is, because no spec covers updates yet.

### Modified Capabilities

None.

## Impact

- **Code:** `UpdateManagerImp.kt`, the KDoc in `UpdateManager.kt`, and the device tests in `UpdateManagerImpTest.kt`.
- **Apps:** QuizSearch, EnglishGrammarTests, ToDo, Notepad and KichkinaShahzoda need no code change for this. They get fewer `StartDownload` events, and `Downloaded` arrives one Play request later.
- **Sibling libraries:** no rebuild because of this change.
- **Docs:** the shared `gravity-android-project` skill describes the update events in `core-sdk.md`.
- **Handoff notes:** covers `update-monitor-restarts-flexible-update.md`, `update-launch-crashes-after-activity-is-gone.md` and `update-listener-trusts-any-install-broadcast.md`. `001-update-downloaded-dialog-lost-in-background.md` is a separate bug in two apps, and its notes are in their repos.
