# Design

## Context

See `proposal.md` for the motivation and `specs/review/spec.md` for the review behavior. These facts shape the approach. All of them were checked on 2026-12-21 in a trial copy of commit `84967b3` with AGP 9.5.3, Kotlin 2.5.0 and the Pixel 9a on Android 17:

- Kover measures only local tests. It has no support for instrumented tests on a device.
- With `enableUnitTestCoverage` and `enableAndroidTestCoverage` on the debug build type, AGP writes JaCoCo data for `testDebugUnitTest` (an `.exec` file) and `connectedDebugAndroidTest` (an `.ec` file in a folder named after the device, such as `Pixel 9a - 17`). The JUnit 5 instrumented tests of `android-junit5` report coverage like any other.
- One Gradle `JacocoReport` task merged both files into one report: 197 of 715 lines, with `ColorUtil` covered on the phone next to `Result` covered on the JVM.
- AGP's `testAllSuites` (behind `android.experimental.reportAggregationSupport`) merged only test results on 9.5.3. Its coverage folder stayed empty.
- JaCoCo marks the body of every Kotlin `inline` function as missed, even when tests call it, because each caller gets its own copy. That is 26 lines: `map`, `onResult`, `onFailure` and `onSuccess` in `Result`, the six `get…Compat` extensions of `Bundle` and `Intent`, and `ifNullOrBlank`. `fold` counts as covered, because `toBasic()` in the same file inlines it.
- The closing lines of interface functions with default arguments in `Preferences` and `ReviewManager` stay missed too, 5 lines. Only the `DefaultImpls` classes contain them, which Kotlin generates for callers compiled before interfaces had default methods; current Kotlin code calls the interface's own `$default` method.
- JaCoCo counts 715 lines where Kover counted 607, because it counts every line of a multi-line expression. Today's tests reach about 25%.
- Gradle's `jacoco` plugin brings JaCoCo 0.8.15, AGP uses 0.8.14. The merge worked, but the versions differ.
- With coverage on, `android-junit5` prints a warning on every build: its own JaCoCo task is deprecated on AGP 9.
- With built-in Kotlin, the debug classes are in `build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes`.
- The release AAR was byte-identical with and without JaCoCo, and the JitPack command ran no coverage or device task.
- On the JVM, `Build.VERSION.SDK_INT` is 0, so every `BuildUtil` check returns false. On the Pixel 9a every check up to API 37 returns true.
- Google's `FakeAppUpdateManager` and `FakeReviewManager` call `PendingIntent.getBroadcast` and `Context.registerReceiver`, so they run on a device, not on the JVM.
- `Result.toString()` never runs. `Success` and `Error` have their own generated `toString()` without a `super` call, and `Result` is sealed. A test that called `toString()` on both got `Success(data=1)` and `Error(error=Server)` while `Result.toString()` stayed missed.
- The library's instrumented tests run inside their own test APK, so `src/androidTest` brings its own manifest and resources.
- With `testFixtures { enable = true }`, AGP publishes an extra `core-sdk-android-<version>-test-fixtures.aar` and two fixture variants in the `.module` file. Skipping `releaseTestFixturesVariantReleaseApiPublication` and `releaseTestFixturesVariantReleaseRuntimePublication` in the `release` component brings the published files back to the usual five and the `.module` back to four variants. The fixtures AAR is still built in `build/outputs/aar`, unpublished.
- A fake in `src/testFixtures` ran in a JVM test and in a device test on the Pixel, and could read an `internal` declaration of the library.

```
src/test (JVM, JUnit 5)                     src/androidTest (Pixel 9a, JUnit 5)
  testDebugUnitTest                           connectedDebugAndroidTest
        |                                               |
  testDebugUnitTest.exec                      <device>/coverage.ec
        +-----------------------+-----------------------+
                                v
              merged report  (debug classes, BuildConfig excluded)
                                |
                                v
              verification: line coverage >= 85%, else the build fails
```

