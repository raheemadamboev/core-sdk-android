# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A single-module Android library, `:CoreSDKAndroid` (namespace `xyz.teamgravity.coresdkandroid`): the extensions, utilities and managers that every Gravity app uses. It has no resources and an empty manifest. JitPack publishes it as `com.github.raheemadamboev:core-sdk-android`. The sibling libraries in `~/Gravity/projects/library/` (`core-sdk-compose`, `core-sdk-view`, `core-sdk-network`, `pin-lock-compose`) depend on it, each pinned to its own version through the `gravity-core` entry in its catalog.

## Commands

```bash
./gradlew :CoreSDKAndroid:assembleRelease                   # build the AAR
./gradlew :CoreSDKAndroid:testDebugUnitTest                 # run the unit tests; add --tests '*LegacyMigrationTest' for one class
./gradlew :CoreSDKAndroid:createDebugUnitTestCoverageReport # run the unit tests and write their coverage to CoreSDKAndroid/build/reports/coverage/test/debug/index.html
./gradlew :CoreSDKAndroid:lint                              # lint the debug variant; report in CoreSDKAndroid/build/reports/lint-results-debug.html
./gradlew :CoreSDKAndroid:publishToMavenLocal               # install the current version into ~/.m2, for a consumer that lists mavenLocal()

# Run the device tests on the Pixel 9a. ANDROID_SERIAL picks it when more than one device is attached.
ANDROID_SERIAL=<serial> ./gradlew :CoreSDKAndroid:connectedDebugAndroidTest

# Run the unit tests and the device tests, and write one coverage report of both to
# CoreSDKAndroid/build/reports/jacoco/createDebugCombinedCoverageReport/html/index.html
ANDROID_SERIAL=<serial> ./gradlew :CoreSDKAndroid:createDebugCombinedCoverageReport

# The same tests, failing when they cover less than 85% of the lines. Run it before each release.
ANDROID_SERIAL=<serial> ./gradlew :CoreSDKAndroid:verifyDebugCombinedCoverage

# What JitPack runs for a tag. Use it to reproduce a failed JitPack build.
./gradlew clean -Pgroup=com.github.raheemadamboev -Pversion=<tag> -xtest -xlint assemble publishToMavenLocal
```

Every test is JUnit 5 with AssertK and Turbine, and runs where the code under test can run. Code that does not need Android is tested on the JVM in `src/test/kotlin`; the `android-junit5` plugin switches these tests to the JUnit Platform. Code that needs Android is tested on a device in `src/androidTest/kotlin`, through the same plugin's instrumentation runner (`runnerBuilder` in `defaultConfig`), which needs Android 8.0 or newer. The preferences tests on the JVM run the real DataStore and `AeadSerializer` on temporary files, with fakes for the Android Keystore. The real Keystore is covered by the device tests in `src/androidTest/kotlin/xyz/teamgravity/coresdkandroid/preferences`: `KeystoreAeadTest`, `LegacyDecryptorImpTest`, and `PreferencesImpTest`, which goes through the public constructor and its two files.

The device tests run inside their own test APK, which AGP installs, runs and uninstalls, so `src/androidTest` has its own `AndroidManifest.xml` and resources. AGP installs that APK with `-g`, so every permission its manifest declares starts granted. Tests grant runtime permissions with `UiAutomation`, because `GrantPermissionRule` is a JUnit 4 rule. A normal revoke kills the test process, so the tests without `POST_NOTIFICATIONS` take it away with `PermissionManager.revokePostNotificationPermissionWithoutKillForTest`, Android's hidden test API, through reflection and the shell's permission identity. It works only under instrumentation and on Android 13 or newer, and a new Android release may change it. Activities that the code under test starts are caught by a blocking `Instrumentation.ActivityMonitor`, so nothing opens on the screen. A test that needs an activity of its own launches `TestActivity` with `ActivityScenario` in `@BeforeEach`, never in a property: JUnit 5 creates the test instance before the runner reports the test as started, and the runner finishes every open activity at that moment. Tests delete the notifications, channels and Keystore aliases they create.

Fakes and shared test helpers live in `src/testFixtures/kotlin`, in the package of the class they serve, so the JVM tests and the device tests use the same ones. The fixtures see the library's own classes, `internal` ones included, but not its dependencies: whatever a fake compiles against is added with `testFixturesImplementation`. AGP would publish the fixtures as an extra `-test-fixtures` AAR with two variants in the `.module`, so the `afterEvaluate` block in `CoreSDKAndroid/build.gradle.kts` skips both variants of the `release` component. It looks them up by name: if AGP renames them, the build stops instead of publishing the fakes.

