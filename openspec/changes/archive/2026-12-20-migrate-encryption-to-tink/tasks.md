# Tasks

## 1. Add the dependency and the test setup

- [x] 1.1 Add `androidx.datastore:datastore-tink` to `gradle/libs.versions.toml`, on the existing `preferences` version, and to `CoreSDKAndroid/build.gradle.kts`; verify that `./gradlew :CoreSDKAndroid:assembleRelease` succeeds and the release classpath has `tink-android` 1.20.0
- [x] 1.2 Build two versions of a scratch app outside the repo, one on 1.0.48 and one on this build from a temporary Maven folder, with the same application ID and signing key; verify that the second installs over the first on the Pixel 9a and keeps its data
- [x] 1.3 Add the test setup: the `de.mannodermaus.android-junit5` plugin, the JUnit BOM on the existing `junit` version, `junit-jupiter`, `junit-platform-launcher`, AssertK and Turbine, all for tests only; verify that a first test in `src/test/kotlin` runs with `./gradlew :CoreSDKAndroid:testDebugUnitTest`

## 2. Open the files with the builder and encrypt with Tink

- [x] 2.1 In `PreferencesImp.kt`, open `CoreSDKAndroid_Preferences` with `DataStore.Builder`, `preferencesDataStoreFile` and `dispatcher.io + SupervisorJob()` instead of `preferencesDataStore`; verify with the scratch app on the Pixel 9a that plain String, Int, Long and Boolean values stored by 1.0.48 read back unchanged after the update, and that `CoreSDKAndroid_Preferences.preferences_pb` is still the only file in the app's `datastore` folder
- [x] 2.2 Add the internal class that provides the Keystore AEAD, and the internal wrapper that tells a short failure from a lost key, both with KDoc; verify with unit tests of the wrapper, using a fake `Aead` and the real DataStore, that one error is retried, a lasting error is an `IOException` that leaves the file intact, and a lost key leads to an empty file that accepts new values
- [x] 2.3 In `PreferencesImp.kt`, send encrypted keys to a second DataStore named `CoreSDKAndroid_EncryptedPreferences`, opened the same way, remove the `crypto` parameter, add the internal constructor that takes both DataStores and update the KDoc; verify with `PreferencesImpTest` that all four types can be stored, read and removed under plain and encrypted keys and fall back to the default, and with the scratch app that String, Int, Long and Boolean values read back after a restart, and that neither the key names nor the values appear in the app's files
- [x] 2.4 Make upserts of encrypted keys log a failed encryption without the value and pass on every other error; verify with `PreferencesImpTest` that a refused write keeps the earlier value and logs the failure without the value, that a read during the failure emits the default and a later one the stored value, and that another `IOException` reaches the caller
- [x] 2.5 Verify with the scratch app that using only plain keys creates neither the second file nor a Keystore key
- [x] 2.6 Store encrypted Int, Long and Boolean values with their real type instead of as strings; verify with `PreferencesImpTest` that both files hold the same types, and with the scratch app that the values read back after a restart

## 3. Move the old values

- [x] 3.1 Add the internal class that decrypts the old format and never creates or deletes a key; verify that it decrypts a value that 1.0.48 stored on the Pixel 9a
- [x] 3.2 Add the migration with KDoc and register it on the second DataStore; verify with unit tests, using a fake of the old decryptor and the real DataStore, that every scenario of "Old encrypted values move by themselves" and "Moving never loses a value" in the spec holds
- [x] 3.3 On the Pixel 9a, store plain values of all four types and encrypted Strings with the scratch app on 1.0.48, among them a PIN under `xyz.teamgravity.pin_lock_compose.PinLock`, and update the app to this build; verify that every value reads back unchanged, the old encrypted copies are gone, and a removed value stays removed after a restart

## 4. Remove the old API

- [x] 4.1 Delete the `crypto` package; verify that the project compiles and that `grep -rn "CryptoManager" CoreSDKAndroid/src` finds nothing
- [x] 4.2 Update `CLAUDE.md`: the test command and setup instead of "There are no tests", why fakes live in `src/test`, the manager list and diagram, the stored data that must not change (both file names, the new Keystore alias, the associated data and the old format that the migration reads), and when the old decryptor can go; verify that it mentions `CryptoManager` only as something 1.0.49 removed

## 5. Check the whole library

- [x] 5.1 Run `./gradlew clean :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint --warning-mode all`; verify that every test passes, with no Kotlin warnings, no Gradle deprecations and no new lint warnings
- [x] 5.2 Run the JitPack command from `CLAUDE.md` against a temporary Maven folder; verify that it succeeds and the POM lists `datastore-tink` and none of the test libraries, with no `test-fixtures` artifact next to the AAR
- [x] 5.3 Compare the public API of the release AAR with one built from the last commit before this change; verify that the two crypto types and the `crypto` constructor parameter are the only differences that apps can see, apart from the internal constructor of `PreferencesImp`
- [x] 5.4 Build the scratch app minified, with and without the keep rule for the library, and repeat 3.3 with the minified build; verify that both build and every value survives, and note how much larger the APK is than the same app without `datastore-tink`

## Workflow follow-up

- Offer the matching edits to the shared skills that mention `CryptoManager`: `gravity-android-project`, `gravity-android-data`, `gravity-android-testing` and `gravity-kdoc`.
- Offer a note for `gravity-android-testing`: in a published library, `testFixtures` is published too, so fakes go in `src/test`.
- Mention the removed `CryptoManager`, the new constructor and the one-way migration in the 1.0.49 release notes.
- Rebuild `pin-lock-compose` against 1.0.49. Then check Notepad with two local builds signed with the same key: set a PIN with 1.2.6, update, and unlock. The copy on the Pixel 9a comes from Google Play, so it has to be uninstalled first unless the local builds have the same signature.
- Archive the change once it is reviewed.
