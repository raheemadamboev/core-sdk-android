# Design

## Context

See `proposal.md` for the motivation. The rules are in the `gravity-kdoc` skill, and this document does not repeat them. It records how they apply where this library leaves a choice, and which facts the comments have to state.

Nothing in the build checks KDoc. The library publishes a javadoc JAR, but its Dokka task stays silent about a broken link: a trial copy with `[doesNotExist]` built without a warning.

## Goals / Non-Goals

**Goals:**

- An app developer can use every public declaration from its KDoc alone, without opening the source.
- Every sentence is true for the code as it is now, including behavior that looks like a bug.

**Non-Goals:**

- A tool that enforces KDoc, such as detekt.
- Perfect wording everywhere. An existing comment that follows the rules and is correct stays as it is.

## Decisions

### 1. What the caller notices moves from the `Imp` to the interface

Apps hold the interface, so the IDE shows them only its KDoc. These facts are in an `Imp` or nowhere, and move:

| Interface | Facts |
| --- | --- |
| `Preferences` | While the encryption is unavailable, a write to an encrypted key changes nothing. Other write errors are thrown. A getter whose read fails emits the default and ends. |
| `ReviewManager` | `review()` and `deny()` end all later questions, and `monitor()` does nothing after them. An event waits until it is collected, and one collector gets it. |
| `UpdateManager` | An event is lost when nothing collects it at that moment. A forced update is reported on every check. |

The class KDoc of each `Imp` then shrinks to at most three sentences about how it works: the storage, the Play API, and what decides the type of an update in progress. `PreferencesImp` also says that a process can have only one instance, because apps construct it.

*Alternative:* repeat the facts in both places. The skill rules it out, and two copies drift apart.

### 2. `@throws` on the write functions of `Preferences`

`PreferencesImp` catches only the errors of an unavailable Keystore and rethrows every other `IOException` on purpose, and a unit test checks that. An app that does not expect it crashes, so the four `upsert` functions get `@throws IOException`. This is the only new `@throws`.

### 3. `BuildUtil` says each fact once

All 14 functions follow one pattern. The summary names the version, and `@return` says what true means:

```kotlin
/**
 * Checks for Android 9 (API 28, Pie).
 *
 * @return True if the device runs Android 9 or newer, false otherwise.
 */
```

*Alternative:* the current text, which says the same sentence twice with other words.

### 4. `GeneralError` keeps the HTTP meaning, but briefly

Each value gets one sentence on what failed and one on what it means for an HTTP call. The HTTP part stays because `core-sdk-network` maps to these values. The class KDoc loses its note that new values go at the end. That note is for whoever edits the enum, so it becomes a `//` comment above the first value.

`Server` also covers a refused connection, which its KDoc does not mention today. `core-sdk-network` maps it that way in `HttpClientExtension.kt`.

### 5. Named objects and unnamed companion objects get no KDoc

They have nothing to say beyond their members, which have their own KDoc. A summary of a utility object also goes out of date when it gets a new kind of function. This applies to `BuildUtil`, `ColorUtil`, `ConnectUtil`, `SizeUtil`, `TimeUtil`, `KeystoreUtil` and `PreferencesStoreFactory`, and to the companion objects of `GeneralError`, `MessageError`, `Result`, `UpdateManager.Type` and `PreferencesStores`.

The summaries that tasks 1.1, 1.5, 2.1 and 2.2 added to the first five were removed in the review, and so were the older ones of `KeystoreUtil` and `PreferencesStoreFactory`. The event objects of `UpdateManager` keep theirs, because nothing else says what they mean.

### 6. `AndroidDispatcherProvider` gets a sentence, `AndroidPermissionChecker` does not

Both are implementations without the `Imp` name, and implementations get KDoc only when needed. An app chooses between four dispatcher providers, so each says what sets it apart. `AndroidPermissionChecker` is the only one of its kind and adds nothing to its interface.

### 7. The test dispatchers in `src/main` count as public API

The skill excludes fakes and tests in the test source sets. `MainDispatcherExtension` and the three test providers ship in the library, so they follow the default.

### 8. Reasons beside the code move to `//` comments

- The KDoc on the private `isKeystoreUnavailable()` in `PreferencesImp` explains why the code looks at suppressed errors.
- The byte layout in the class KDoc of `LegacyMigration` explains `parse()`.

The two `//` comments in `withReentrantLock()` go away, because its new KDoc says the same.

### 9. Facts to state

Checked for this change, so the comments do not have to guess:

| Declaration | Fact | Source |
| --- | --- | --- |
| `Preferences` getters | A getter can emit the same value again when another key changes | Trial test: storing key `b` made key `a` emit twice |
| `Preferences` getters | After a failed read the flow emits the default and ends | Trial test |
| `PreferencesKey` | Reading a key as another type than it was stored with throws `ClassCastException` | Trial test |
| `isSystemInDarkMode()` | False when dark mode follows a schedule, even while it is on | Android's docs of `UiModeManager.getNightMode()`, and the code |
| `isDarkMode()` | Reads the configuration of this context, so it includes a theme that the app chose for it | Code and device test |
| `setStatusNavigationBarColor()` | On Android 15 and newer, the color becomes the background of the window, and the content starts below the status bar | Code and device test |
| `setNavigationBarTransparent()` | Only stops the system from drawing a background behind a transparent bar, from Android 10 | Android source |
| `overridePre34EnterTransition()` | Takes effect only right after `startActivity()` or `finish()`. 0 means no animation | Android source |
| `overridePost34EnterTransition()` | Called in the activity that opens, in `onCreate()`. 0 means no animation | Android source |
| `safelyStartActivity()` | Still throws when the context is not an activity and the intent lacks `FLAG_ACTIVITY_NEW_TASK` | Android source |
| `ConnectUtil`, `navigate...Settings()` | Need the context of an activity, for the same reason | Android and AndroidX source |
| `equalsIgnoreOrder()` | Does not compare how often an element repeats: `[1, 1, 2]` equals `[1, 2, 2]` | Trial test |
| `toJsonElement()` | A `Set`, a class with type parameters and a class that is not serializable throw. Enums and primitive arrays work | Trial test |
| `extractedContent` | Decimals become `Float`, and lose digits that do not fit | Trial test: 1234567.89 became 1234567.9 |
| `removeTrailingZeros()` | Also normalizes the number: `007` becomes `7`, and `.50` becomes `0.5` | Trial test |
| `get...ResourceIdFromName()` | 0 when there is no such resource | Device test |
| `checkAppUpdate()` | `None` also when an update is already in progress or Google Play cannot be asked | Code |

## Risks / Trade-offs

- **A comment promises something the code does not do** → The facts above were checked, and each task compares its comments with the code and the tests.
- **KDoc fixes the behavior of the two bugs in `.handoff`** → It describes what happens today. Whoever fixes a bug updates its KDoc, and both notes say so.
- **A code change slips into a large diff** → The last task filters the diff and expects no line that is not a comment, a blank line or an import.
- **A link breaks without anyone noticing** → Android Studio analyzes every changed file. Whether its command line reports broken links is not confirmed yet, so the task first tries it with one.
