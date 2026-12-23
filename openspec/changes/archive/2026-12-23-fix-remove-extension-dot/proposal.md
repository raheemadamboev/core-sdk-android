# Proposal

## Why

`String.removeExtension()` keeps the dot when a space follows it: `notes. txt` becomes `notes.` instead of `notes`. The drawable and raw resource lookups use it, so they return 0 for `ic_test. png` although the drawable exists. File names that users type or download can look like this.

## What Changes

- `removeExtension()` removes everything from the last dot on, whatever spaces or tabs stand between the dot and the extension.
- `getDrawableResourceIdFromName()`, `getRawResourceIdFromName()` and `getDrawableFromName()` find the resource for such names.
- Every other text gives the same result as before. That includes a space before the dot, which stays: `notes .txt` becomes `notes ` with the space at the end.

## Capabilities

### New Capabilities

- `file-names`: what the library reads from the name of a file. This change specifies only the name without its extension, and the resource lookups that use it.

### Modified Capabilities

None.

## Impact

- **Code:** `StringExtension.kt`, `StringExtensionTest.kt` and `ContextExtensionTest.kt` in the `android` package.
- **API:** no signature changes. The wrong result has been there since 1.0.47. No project in `~/Gravity/projects` calls these functions, apart from the tests of this library.
- **Dependencies:** none.
- **Docs:** the KDoc of these functions and their rows in `core-sdk.md` of the `gravity-android-project` skill already describe the fixed behavior.
