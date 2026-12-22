# Proposal

## Why

`BuildUtil` has checks for the Android 17 minor releases (API 37.1 and 37.2), but none for Android 16 QPR2 (API 36.1), the first minor release and the only one before 37. It added 435 APIs, more than 37.1, and apps that call one now have to write the `SDK_INT_FULL` comparison and its API 36 guard themselves. Version 1.0.49 is not released yet, so the check can ship with the other new ones.

## What Changes

- `BuildUtil` gets `atLeast36Minor1()`, which tells whether the device runs API 36.1 or newer, and which Android Lint treats as a guard for API 36.1.
- `atLeast37Minor1()` and `atLeast37Minor2()` guard their `SDK_INT_FULL` comparison with `atLeast37()` instead of `atLeast36()`, so each minor check first checks its own major release. Their results do not change: on API 36, `SDK_INT_FULL` is already below 37.1. This was done before the change was proposed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-version-checks`: adds a check for API 36.1, next to the checks for 37.1 and 37.2.

## Impact

- **Code:** `BuildUtil.kt` and its device test `BuildUtilTest.kt`.
- **Public API:** one function is added; nothing is changed or removed, so the sibling libraries need no rebuild.
- **Docs:** the `BuildUtil` line of `core-sdk.md` in the shared `gravity-android-project` skill lists the checks, so it needs the new one.
