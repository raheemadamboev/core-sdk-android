# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A single-module Android library, `:CoreSDKAndroid` (namespace `xyz.teamgravity.coresdkandroid`): the extensions, utilities and managers that every Gravity app uses. It has no resources and an empty manifest. JitPack publishes it as `com.github.raheemadamboev:core-sdk-android`. The sibling libraries in `~/Gravity/projects/library/` (`core-sdk-compose`, `core-sdk-view`, `core-sdk-network`, `pin-lock-compose`) depend on it, each pinned to its own version through the `gravity-core` entry in its catalog.

## Commands

```bash
./gradlew :CoreSDKAndroid:assembleRelease      # build the AAR
./gradlew :CoreSDKAndroid:testDebugUnitTest    # run the unit tests; add --tests '*LegacyMigrationTest' for one class
./gradlew :CoreSDKAndroid:koverHtmlReportDebug # run the unit tests and write a coverage report to CoreSDKAndroid/build/reports/kover/htmlDebug/index.html
./gradlew :CoreSDKAndroid:lint                 # lint the debug variant; report in CoreSDKAndroid/build/reports/lint-results-debug.html
./gradlew :CoreSDKAndroid:publishToMavenLocal  # install the current version into ~/.m2, for a consumer that lists mavenLocal()

# What JitPack runs for a tag. Use it to reproduce a failed JitPack build.
./gradlew clean -Pgroup=com.github.raheemadamboev -Pversion=<tag> -xtest -xlint assemble publishToMavenLocal
```

Only the `preferences` package has tests. They are local JUnit 5 tests in `src/test/kotlin`, with AssertK and Turbine; the `android-junit5` plugin switches them to the JUnit Platform. They run the real DataStore and `AeadSerializer` on temporary files, with fakes for the Android Keystore, so changes to `KeystoreAead` or `LegacyDecryptorImp` have to be checked on a device. Fakes live in `src/test`, not in `src/testFixtures` as in Gravity apps: AGP would publish the fixtures as an extra `test-fixtures` AAR.

Kover reports coverage but never enforces it: there is no minimum, so low coverage fails no build. The report counts only what the local tests run. Code that needs Android, such as `KeystoreAead`, `NotificationManager` and the `Context` extensions, shows as uncovered even when it was checked on a device. Only the generated `BuildConfig` is excluded.

The Gradle daemon runs on Corretto 21 (`gradle/gradle-daemon-jvm.properties`, provisioned through foojay). JitPack builds with OpenJDK 21 (`jitpack.yml`).

## Build setup

- AGP 9 with built-in Kotlin, so there is no `org.jetbrains.kotlin.android` plugin. Kotlin compiler options go in the `tasks.withType<KotlinCompile>` block of `CoreSDKAndroid/build.gradle.kts`. That block opts the whole module in to `ExperimentalCoroutinesApi`, so the code needs no `@OptIn` for it.
- SDK levels come from `sdk-min`, `sdk-compile-major`, `sdk-compile-minor` and `sdk-target` in `gradle/libs.versions.toml`. A library has no target SDK of its own, so `sdk-target` only feeds `lint {}`.
- `aarMetadata.minCompileSdk` is set to `sdk-compile-major`, so consumers can compile against the major release although the library compiles against a minor one. Without it AGP would ask every consumer for the same minor level. Raise it, minor level included, when the public API or an inline function starts to use something added in a minor release; no check catches that.
- `consumerProguardFiles` points at `proguard-rules.pro`, so the rules in that file ship to every consuming app. Its `-dontwarn` for `org.junit.jupiter.api.extension` is there because `MainDispatcherExtension` implements JUnit interfaces that apps do not ship; without it R8 fails in every app that keeps all classes of this library, as Gravity apps do. `consumer-rules.pro` is empty and unused. The library itself is not minified.
- Every dependency is `implementation`, so consumers compile against `kotlin-stdlib` only. A consumer that uses a type from a dependency (`Flow`, `ActivityResultLauncher`, `TestDispatcher`, `JsonElement`) declares that dependency itself.
- The test helpers in `coroutine/dispatcher` ship in `src/main`. That is why `kotlinx-coroutines-test` is `implementation` and the JUnit Jupiter API is `compileOnly`: consumers bring their own JUnit 5.
- `kotlin-reflect` is there for `Any?.toJsonElement()`, which looks up serializers through `KClass.createType()`.
- Kover 0.9.11 uses two Gradle APIs that are scheduled for removal: `Task.getAnt()` in Gradle 10, called by its report tasks and by `koverVerify`, which `check` runs, and `Configuration.setVisible` in Gradle 11, called in every build. Update Kover before moving to Gradle 10.

