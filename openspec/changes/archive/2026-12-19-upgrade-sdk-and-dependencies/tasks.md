# Tasks

## 1. Upgrade the build

- [x] 1.1 Update the Gradle wrapper to 9.9.4 by running `./gradlew wrapper --gradle-version 9.9.4` and then `./gradlew wrapper`; verify that `./gradlew --version` prints 9.9.4 and the SHA-256 of `gradle-wrapper.jar` matches the checksum Gradle publishes for 9.9.4
- [x] 1.2 In `gradle/libs.versions.toml`, update core, activity, preferences, serialization, junit, android and kotlin to the versions in `proposal.md`; verify that `./gradlew :CoreSDKAndroid:assembleRelease` succeeds
- [x] 1.3 Replace `sdk-compile` with `sdk-compile-major = "37"` and `sdk-compile-minor = "2"`, use both in `compileSdk`, and set `aarMetadata.minCompileSdk` from the major level; verify that `aar-metadata.properties` in the release AAR has `minCompileSdk=37` and no minor level above 0
- [x] 1.4 Remove the `ExperimentalEncodingApi` opt-in; verify that the module compiles without Kotlin warnings
- [x] 1.5 Update `CLAUDE.md`: the SDK level entries, the remaining opt-in, and when to raise the pinned minimum; verify that it no longer mentions `sdk-compile` on its own or `ExperimentalEncodingApi`

## 2. Fix minified apps

- [x] 2.1 Add `-dontwarn org.junit.jupiter.api.extension.**` to `CoreSDKAndroid/proguard-rules.pro` with a comment that says why; verify that a scratch app on API 37.0, AGP 9.4.1 and Kotlin 2.4.21 builds a minified release, both with and without the keep rule for the library
- [x] 2.2 Add the reason for the rule to the build setup notes in `CLAUDE.md`; verify that it names the class that needs it

## 3. Keep values out of the log

- [x] 3.1 Remove the value from the encryption failure message in `PreferencesImp.kt`; verify by reading every `Timber` call in `preferences` and `crypto` that none logs a stored value

## 4. Add the version checks

- [x] 4.1 Add `atLeast37()`, `atLeast37Minor1()` and `atLeast37Minor2()` with KDoc to `BuildUtil.kt`; verify with a temporary file that lint accepts a 37.2 API inside the 37.2 check and rejects it inside the 37.1 check, then delete the file

## 5. Check the whole library

- [x] 5.1 Run `./gradlew clean :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:lint --warning-mode all`; verify no Kotlin warnings, no Gradle deprecations and no lint errors, with only the JUnit 6 and `AppBundleLocaleChanges` lint warnings left
- [x] 5.2 Run the JitPack command from `CLAUDE.md` against a temporary Maven folder; verify that it succeeds and produces the AAR and the POM
- [x] 5.3 Compare the public API of the release AAR with one built from the last commit before this change; verify that the three new checks are the only difference
- [x] 5.4 On the Pixel 9a, store plain and encrypted values with a scratch app on 1.0.48, update the app to this build and read them; verify that every value is unchanged. If the phone is not attached, leave this open and say so

## Workflow follow-up

- Offer the matching edits to `core-sdk.md` and `gravity-android-testing` in the shared skills: the new checks, the Kotlin 2.4 minimum and the versions the test setup was verified with.
- Mention the Kotlin 2.4 minimum in the 1.0.49 release notes.
- Archive the change once it is reviewed.