## Goals / Non-Goals

**Goals:**

- At least 85% line coverage of the merged report, with nothing excluded but `BuildConfig`.
- Each class tested where it can run: on the JVM when it does not need Android, on the Pixel 9a when it does.
- Tests that guard the stored-data rules in `CLAUDE.md`: the order of `GeneralError`, the `ReviewPreferences` keys, the DataStore file names and the Keystore aliases.

**Non-Goals:**

- Robolectric, mocking libraries, or any test library beyond the instrumented JUnit 5 stack of `gravity-android-testing`.
- Running coverage in `check`, in CI or on JitPack.
- Removing `inline` from public functions to suit JaCoCo.
- Testing on other devices or API levels. Branches for older Android versions stay missed in the Android classes.
- `Clock` anywhere but `ReviewManagerImp`. `LocalDate.isToday` and `isYesterday` stay on `LocalDate.now()`; extension properties cannot take a clock.
- Updating the shared `gravity-*` skills.

## Decisions

### JaCoCo from AGP replaces Kover

AGP's own JaCoCo is the only tool here that measures instrumented tests. Kover goes entirely, with its plugin, catalog entries and report block, and with it the Gradle 10 warning in `CLAUDE.md`.

*Alternatives:* Kover for local tests plus AGP's JaCoCo for the phone, which gives two numbers and no total; Robolectric, which Raheem ruled out; excluding the Android classes from Kover, which the change `add-kover-coverage` rejected because it makes the number look better than it is.

### Our own merge and verification tasks

`CoreSDKAndroid/build.gradle.kts` registers two tasks:

- `createDebugCombinedCoverageReport`, a `JacocoReport`, writes HTML and XML from the `.exec` of `testDebugUnitTest` and every `.ec` under the connected coverage folder. It takes the debug classes from AGP's variant API (`ScopedArtifact.CLASSES`) instead of a hard-coded folder, excludes `BuildConfig`, and reads sources from `src/main/java`. It depends on both test tasks: `executionData(task)` only orders the report after a task, so without the dependency a clean build merged the device data alone.
- `verifyDebugCombinedCoverage`, a `JacocoCoverageVerification` on the same inputs, fails below 0.85 of covered lines.

Both depend on `testDebugUnitTest` and `connectedDebugAndroidTest`, so one command runs every test and checks the result. With several devices attached, `ANDROID_SERIAL` picks the Pixel 9a. A catalog version `jacoco` sets both `android.testCoverage.jacocoVersion` and the `jacoco` plugin's `toolVersion`. The JaCoCo task of `android-junit5` is switched off, which also removes its warning.

*Alternatives:* `testAllSuites`, which is experimental and merged no coverage in the trial; the `jacocoTestReport` task of `android-junit5`, which is deprecated on AGP 9.

### The 85% check stays out of `check`

`check` and `testDebugUnitTest` keep working without a phone. The verification task is a step before each release, next to the JitPack command in `CLAUDE.md`. The repo has no CI to run it, which is why `add-kover-coverage` left the minimum out.

### Where each test runs

| On the JVM (`src/test`) | On the Pixel 9a (`src/androidTest`) |
| --- | --- |
| `result`, including the order of `GeneralError` | `android`: Context, Bundle, Intent and AlarmManager extensions, `ColorUtil`, `SizeUtil`, `BuildUtil` |
| `serialization`, `collection` | `android`: Activity extensions, with a test activity |
| `coroutine`: `withReentrantLock`, `safelyResume`, every `DispatcherProvider` | `connect`, `settings`, `permission`, `notification` |
| `time` | `update`: `UpdateManagerImp` with `FakeAppUpdateManager` |
| String and number extensions | `review`: `review()` with `FakeReviewManager` |
| `UpdateManager.Type` | `preferences`: `PreferencesStores.create` and its file names, the public `PreferencesImp` constructor, `KeystoreAead`, `LegacyDecryptorImp` |
| `review`: `monitor`, `remindLater`, `deny`, the `ReviewPreferences` keys | |
| `preferences` (existing tests) | |

