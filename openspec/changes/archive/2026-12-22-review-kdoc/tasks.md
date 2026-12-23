# Tasks

Load `gravity-kdoc` before the first task. `design.md` has the choices for this library, and its table in decision 9 has the facts to state.

Paths are under `CoreSDKAndroid/src/main/java/xyz/teamgravity/coresdkandroid`. Every task has the same check, on top of what it names itself: compare each new or changed comment with the code and its tests, and make sure that every parameter has a tag, that every function that returns something has `@return`, and that no summary repeats a tag.

## 1. Android helpers

- [x] 1.1 `android/BuildUtil.kt`: add a summary to the object and rewrite the 14 functions in the pattern of decision 3; verify that each API level, Android version and code name matches the constant that the function checks
- [x] 1.2 `android/ActivityExtension.kt`: rewrite the two bar color functions, the two transition functions (without the sample), the six light and dark functions (say what happens to the icons), and `setNavigationBarTransparent()`; keep `showKeyboard()` and `hideKeyboard()`; verify against the device tests in `ActivityExtensionTest.kt` that "light" means dark icons
- [x] 1.3 `android/ContextExtension.kt`: rewrite the five existing comments and add the three missing ones, above the annotations; verify that `setLocale()` and `changeLocale()` mention the default locale, and that `isSystemInDarkMode()` mentions the schedule
- [x] 1.4 `android/StringExtension.kt`, `IntExtension.kt`, `LongExtension.kt` and `FloatExtension.kt`: add KDoc to the eight String functions and to `orZero()` of Long and Float, and give `orZero()` of Int the same text; verify every statement about null, blank and invalid input against `StringExtensionTest.kt`
- [x] 1.5 `android/ColorUtil.kt`, `SizeUtil.kt` and `AlarmManagerExtension.kt`: add a summary to both objects and KDoc to `canSetExactAlarms()`, add the missing tags of `SizeUtil`, shorten `parseColor()`, and remove the KDoc of `safelyParseColor()`; verify that `parseColor()` names the accepted formats and the transparent fallback

## 2. Small packages

- [x] 2.1 `connect/ConnectUtil.kt` and `settings/SettingsExtension.kt`: add a summary to the object and a comment to `GRAVITY`, rewrite the five functions, and state that the activity context is needed; verify that no comment lists steps, and that the Play Store functions say what happens without the Play Store
- [x] 2.2 `collection/ListExtension.kt`, `time/TimeUtil.kt` and `time/LocalDateExtension.kt`: add KDoc to `equalsIgnoreOrder()` and the `TimeUtil` object, add `@return` and the time zone to the four conversions, rewrite `atEndOfDay()`, and remove the KDoc of `isToday` and `isYesterday`; verify that `equalsIgnoreOrder()` says that repeated elements are not counted
- [x] 2.3 `serialization/SerializationExtension.kt` and `JsonConst.kt`: add KDoc to `CoreJson` and `toJsonElement()`, and rewrite the other three; verify that the comments name the types that `toJsonElement()` rejects and the type that decimals become
- [x] 2.4 `notification/NotificationManager.kt`: add KDoc to the class with both properties, `show()`, `hide()` and `hideAll()`, and keep the other three functions; verify that `show()` says when nothing is posted
- [x] 2.5 `permission/PermissionChecker.kt`: add a summary to the interface, and tags and `@return` to both functions; verify that `isGrantedAll()` covers an empty array

## 3. Coroutines

- [x] 3.1 `coroutine/ReentrantMutex.kt` and `CancellableContinuationExtension.kt`: add KDoc to `withReentrantLock()` and its two context classes, remove the two `//` comments, and say what the three `safelyResume()` functions do when the coroutine is no longer active; verify against `ReentrantMutexTest.kt` and `CancellableContinuationExtensionTest.kt`
- [x] 3.2 `coroutine/dispatcher`: add KDoc to `DispatcherProvider`, `AndroidDispatcherProvider` and the three test providers, and shorten `MainDispatcherExtension`; verify that each provider says what sets it apart, and that no comment gives advice on testing

## 4. Preferences

- [x] 4.1 `preferences/Preferences.kt`: move the facts of decision 1 to the four `upsert` and four getter functions, add `@throws IOException`, and say only once that null removes the key; verify against the tests of a failing Keystore and `upsertString_passesOnOtherErrors` in `PreferencesImpTest.kt`
- [x] 4.2 `preferences/PreferencesKey.kt`: add KDoc to the interface and its three members; verify that it covers a key read as another type, a `default` of another type, and what happens to a stored value when `key` or `encrypted` changes
- [x] 4.3 `preferences/PreferencesImp.kt`: shorten the class KDoc to three sentences without tags, remove the tags of the secondary constructor, and turn the KDoc of `isKeystoreUnavailable()` into a `//` comment; verify that nothing repeats the interface
- [x] 4.4 `preferences/PreferencesStores.kt` and `legacy/LegacyMigration.kt`: start the first summary with a verb, shorten the second to three sentences, and move the byte layout to a `//` comment at `parse()`; read the other files of `preferences` again and change only what breaks a rule; verify that the byte layout still matches the one in `CLAUDE.md`

## 5. Result

- [x] 5.1 `result/GeneralError.kt`: shorten the class and its 13 values as in decision 4, move the note about new values to a `//` comment, and add `@return` to the 13 functions; verify each HTTP meaning against `HttpClientExtension.kt` in `core-sdk-network`
- [x] 5.2 `result/Result.kt`, `Error.kt` and `MessageError.kt`: add KDoc to `Result`, `Success`, `Result.Error`, `success()`, `Error`, `MessageError` and `create()`, rewrite the eight functions with tags, and remove the KDoc of `isSuccess` and `isFailure`; verify against `ResultTest.kt` and `MessageErrorTest.kt`

## 6. Review and update

- [x] 6.1 `review/ReviewManager.kt`, `ReviewManagerImp.kt` and `ReviewPreferences.kt`: move the facts of decision 1 to the interface, shorten the `Imp` and remove its tags, and add KDoc to `InstallDate`, `IntervalDate` and `ShouldCheck`; verify against `openspec/specs/review/spec.md`
- [x] 6.2 `update/UpdateManager.kt` and `UpdateManagerImp.kt`: move the facts of decision 1 to the interface, cut `monitor()` to three sentences, add the other cases of `None` to `checkAppUpdate()`, and shorten the `Imp` without its tags; verify against `openspec/specs/update/spec.md`

## 7. Check the whole library

- [x] 7.1 Filter `git diff -U0 -- '*.kt'` for changed lines that are not a comment, a blank line or an import; verify that nothing is left
- [x] 7.2 Scan `CoreSDKAndroid/src/main` for non-private functions, classes, objects and interfaces without KDoc; verify that only overrides, the unnamed companion objects, `AndroidPermissionChecker` and the `ReviewPreferences` enum are left
- [x] 7.3 Put a broken KDoc link into one changed file, run `android studio analyze-file` on it to see whether it is reported, and take it out again; then analyze every changed file, or check the links by hand if it reported nothing; verify that no link is broken
- [x] 7.4 Run `./gradlew :CoreSDKAndroid:assembleRelease :CoreSDKAndroid:testDebugUnitTest :CoreSDKAndroid:lint :CoreSDKAndroid:javaDocReleaseGeneration`; verify that everything passes, with no Kotlin warnings and no new lint findings. The device tests are not needed, because 7.1 proves that no code changed

## Workflow follow-up

- Archive the change once it is reviewed.