Coverage comes from AGP's JaCoCo, with `enableUnitTestCoverage` and `enableAndroidTestCoverage` on the debug build type. `createDebugCombinedCoverageReport` merges the `.exec` of the unit tests with every `.ec` that the device tests write, over the debug classes from the variant API; only the generated `BuildConfig` is excluded. `verifyDebugCombinedCoverage` fails below 85% of lines. Neither is part of `check`, because the device half needs a phone, so `check`, `testDebugUnitTest` and JitPack never need one. The number comes from the Pixel 9a on Android 17: another Android version runs other branches of the version checks. Two kinds of lines stay missed whatever the tests do. The first are the bodies of Kotlin `inline` functions, which JaCoCo marks as missed because each caller gets its own copy: `map`, `onResult`, `onFailure` and `onSuccess` in `Result`, and `ifNullOrBlank` (`fold` counts as covered, because `toBasic()` in the same file inlines it). Their tests pass all the same. The second are the closing lines of the interface functions with default arguments in `Preferences` and `ReviewManager`, which only the `DefaultImpls` classes contain; Kotlin generates those for callers compiled before interfaces had default methods, and current Kotlin code never calls them. On the Pixel 9a the branches for Android versions older than its own stay missed as well. JaCoCo also counts every line of a multi-line expression.

The Gradle daemon runs on Corretto 21 (`gradle/gradle-daemon-jvm.properties`, provisioned through foojay). JitPack builds with OpenJDK 21 (`jitpack.yml`).

## Build setup

- AGP 9 with built-in Kotlin, so there is no `org.jetbrains.kotlin.android` plugin. Kotlin compiler options go in the `tasks.withType<KotlinCompile>` block of `CoreSDKAndroid/build.gradle.kts`. That block opts the whole module in to `ExperimentalCoroutinesApi`, so the code needs no `@OptIn` for it.
- SDK levels come from `sdk-min`, `sdk-compile-major`, `sdk-compile-minor` and `sdk-target` in `gradle/libs.versions.toml`. A library has no target SDK of its own, so `sdk-target` only feeds `lint {}`.
- `aarMetadata.minCompileSdk` is set to `sdk-compile-major`, so consumers can compile against the major release although the library compiles against a minor one. Without it AGP would ask every consumer for the same minor level. Raise it, minor level included, when the public API or an inline function starts to use something added in a minor release; no check catches that.
- `consumerProguardFiles` points at `proguard-rules.pro`, so the rules in that file ship to every consuming app. Its `-dontwarn` for `org.junit.jupiter.api.extension` is there because `MainDispatcherExtension` implements JUnit interfaces that apps do not ship; without it R8 fails in every app that keeps all classes of this library, as Gravity apps do. `consumer-rules.pro` is empty and unused. The library itself is not minified.
- Every dependency is `implementation`, so consumers compile against `kotlin-stdlib` only. A consumer that uses a type from a dependency (`Flow`, `ActivityResultLauncher`, `TestDispatcher`, `JsonElement`) declares that dependency itself.
- The test helpers in `coroutine/dispatcher` ship in `src/main`. That is why `kotlinx-coroutines-test` is `implementation` and the JUnit Jupiter API is `compileOnly`: consumers bring their own JUnit 5.
- `kotlin-reflect` is there for `Any?.toJsonElement()`, which looks up serializers through `KClass.createType()`.
- The catalog version `jacoco` sets both AGP's JaCoCo (`testCoverage.jacocoVersion`) and the `toolVersion` of Gradle's `jacoco` plugin, whose task types the two combined coverage tasks use, so the agent and the report run the same version. The JaCoCo task of `android-junit5` is switched off in `junitPlatform {}`: it is deprecated on AGP 9 and printed a warning on every build.

## Architecture

Each package under `xyz.teamgravity.coresdkandroid` is one feature area. The API comes in two kinds:

- **Stateless helpers:** top-level extensions (`android/*Extension.kt`, `coroutine`, `settings`, `time`, `collection`, `serialization`) and `object` utils (`BuildUtil`, `ColorUtil`, `SizeUtil`, `ConnectUtil`, `TimeUtil`).
- **Managers:** an interface plus a `<Name>Imp` with a plain constructor. The library uses no DI framework; apps construct the `Imp` in a Hilt module and bind the interface. `Preferences`, `ReviewManager` and `UpdateManager` are split this way. `PermissionChecker`/`AndroidPermissionChecker` and `DispatcherProvider`/`AndroidDispatcherProvider` follow the same split without the `Imp` name. `NotificationManager` is a plain class. The library ships no fakes; apps write their own.

How the managers fit together:

- `PreferencesImp(dispatcher, context)` ← `ReviewManagerImp(preferences, dispatcher, clock, context)`, which keeps its state under the internal `ReviewPreferences` keys. It takes the current moment from `clock`, a `kotlin.time.Clock` that apps provide as `Clock.System`, stores moments as epoch milliseconds and counts the install wait and the reminder interval in 24-hour periods, never in calendar dates. Its `internal` main constructor takes Play's `ReviewManager` instead of the `Context`, for the tests. `UpdateManagerImp(dispatcher, context)` stands alone; its `internal` main constructor takes Play's `AppUpdateManager` the same way, so the device tests can pass Google's `FakeAppUpdateManager`. Every `Imp` takes a `DispatcherProvider` and switches threads only through it.
- `PreferencesImp` keeps two DataStore files, held by `PreferencesStores`. Plain keys go to the first. Encrypted keys go to the second, which `AeadSerializer` from `datastore-tink` encrypts as a whole, so apps without encrypted keys never touch the Keystore. Its `internal` main constructor takes the `PreferencesStores` for the tests; apps use the one with a `Context`.
- `RetryAead` keeps a short Keystore failure from looking like corrupt data, because DataStore replaces a corrupt file with an empty one. Errors that may be temporary become `KeystoreUnavailableException`, an `IOException`, and the file stays.
- `LegacyMigration` and `LegacyDecryptorImp` move the values that releases before 1.0.49 encrypted. They can go once hardly any Notepad user is left on 1.2.6 or older; Notepad is the only known app with an encrypted key, the PIN of `pin-lock-compose`.
- `ReviewManagerImp` and `UpdateManagerImp` own a `CoroutineScope(dispatcher.io + SupervisorJob())`. Their API functions launch fire-and-forget work and report back through `event`, a `Channel` exposed with `receiveAsFlow()`, so each event reaches one collector. The exception is `UpdateManager.checkAppUpdate()`, a suspend function that returns the `Type` and sends no event.
- `UpdateManagerImp` announces an optional update and a finished download once per instance, and an event counts as announced only when `trySend` delivered it; one that nobody collected comes again on the next `monitor()`. It remembers the `Type` it started and uses it while that update is in progress, because Play defines the priority only while an update is available; the reported priority is the fallback after a restart. `StartDownload` is sent only for a forced update in progress, while an optional one is followed with the listener. That listener is only a hint, because any app can send Play's install broadcast: `Downloaded` is sent only after `appUpdateInfo` confirms it. This state is read and written only on `dispatcher.main`, except for `following`, which `stop()` clears on the caller's thread.
- `result` (`Result<D, E : Error>`, `GeneralError`, `MessageError`) is the error model of every Gravity app and library. `core-sdk-network` maps HTTP status codes and network exceptions onto `GeneralError`.
- `coroutine/dispatcher` is also test support for consumers. `MainDispatcherExtension` (JUnit 5) replaces `Dispatchers.Main`, and `StandardTestDispatcherProvider` and `UnconfinedTestDispatcherProvider` take its scheduler (`UnconfinedTestDispatcherProvider(main.dispatcher.scheduler)`), while `TestDispatcherProvider` takes the dispatcher itself, so the class under test, `Dispatchers.Main` and `runTest` share one virtual clock.

## Compatibility

Production apps depend on this library.

- **Stored data.** Changing any of these silently loses or resets user data in every app:
  - the DataStore file names `CoreSDKAndroid_Preferences` and `CoreSDKAndroid_EncryptedPreferences` in `PreferencesStores`. The second one is also the associated data of the encryption, so the file cannot be decrypted under another name;
  - the `ReviewPreferences` key strings;
  - in `KeystoreAead`, the Keystore alias `xyz.teamgravity.coresdkandroid.preferences`;
  - what old releases wrote and `LegacyMigration` reads: the Keystore alias `secret`, `AES/CBC/PKCS7Padding`, and the Base64 payload layout, which is the IV size as a 4-byte Int, the IV, then the ciphertext.
  - the type and the `encrypted` flag of an existing key. Both files store values with their real type, so reading a key as another type fails with a `ClassCastException`, and a key that changes `encrypted` is looked up in the other file. Both need a migration.
  - `LegacyMigration` moves every value as a String, because old releases did not record the type. An encrypted Int, Long or Boolean from before 1.0.49 would fail the same way. No Gravity app has one: the only encrypted value is the PIN, a String.
- **No way back from 1.0.49.** Older releases cannot read the encrypted file, so an app that goes back loses its encrypted values. Fix problems with a newer version.
- **`GeneralError`.** Add new values only at the end.
- **Binary compatibility.** Gradle gives an app a single version of this library, the highest any dependency asks for, so the sibling libraries' published binaries run against newer versions than they were compiled with. A change that still compiles for them can still break them at runtime. For example, turning a class into an interface (1.0.49) makes their existing calls fail with `IncompatibleClassChangeError` until they are rebuilt and released. Before changing a public type, check who calls it: `grep -rn "import xyz.teamgravity.coresdkandroid" ~/Gravity/projects/library --include='*.kt'`.
- **Docs that track this API.** `~/.claude-shared/skills/gravity-android-project/references/core-sdk.md` (packages, signatures, Hilt wiring) and `gravity-android-testing` (dispatchers, interfaces, fakes) describe this API with "from <version>" notes. When the API changes, offer the matching edit there.

## Releases

- Each version branch bumps `version` in the `publishing` block of `CoreSDKAndroid/build.gradle.kts`. It must equal the branch and tag name.
- Raheem creates the GitHub release with a tag equal to the version, on the PR's merge commit in `main`. JitPack builds from that tag; its log is at `https://jitpack.io/com/github/raheemadamboev/core-sdk-android/<version>/build.log`.
- `jitpack.yml` runs `./scripts/prepareJitpackEnvironment.sh` before the build. That script has never existed. JitPack logs "No such file or directory" and continues, so it is not why a build failed.

## OpenSpec

OpenSpec is set up (`openspec/config.yaml` with the `spec-driven` schema). `openspec/specs/` holds the current specs, and finished changes are in `openspec/changes/archive/`, which Git ignores because the repo is public.
