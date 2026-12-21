# Proposal

## Why

Only the `preferences` package has tests, and the coverage report shows 23% of lines (141 of 607 in Kover). The rest of the library, which every Gravity app and the sibling libraries use, changes without a test to catch a mistake. Most of the untested code needs Android, which local tests cannot run and Kover cannot measure on a device.

Version 1.0.49 is not released yet. `ReviewManagerImp` is new in it, so the one constructor change this work needs reaches apps together with the other 1.0.49 changes, not in a release of its own.

## What Changes

**Coverage**

- AGP's built-in JaCoCo replaces Kover. It measures the local unit tests and the instrumented tests on a phone, and one report merges both.
- A verification task fails when line coverage of the merged report is below 85%. It is not part of `check`, because the instrumented half needs a phone attached.
- Nothing is excluded from the report except the generated `BuildConfig`, as before.

**Tests**

- Local JUnit 5 tests for everything that runs on the JVM: `result`, `serialization`, `time`, `coroutine`, `collection`, the dispatcher providers, the string and number extensions, and the logic of `ReviewManagerImp`.
- Instrumented JUnit 5 tests on the Pixel 9a for everything that needs Android: the `android`, `connect`, `notification`, `permission` and `settings` packages, `UpdateManagerImp`, `ReviewManagerImp.review`, the Keystore classes of `preferences`, and the `Activity` extensions, which launch a test activity.

**Review prompt**

- **BREAKING** (for code written against the unreleased 1.0.49 only): `ReviewManagerImp(preferences, dispatcher, context)` becomes `ReviewManagerImp(preferences, dispatcher, clock, context)`, with a `kotlin.time.Clock`.
- The install wait and the reminder interval count 24-hour periods instead of calendar dates. Today "remind me later" with an interval of one day can come back one minute later, when midnight falls in between.
- The stored review state keeps its keys and types, so counts and dates from earlier releases carry on.

**Smaller changes**

- `UpdateManagerImp` and `ReviewManagerImp` get internal constructors that take the Play client, so tests can pass Google's fakes.
- `Result.toString()` is removed. It never runs, because `Success` and `Error` are data classes with their own `toString()`.

## Capabilities

### New Capabilities

- `review`: when the library asks the user for an in-app review, how it counts launches and waiting time, and what happens after the user reviews, declines or postpones.

### Modified Capabilities

None. The coverage setup is build tooling, and the other changes keep the behavior that `preferences`, `sdk-version-checks` and `library-distribution` describe.

## Impact

- **Build files:** `gradle/libs.versions.toml`, `build.gradle.kts`, `gradle.properties` if a setting is needed, and `CoreSDKAndroid/build.gradle.kts`. Kover and its catalog entries go; the instrumentation runner, the `androidTest` dependencies, the JaCoCo tasks, test fixtures with their `testFixturesImplementation` dependencies, and a rule that keeps the fixtures out of the publication come in.
- **Code:** `ReviewManagerImp.kt` and `ReviewManager.kt` (time and KDoc), `UpdateManagerImp.kt` (internal constructor), `Result.kt` (dead `toString()`). New tests in `src/test` and a new `src/androidTest` with a test manifest and test resources. Fakes live in a new `src/testFixtures`, which both test sets use; the existing preferences fakes move there from `src/test`.
- **Public API:** the `clock` parameter of `ReviewManagerImp` and the removed `Result.toString()` override. Removing the override changes no output and keeps compiled callers working, because calls on a `Result` still reach the generated `toString()` of `Success` and `Error`.
- **Consumers:** QuizSearch, EnglishGrammarTests, ToDo, Notepad and KichkinaShahzoda construct the review manager in their Hilt `ApplicationModule`, and the `core-sdk-compose` demo app constructs it in `MainActivity`. None of them provides a `Clock` yet, so each adds one when it moves to 1.0.49.
- **Behavior:** an app can ask for a review up to almost a day later than before, when the stored moment was late in the evening. No stored value moves.
- **Publishing:** none. In a trial copy, the release AAR was byte-identical with JaCoCo enabled, and the JitPack command ran no coverage or device task. Test fixtures would add a `-test-fixtures` AAR to the publication; with their two variants skipped, the published files were the usual five.
- **Docs:** `CLAUDE.md` (commands, coverage, test setup, the `ReviewManagerImp` constructor). The shared skills describe the `ReviewManagerImp` constructor and Kover; Raheem updates them in a separate session.
