# Design

## Context

See `proposal.md` for the motivation. These facts shape the approach:

- **`getNightMode()` returns the setting.** Its values are no, yes, automatic and custom. Android computes the real state in `UiModeManagerService` from that setting, the schedule, battery saver and an internal override called attention mode. It then sends the result to every app in the configuration.
- **`Resources.getSystem()` holds what Android sent.** Android updates it with each configuration it sends to the process, before the app's own resources. A theme that the app applies itself, with AppCompat's `setDefaultNightMode()`, Compose or `createConfigurationContext()`, never reaches it.
- **`setApplicationNightMode()` is different.** Android stores that choice for the package and puts it into the configuration of the whole process, so `Resources.getSystem()` has it too.

A throwaway app on the Pixel 9a (Android 17) logged the current code and the new one side by side while the real settings of the phone changed. The new code was right in every state from the table in `proposal.md`, and also with the dark theme on or off, outside the hours of a schedule, and before Android applied one. The app changed its own resources in place, as AppCompat does, but AppCompat itself was not run. Other Android versions were only checked in the AOSP source: 8 to 14 and 16 compute the state in the same place.

## Goals / Non-Goals

**Goals:**

- The right answer without a new permission, a listener or a hidden API.
- No change to the signature.

**Non-Goals:**

- Announcing when the system switches between light and dark.
- Finding the state of the system behind `setApplicationNightMode()`.
- The night mode of an extra display. Android 17 can give every display except the main one its own; the function answers for the system as a whole, and `isDarkMode()` for the context on that display.

## Decisions

### Read the configuration of the system resources

`isSystemInDarkMode()` checks the night bits of `Resources.getSystem().configuration.uiMode`, the same way `isDarkMode()` checks those of its context.

*Alternatives:*

- *Remove the function.* Nothing calls it, but `isDarkMode()` cannot replace it once an app chooses its own theme.
- *Compute the schedule.* `UiModeManager` offers the custom hours, but not sunset, bedtime, a schedule the user paused, or battery saver.
- *Use the configuration of the application context.* It follows a theme that the app applies to its own resources.
- *Read `ui_night_mode_last_computed` from the secure settings.* It is hidden, not marked as readable for apps, and leaves battery saver out.
- *Combine it with `getNightMode()`.* That would only help after `setApplicationNightMode()`, and the app cannot ask whether that is in effect. In every other case it brings the old mistakes back.

### Keep the `Context` receiver

The new code does not need a context. The receiver stays anyway: compiled callers keep working, and the function still sits next to `isDarkMode()`. It gets `@Suppress("UnusedReceiverParameter")`.

*Alternative:* a function without a receiver. That is more honest, but it breaks the signature for no gain to the caller.

### Test with the real settings of the phone

The current test repeats the comparison from the code, so it cannot fail. The new tests change the settings with `cmd uimode` and `cmd power` through `UiAutomation`, and restore them after each test.

- **Dark with a schedule:** set `yes`, wait until the system is dark, then set `custom_schedule`. While the screen is on, Android waits for it to turn off before it applies a schedule, so the system stays dark at any time of the day. The current code returned false here on the Pixel 9a. The light case starts from `no` instead.
- **Waiting:** the configuration arrives a moment after the command, so the tests poll with a timeout, as `ActivityExtensionTest` does.
- **Battery saver:** it does not start while the phone charges, so the test calls `dumpsys battery unplug` first and `dumpsys battery reset` afterwards.
- **Versions:** `custom_schedule` exists from Android 13, so those tests are skipped on older versions.

Two cases stay without an automated test, because both need more than the settings: attention mode is a hidden test API, and `setApplicationNightMode()` would leave the choice stored for the test app if the test stopped halfway. Both were checked by hand on the Pixel 9a.

## Risks / Trade-offs

- [An app calls `setApplicationNightMode()` and gets its own choice back] → No Gravity app does, and the KDoc says so.
- [The configuration arrives a moment after the change] → A call right after a change can still return the old state. The screen of the app changes at the same moment, so the two agree.
- [The test process has no activity, unlike the throwaway app, and might not receive the configuration] → Not tried yet. If it does not arrive, the tests launch `TestActivity` in `@BeforeEach`.
- [A test run that is killed leaves the phone in dark mode, in battery saver or with a faked battery] → Only the Pixel 9a and emulators run these tests, and both are for development.
- [A phone maker changes how battery saver works] → The function reports whatever state Android sends. Only the battery saver test depends on it, and it runs on a Pixel.

## Migration Plan

Release with 1.0.49. Nothing is stored, so an app can go back to an older version as far as this change is concerned.
