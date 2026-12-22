# Design

## Context

See `proposal.md` for the motivation. These facts shape the approach:

- **One instance per process.** Every app provides `UpdateManager` as a `@Singleton` and calls `monitor()` on every `ON_RESUME`. The two "notified" flags therefore live as long as the process, longer than any ViewModel that collects `event`. No app calls `stop()`.
- **Events can be dropped.** `event` is a rendezvous `Channel`, so `trySend` fails when no collector is waiting. The result is ignored today, and the flag is set anyway.
- **The priority is not always there.** Google's reference defines `updatePriority()` only while `updateAvailability()` is `UPDATE_AVAILABLE`. The Play client fills in 0 when Play leaves it out, and 0 maps to `Type.Optional`. `AppUpdateInfo` has no field for the kind of a running update.
- **The launcher can be gone.** `ActivityResultRegistry` throws an `IllegalStateException` for an unregistered launcher. That happens after the activity is destroyed, and in Compose already when the composable that remembered the launcher leaves the composition, so opening another screen is enough.
- **The receiver is Google's.** Play registers it as exported and without a permission, and its action is not a protected broadcast on Android 17. The library can only choose not to believe it.

Six device tests that state the correct behavior were run in a scratch copy on the Pixel 9a against the current code. All six failed: a check after and during a flexible download, a download that ends without a collector, a forced update resumed without a priority, an unregistered launcher, and a forged broadcast. The fix itself has not been tried.

What `monitor()` does after this change:

```
                      ask Google Play
                             |
      +----------------+-----+----------+--------------------+
      |                |                |                    |
  DOWNLOADED       no update     UPDATE_AVAILABLE       in progress
      |                |                |                    |
      v                v                v              kind of update?
  Downloaded,       nothing      Available(type),       |          |
  once                           optional once       Forced     Optional
                                                        |          |
                                                        v          v
                                                  StartDownload  follow the
                                                                 download
```

## Goals / Non-Goals

**Goals:**

- One place that decides about `Downloaded`, used by the listener and by `monitor()`.
- No change to the public API or to how apps construct the class.

**Non-Goals:**

- Announcing a downloaded update on every resume, as Google's sample does. Once per process has been the behavior since 1.0.6.
- Remembering the kind of an update across restarts of the app.
- Fixing how apps show the events. QuizSearch and EnglishGrammarTests lose the dialog when it arrives in the background; `.handoff/001-update-downloaded-dialog-lost-in-background.md` in both apps' repos covers that.

## Decisions

### Remember the kind of the update that was started

`UpdateManagerImp` keeps the `Type` it last started. For an update in progress, both `monitor()` and `downloadAppUpdate()` use that type, and fall back to the reported priority only when this process has not started one. An unknown priority reads as 0, so it means `Optional`: `monitor()` then stays quiet.

Staying quiet is the safe side. Google's guide says that an immediate update keeps downloading and installing in the background when the user closes the app. If it fails, Play reports it as available again, and the app offers it again.

*Alternatives:*

- *Use only the priority,* as the handoff note proposed. It relies on a value that Play does not define at that moment.
- *Store the type in `Preferences`.* It would also survive a restart, but `UpdateManagerImp` would need `Preferences` in its constructor, and a stored type can outlive its update. Worth it only if Play turns out not to report the priority.
- *Ask `isUpdateTypeAllowed()`.* The reference does not say what it returns during an update.

### Treat the listener as a hint

When the listener reports `DOWNLOADED`, the library requests `appUpdateInfo` and announces `Downloaded` only if `installStatus()` says the same. If the request fails, nothing is announced, no flag is set, and the next `monitor()` finds the finished download.

*Alternative:* keep trusting the listener. A forged event does little harm, because Play decides what `completeUpdate()` installs. But it asks the user to restart for nothing, and once `monitor()` stays quiet after `Downloaded`, it would also hide the real one.

### Set a flag only when the event was delivered

Both flags are set when `trySend` succeeded. An event that nobody received comes again on the next `monitor()`.

*Alternative:* a buffered or conflated channel, or a `StateFlow`. A buffered `StartDownload` or `Available` could reach a later screen when it is no longer true. The next check gives a fresh answer instead.

### Stop after a finished download

`monitor()` returns after `DOWNLOADED` whether or not it was announced before, and never falls through to the availability check.

### Follow a running optional download from `monitor()`

When `monitor()` finds an optional update in progress, it registers the listener. Play keeps listeners in a set, so registering twice changes nothing. A process that did not start the download then announces its end too. This also means that a check after `stop()` follows the download again, which the KDoc has to say.

### Launch first, then follow

`downloadAppUpdate()` starts the flow and registers the listener only when Play reports that the flow started. Both run in the same block on the main thread, where Play also delivers its broadcasts, so no state can be missed in between and a failed launch leaves nothing to unregister.

- **The launcher is gone:** the `IllegalStateException` is caught and logged with Timber, and the flag for the optional update is reset, so the next `monitor()` offers it again.
- **Play refuses the flow** (`startUpdateFlowForResult` returns false): logged, but the flag stays. Offering an update on every resume that Play does not let the user start would only annoy.

The `try` covers only the call to Play. `CancellationException` is an `IllegalStateException` too, so a wider one would swallow the cancellation of the coroutine.

*Alternative:* check the lifecycle before launching. The library gets only a launcher, which has no public way to ask whether it is still registered.

### Keep the state on the main thread

The flags and the started type are read and written only on `dispatcher.main`, after the request to Play has returned. The listener and several `monitor()` calls can finish at the same time, and today they touch the flags from different threads. With one thread and no suspension between reading a flag, sending and setting it, an event cannot be sent twice.

*Alternative:* a `Mutex`. It works as well, but the launch needs the main thread anyway.

## Risks / Trade-offs

- [A forced update is not resumed after a restart, if Play reports no priority] → Play goes on by itself, and offers it again if it fails. The check before the release shows whether Play reports the priority.
- [Play announces a finished download before its own info says so, and the event waits for the next resume] → Not known for real Play; Google's fake updates both together. The same check covers it. If it happens, ask Play again after a short delay.
- [`Downloaded` arrives later, after one more request] → The request goes to the Play Store app on the device, and the user is not waiting for it.
- [Apps rely on the extra `StartDownload` events] → None does. All five answer them only by calling `downloadAppUpdate()`.
- [The tests use Google's fake, which may differ from Play] → The fix uses only what the reference and the guide describe, and treats the rest as unknown.

## Migration Plan

Release with 1.0.49. No stored data changes, so an app can go back to an older version as far as this change is concerned.
