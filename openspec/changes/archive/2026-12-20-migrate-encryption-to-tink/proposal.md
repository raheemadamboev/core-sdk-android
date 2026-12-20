# Proposal

## Why

The library encrypts preferences with its own code: AES in CBC mode, which hides a value but cannot tell whether someone changed it. DataStore 1.3.0, which the library already uses, now has a stable encryption artifact built on Google's Tink, so the library no longer has to maintain cryptography itself.

Version 1.0.49 is not released yet and already changes how apps construct these classes. Making this change in the same release means that apps change their setup once, and that the new `CryptoManager` interface never ships only to be removed again.

## What Changes

**Encryption**

- Values of encrypted keys move into a DataStore file of their own, which is encrypted as a whole with `androidx.datastore:datastore-tink`. Key names are no longer readable either.
- Values of plain keys stay where they are, in the same file and format.
- A short Keystore failure no longer looks like a missing value that can be overwritten. The value stays on disk and the next read tries again.

**DataStore setup**

- Both files are opened with `DataStore.Builder`, the new API in DataStore 1.3.0 that Google recommends, instead of `preferencesDataStore`. DataStore's own work then runs on the app's `DispatcherProvider`. The plain file keeps its name, place and format.

**Migration**

- Values that an earlier release encrypted move to the new file by themselves, before the first encrypted read or write. Apps neither list their keys nor call anything.
- They move as Strings, because old releases did not record the type. An encrypted Int, Long or Boolean from before 1.0.49 is not supported; no Gravity app has one.
- From now on, encrypted values are stored with their real type.

**Removals**

- **BREAKING**: `CryptoManager` and `CryptoManagerImp` are removed.
- **BREAKING**: `PreferencesImp(crypto, dispatcher, context)` becomes `PreferencesImp(dispatcher, context)`.
- Only an internal class that can decrypt the old format stays, for the migration.

The `Preferences` interface and `PreferencesKey` do not change.

**Tests**

- The library gets its first test setup, JUnit 5, with local unit tests for the encryption errors, the migration and `PreferencesImp`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `preferences`: adds how encrypted values are protected on the device, how old encrypted values move to the new storage without being lost, and what an app sees when a value cannot be decrypted. The existing requirements stay as they are.

## Impact

- **Code:** the `crypto` package is deleted. `PreferencesImp.kt` changes how it opens its files and handles encrypted keys, and the `preferences` package gets internal classes for the encryption and the migration.
- **Dependencies:** adds `androidx.datastore:datastore-tink` 1.3.0, which brings `com.google.crypto.tink:tink-android`. JUnit 5, AssertK, Turbine and the `android-junit5` Gradle plugin are for tests only and do not reach apps.
- **Stored data:** one value in the known apps has to move, the PIN that `pin-lock-compose` stores for Notepad. No other project cloned on this machine has an encrypted key. Repositories that exist only on GitHub were not checked.
- **Consumers:** QuizSearch, EnglishGrammarTests, ToDo, Notepad and KichkinaShahzoda, and the demo apps of `core-sdk-compose` and `pin-lock-compose`, construct `CryptoManager` only to pass it to `Preferences`. Each drops it when it moves to 1.0.49. None calls `encrypt` or `decrypt`.
- **`pin-lock-compose`:** needs no change for the encryption itself, but has to be rebuilt against 1.0.49 before Notepad can take it, because `Preferences` became an interface.
- **Docs:** `CLAUDE.md` describes the crypto classes and the stored format, so it changes too. The shared `gravity-*` skills mention `CryptoManager` in several places.
- **Earlier decision:** the change `upgrade-sdk-and-dependencies` left `datastore-tink` out because it alters how values are encrypted. This change takes that on, together with the migration it needs.