Fakes and shared test helpers live in `src/testFixtures`, as the next decision explains, and follow `gravity-android-testing` otherwise.

### Fakes live in testFixtures and stay out of the publication

`testFixtures { enable = true }` gives `src/test` and `src/androidTest` one place for fakes, as in Gravity apps. The review fakes need it: the JVM tests of `monitor` and the device tests of `review()` use the same ones.

- Every fake and shared test helper goes to `src/testFixtures/kotlin`, in the package of the class it serves. The existing `FakeAead`, `FakeDataStore`, `FakeLegacyDecryptor` and `PreferencesTestStores` move there from `src/test`.
- The fixtures see the library's own classes, `internal` ones included, but not its dependencies. What the fakes compile against (DataStore, Tink, coroutines, Play review) is added with `testFixturesImplementation`.
- An `afterEvaluate` block in `CoreSDKAndroid/build.gradle.kts` skips the two fixture variants of the `release` component, so nothing of the fixtures is published. It looks them up by name: if AGP renames them, the lookup fails and the build stops instead of publishing fixtures.

*Alternatives:* one source folder added to both test source sets, which also works and is never published, but is a pattern no other Gravity project uses and compiles every fake twice; fakes in `src/test` with copies in `src/androidTest`, which duplicates them.

### Play clients behind internal constructors

`UpdateManagerImp` gets `internal constructor(dispatcher, manager: AppUpdateManager)`, and `ReviewManagerImp` gets `internal constructor(preferences, dispatcher, clock, manager: ReviewManager)` with Play's `ReviewManager`. The public constructors build the Play client from the `Context` and call them, the same pattern as `PreferencesImp` and its stores.

- On the phone, tests pass Google's fakes. `FakeAppUpdateManager` simulates availability, priority, download progress and install state, and calls the registered listener. `FakeReviewManager` provides a review flow that succeeds.
- `FakeAppUpdateManager` never reports `UpdateAvailability.UNKNOWN`, and `AppUpdateInfo` can only be built through Play's obfuscated factory, so the unknown case stays untested. It shares its line and its early return with "no update", which the tests cover.
- A fake of Play's `ReviewManager` in `src/testFixtures`, whose requests fail with `ReviewException`, serves the JVM tests of `monitor`, which never reach it, and the device test of a failed review flow.

*Alternative:* an internal interface of our own in front of each Play client. It moves more logic onto the JVM, but adds production code that only tests need, and Google's fakes cover the real calls.

### `ReviewManagerImp` counts 24-hour periods with an injected `Clock`

The public constructor becomes `ReviewManagerImp(preferences, dispatcher, clock: Clock, context)`, with `kotlin.time.Clock`, stable since Kotlin 2.3.

- Moments are stored as `clock.now().toEpochMilliseconds()`, under the same keys and with the same Long type, so stored state from earlier releases reads back as before.
- A wait has passed when `clock.now() - Instant.fromEpochMilliseconds(stored) >= installDays.days`, and likewise for the reminder interval.
- When no first launch is stored yet, the current moment is stored and the elapsed time is zero, as today.
- `TimeUtil`, `LocalDate` and `ChronoUnit` leave the class. The KDoc of `ReviewManager.monitor` and `ReviewManagerImp` says "24-hour periods".
- Tests pass a `FakeClock` like the one in `gravity-android-testing`, in the `review` package of `src/testFixtures`.

*Alternatives:* keep `System.currentTimeMillis()` and `LocalDate.now()` and seed dates relative to today, which breaks the Clock rule and keeps the midnight bug; inject a `Clock` but keep counting calendar dates, which keeps the bug and makes tests depend on the machine's time zone; a default `clock = Clock.System`, which spares apps a provider but hides the dependency from Hilt, against the Gravity rule that classes take their `Clock` from the constructor.