## Architecture

Each package under `xyz.teamgravity.coresdkandroid` is one feature area. The API comes in two kinds:

- **Stateless helpers:** top-level extensions (`android/*Extension.kt`, `coroutine`, `settings`, `time`, `collection`, `serialization`) and `object` utils (`BuildUtil`, `ColorUtil`, `SizeUtil`, `ConnectUtil`, `TimeUtil`).
- **Managers:** an interface plus a `<Name>Imp` with a plain constructor. The library uses no DI framework; apps construct the `Imp` in a Hilt module and bind the interface. Version 1.0.49 converted `Preferences`, `ReviewManager` and `UpdateManager`, and removed `CryptoManager`. `PermissionChecker`/`AndroidPermissionChecker` and `DispatcherProvider`/`AndroidDispatcherProvider` follow the same split without the `Imp` name. `NotificationManager` is still a plain class. The library ships no fakes; apps write their own.

How the managers fit together:

- `PreferencesImp(dispatcher, context)` ← `ReviewManagerImp(preferences, dispatcher, context)`, which keeps its state under the internal `ReviewPreferences` keys. `UpdateManagerImp(dispatcher, context)` stands alone. Every `Imp` takes a `DispatcherProvider` and switches threads only through it.
- `PreferencesImp` keeps two DataStore files, held by `PreferencesStores`. Plain keys go to the first. Encrypted keys go to the second, which `AeadSerializer` from `datastore-tink` encrypts as a whole, so apps without encrypted keys never touch the Keystore. Its `internal` main constructor takes the `PreferencesStores` for the tests; apps use the one with a `Context`.
- `RetryAead` keeps a short Keystore failure from looking like corrupt data, because DataStore replaces a corrupt file with an empty one. Errors that may be temporary become `KeystoreUnavailableException`, an `IOException`, and the file stays.
- `LegacyMigration` and `LegacyDecryptorImp` move the values that releases before 1.0.49 encrypted. They can go once hardly any Notepad user is left on 1.2.6 or older; Notepad is the only known app with an encrypted key, the PIN of `pin-lock-compose`.
- `ReviewManagerImp` and `UpdateManagerImp` own a `CoroutineScope(dispatcher.io + SupervisorJob())`. Their API functions launch fire-and-forget work and report back through `event`, a `Channel` exposed with `receiveAsFlow()`, so each event reaches one collector.
- `result` (`Result<D, E : Error>`, `GeneralError`, `MessageError`) is the error model of every Gravity app and library. `core-sdk-network` maps HTTP status codes and network exceptions onto `GeneralError`.
- `coroutine/dispatcher` is also test support for consumers. `MainDispatcherExtension` (JUnit 5) replaces `Dispatchers.Main`, and the test providers take its scheduler (`UnconfinedTestDispatcherProvider(main.dispatcher.scheduler)`), so the class under test, `Dispatchers.Main` and `runTest` share one virtual clock.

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

OpenSpec is set up (`openspec/config.yaml` with the `spec-driven` schema; `/opsx:*` commands and `openspec-*` skills in `.claude/`). `openspec/specs/` holds the current specs, and finished changes are in `openspec/changes/archive/`.
