# Proposal

## Why

About 50 declarations of the library have no KDoc, and many existing comments break the current `gravity-kdoc` conventions: they repeat their tags, explain the code instead of the behavior, or are wrong. Apps see these comments in the IDE, because the library ships its sources, so 1.0.49 is a good moment to fix them.

## What Changes

**Write the missing comments**

- Every non-private function, class, object and interface gets KDoc, with a tag for each parameter and `@return`. Most of the gaps are in `android`, `coroutine`, `result`, `notification` and `preferences`.
- Properties, constants and enum values get it only where the name leaves something open: `CoreJson`, the members of `PreferencesKey`, three keys of `ReviewPreferences`, and the path of Gravity's Play Store page.

**Correct what is wrong or missing**

- `setLightBars()` and the five functions like it say "light content (dark icons)", which contradicts itself.
- The sample on `overridePost34EnterTransition()` does not compile.
- `setLocale()` and `changeLocale()` do not say that they also change the default locale of the whole app.
- `isSystemInDarkMode()` does not say that it returns false when dark mode follows a schedule.
- `ReviewManager.review()` does not say that it ends all later questions. Only the KDoc of `ReviewManagerImp` does, and apps read the interface.
- The getters of `Preferences` do not say that they can repeat a value, or that they end after a failed read.

**Shorten the rest**

- Comments that say a fact twice, run longer than three sentences, describe steps or give advice are rewritten. `GeneralError`, `BuildUtil`, `ConnectUtil` and the three `Imp` classes change the most.

**Remove**

- KDoc that only repeats the name: `Result.isSuccess`, `Result.isFailure`, `LocalDate.isToday`, `LocalDate.isYesterday`.
- KDoc on the private `ColorUtil.safelyParseColor()`, whose body explains it.
- Tags for injected dependencies on `PreferencesImp`, `ReviewManagerImp` and `UpdateManagerImp`, and all tags on their secondary constructors.

Only comments change, plus imports that a KDoc link needs. No code, signature or behavior changes.

**Out of scope**

- The sibling libraries.
- Tests, fakes and test fixtures, which never get KDoc. They have none today.
- Bugs found while checking what the comments should say. Two are in `.handoff`: `001-system-dark-mode-ignores-schedule.md` and `002-extracted-content-loses-decimals.md`.

## Capabilities

### New Capabilities

None. The behavior of the library does not change.

### Modified Capabilities

None. `.openspec.yaml` sets `skip_specs: true`.

## Impact

- **Code:** comments in most of the 51 files in `CoreSDKAndroid/src/main`.
- **Public API and binaries:** no changes, so no app or sibling library needs a rebuild for this.
- **Published files:** the sources JAR and the javadoc JAR carry the new comments.