### Launches on the phone are caught, not performed

`ConnectUtil`, the settings extensions, `safelyStartActivity` and `review()`'s fallback start real activities. Tests register an `Instrumentation.ActivityMonitor` that blocks, check the intent it caught (action, data, chooser), and nothing opens. No `espresso-intents`.

### Device test setup

- `src/androidTest/AndroidManifest.xml` declares `POST_NOTIFICATIONS` and an empty test activity for the Activity extensions, launched with `ActivityScenario`.
- `src/androidTest/res` holds a small drawable and a raw file for `NotificationManager` and the resource-by-name extensions.
- Runtime permissions are granted with `UiAutomation.grantRuntimePermission`, since `GrantPermissionRule` is a JUnit 4 rule. AGP installs the test APK with `-g`, so every declared permission starts granted, and a normal revoke kills the test process. The `NotificationManager` tests without `POST_NOTIFICATIONS` therefore take it away with Android's hidden test API `PermissionManager.revokePostNotificationPermissionWithoutKillForTest`, through reflection and the shell's permission identity, and skip themselves below Android 13.
- Keystore tests use the real Android Keystore of the test APK. `LegacyDecryptorImp` is checked against a value that the test encrypts with an AES-CBC-PKCS7 key under the alias `secret`, built the way old releases built it. Tests delete their aliases and notifications afterwards.

### `Result.toString()` is removed

It never runs, so its lines could never be covered. Output does not change, and compiled callers keep working: a call on a `Result` resolves to `Any.toString()` and dispatches to the generated method of `Success` or `Error`.

### Expected result

| | JaCoCo lines |
| --- | --- |
| Total after removing `Result.toString()` | 711 |
| 85% means at least | 605 covered, 106 missed |
| Inline function bodies | 29 missed |
| Branches for Android 12 and older that never run on Android 17 | about 6 missed |
| Error paths that are hard to reach | about 10 missed |
| **Expected** | **about 45 missed, about 94%** |

Measured on the Pixel 9a with Android 17: 36 of 719 lines missed, 95.0%. 26 are inline bodies, 5 are `DefaultImpls` lines and 5 are branches for older Android versions. Every error path has a test.

## Risks / Trade-offs

- [The 26 inline lines and the 5 `DefaultImpls` lines can never be covered] → Accepted; they fit in the budget. They are listed in `CLAUDE.md` so nobody hunts for them.
- [The number depends on the phone: another Android version runs other branches] → `CLAUDE.md` names the Pixel 9a as the device the number comes from, and `ANDROID_SERIAL` picks it.
- [The merge task leans on AGP output paths, and the `.ec` folder carries the device name] → Classes come from the variant API, `.ec` files from a pattern below the connected coverage folder. If a test run writes no data, the report counts nothing as covered and the verification fails instead of passing quietly.
- [Fakes could reach apps through JitPack if the skip rule stopped working] → The rule looks the variants up by name, so a rename stops the build; task 7.3 checks that the JitPack output has no `-test-fixtures` file and no fixture variant in the `.module`.
- [DataStore allows one instance per file in a process, and all device tests share one process] → Only one device test class opens the real DataStore files, through a single shared instance.
- [Tests on the phone leave traces: notifications, Keystore keys, files, launched activities] → Everything stays inside the test APK's own data, which AGP uninstalls after the run; tests clean up as they go, and launches are blocked.
- [Keyboard and transition calls give no reliable state to check] → Tests check what the window reports reliably and only run the rest.
- [The review prompt can appear up to almost a day later than before] → Stated in the spec and in the 1.0.49 release notes.

## Migration Plan

- No stored data moves.
- Apps that move to 1.0.49 add a `Clock` provider, `Clock.System` bound to `Clock`, and pass it to `ReviewManagerImp`.
- Rollback is a revert of the change. The Kover setup comes back with it.
