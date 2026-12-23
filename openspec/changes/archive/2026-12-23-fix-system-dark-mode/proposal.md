# Proposal

## Why

`Context.isSystemInDarkMode()` returns the dark theme setting, not whether the system is dark. On the Pixel 9a it returned false while a schedule or battery saver kept the system dark. No app uses the function yet and 1.0.49 is not released, so the fix can ship with it.

## What Changes

- `isSystemInDarkMode()` returns whether the system is dark right now. Today it is wrong in these cases, all reproduced on the Pixel 9a:

  | Phone | System is | Returns today |
  | --- | --- | --- |
  | Schedule, inside its hours | dark | false |
  | Dark theme off, battery saver on | dark | false |
  | Dark theme off, Android's internal attention mode forces dark | dark | false |
  | Dark theme on, Android's internal attention mode forces light | light | true |

- A theme that the app chooses for itself still does not change the result, with one exception: after `UiModeManager.setApplicationNightMode()` (Android 12 and newer) the function returns the app's choice. Today it returns the system setting there. Android gives such an app no public way to read the state of the system.
- The KDoc says what the function returns now, and names that exception.

The name and the signature stay the same.

## Capabilities

### New Capabilities

- `dark-mode`: how an app finds out whether the system is dark, and whether its own screen is. The second part describes `isDarkMode()`, which stays as it is, because no spec covers it yet.

### Modified Capabilities

None.

## Impact

- **Code:** `isSystemInDarkMode()` in `ContextExtension.kt`, and its device tests in `ContextExtensionTest.kt`.
- **Apps and sibling libraries:** none calls the function, and none calls `setApplicationNightMode()`. KichkinaShahzoda uses `isDarkMode()`, which does not change.
- **Docs:** the shared `gravity-android-project` skill lists the function in `core-sdk.md`.
- **Handoff notes:** covers `001-system-dark-mode-ignores-schedule.md`.
