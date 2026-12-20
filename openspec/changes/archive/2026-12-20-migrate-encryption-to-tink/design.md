# Design

## Context

See `proposal.md` for the motivation. These facts shape the approach:

- `datastore-tink` 1.3.0 contains one class, `AeadSerializer`. It encrypts a whole DataStore file, not single values, and wraps any `Serializer`. `PreferencesFileSerializer` is public, so it can be wrapped.
- `AeadSerializer` turns every `GeneralSecurityException` from decryption into a `CorruptionException`. Android Keystore throws that type for short failures too.
- DataStore starts in this order: read the file, let the corruption handler replace it if it is corrupt, run the migrations, write the result, clean up. When any step fails, the next read or write starts over.
- Encrypted values have had one format since 1.0.8: Base64 of the IV size as a 4-byte Int, the IV and the AES-CBC ciphertext. They sit as strings among the plain values in `CoreSDKAndroid_Preferences`, under the Keystore key `secret`.
- Every Notepad release that stored its PIN through this library used that format.
- The project has no tests and no test setup.

The design was tried in a scratch JVM project with the real DataStore and `AeadSerializer`, both files opened with `DataStore.Builder`, and stand-ins for the Keystore keys. All 31 checks passed. They do not cover Android Keystore itself, so the tasks repeat the main ones on a phone.

```
              PreferencesImp(dispatcher, context)
                 |                        |
         plain keys                 encrypted keys
                 v                        v
  CoreSDKAndroid_Preferences   CoreSDKAndroid_EncryptedPreferences
     (file unchanged)            (AeadSerializer, Keystore key)
                 |                        ^
                 +---- migration, once ---+
```

## Goals / Non-Goals

**Goals:**

- No cryptography of our own, except decrypting the old format.
- No way for the update, a crash or a short Keystore failure to lose a stored value.

**Non-Goals:**

- Unit tests for the rest of the library. This change tests only what it adds or changes in `preferences`.
- Instrumented tests. Android Keystore itself is checked by hand on the phone.
- Encrypting plain keys.
- Letting a key switch between plain and encrypted. That still needs its own migration.
- Changing what `pin-lock-compose` does when a PIN cannot be read. It treats the PIN as missing, so Notepad opens without one. That is how it works today, and the fix belongs there.
- Deleting the old Keystore key `secret`. An unused key does no harm, and old copies that could not be decrypted yet may still need it.

## Decisions

### Keep encrypted keys in a second file

Encrypted keys go to `CoreSDKAndroid_EncryptedPreferences`; plain keys stay where they are. An unreadable encrypted file then costs only the encrypted values, and an app without encrypted keys never opens the second file or touches Keystore.

*Alternatives:* encrypt the existing file as a whole, which puts every app's settings at risk for one app's PIN; encrypt single values with Tink inside the existing file, which leaves key names readable and does not use `datastore-tink`.

### Open both files with `DataStore.Builder`

DataStore 1.3.0 added the builder, and Google recommends it over the older factories. Both files use it:

- **Storage:** a `FileStorage` with `PreferencesFileSerializer`, wrapped in `AeadSerializer` for the encrypted file.
- **File:** `preferencesDataStoreFile(name)`, the helper that `preferencesDataStore` uses itself. The plain file keeps its path, and the encrypted file sits next to it.
- **Context:** `dispatcher.io + SupervisorJob()`, so DataStore's own work follows the `DispatcherProvider` too. Today it runs on `Dispatchers.IO`, whatever the app passes in.

In the scratch project the builder read files written the old way, the old way read files written by the builder, and both wrote the same bytes. A second `PreferencesImp` in one process fails, as it does today.

`preferencesDataStore` also locks the result of each edit against later changes, and the builder does not. The library never uses that result, so nothing depends on it.

*Alternative:* keep `preferencesDataStore` for the plain file. It works, but it ignores the `DispatcherProvider`, and the two files would be opened in different ways.

### Use a Keystore key directly

The AEAD comes from Tink's `AndroidKeystore`, with an AES-256-GCM key under the alias `xyz.teamgravity.coresdkandroid.preferences`. The file name is the associated data. The key is created on first use, off the main thread.

A missing key is recognized by loading it, not with Tink's `hasKey`. From Android 12, `hasKey` also returns false when Keystore fails for a moment, and creating a key overwrites the existing one.

*Alternative:* `AndroidKeysetManager`, as in the DataStore release notes. Rejected, because Tink's own documentation advises against it, it stores its keyset unencrypted when Keystore fails, and it adds a SharedPreferences file. It is faster for large data, which preferences are not.

### Tell a short failure from a lost key

A small internal `Aead` wraps Tink's:

| What happens | What the wrapper does | Result |
| --- | --- | --- |
| Decryption fails with `BadPaddingException`, or the key does not exist | Passes on a `GeneralSecurityException` | The file counts as corrupt and is replaced by an empty one |
| Any other exception | Waits 100 ms and tries once more, then throws an internal exception that extends `IOException` | The file stays, and the next read tries again |

The old decryptor is called with the same rules. Any other exception counts, not only Keystore's own types, because the old code also caught every exception and a Keystore error must not crash an app.

The wait gives Keystore time to recover, for example when too many calls ran at once. It is a `Thread.sleep`, because the functions of Tink's `Aead` cannot suspend. It blocks one thread of `dispatcher.io`, and only after an error. It is short because `pin-lock-compose` reads the PIN with `runBlocking` on the main thread.

Without the wrapper, two Keystore errors in a row erased the stored value in the scratch project. DataStore reads a corrupt file a second time before it replaces it, so a single error did no harm.

### Migrate with a `DataMigration` that recognizes the old format

The library does not know which keys apps encrypt. The migration looks at each string in the plain file: it must be Base64, start with an IV size of 16, and have a ciphertext length that fits AES. What matches is decrypted and moved. A plain value that only looks like this fails to decrypt and is left alone.

DataStore runs the migration before it returns any data, and deletes nothing until the new file is written.

*Alternatives:* move each key when it is first read, which spreads the migration over every getter and setter; have apps pass their encrypted keys, which every app would have to get right.

### Move everything or nothing

- **Old key temporarily unavailable:** the migration fails as a whole. Reads emit the default, writes are refused, and the next access tries again. Skipping the value instead would let a PIN that the user removed in the meantime come back later.
- **Old value that can never be decrypted:** skipped and left in the plain file, where nothing reads it.
- **Key already in the new file:** the new value wins and the old copy is deleted. This happens when the app was killed between the two steps.

### Store encrypted values with their real type

Int, Long and Boolean values of encrypted keys are stored as they are, like plain ones. They used to be strings only because the old encryption worked on text. "Encrypted" now decides nothing but the file, so one function writes and one reads for all types.

The old format does not record the type, so the migration moves every value as a String. An encrypted Int, Long or Boolean from before 1.0.49 is therefore not supported: reading it fails with a `ClassCastException`. No Gravity app has one. The only encrypted value is the PIN of `pin-lock-compose`, a String.

*Alternatives:* keep strings, which means two code paths per type; convert strings when they are read, which would have to stay for good, for values that do not exist.

### Log failed writes, pass on disk errors

Upserts of encrypted keys catch only the internal exception from the wrapper and log it without the value, as they do today when encryption fails. Other `IOException`s, such as a full disk, still reach the app. DataStore wraps the internal exception, and when it fails to replace a corrupt file it only adds it as a suppressed one, so upserts search both.

### Keep Keystore out of the logic

Only two small classes touch Android Keystore: the one that provides the AEAD and the one that decrypts the old format. The wrapper and the migration receive them as parameters, so both run on the JVM. `PreferencesImp` gets an internal main constructor that takes the two DataStores as one `PreferencesStores`; the public one creates them from the context.

### Test the logic locally, Keystore on the phone

A bug here can lose a PIN, so the wrapper, the migration and `PreferencesImp` get local unit tests. They use the real DataStore and `AeadSerializer` on temporary files, with fakes for the two Keystore classes. The 31 scratch checks are the starting point.

- **Setup:** JUnit 5 through the `de.mannodermaus.android-junit5` plugin, AssertK and Turbine, as in the Gravity testing conventions. `kotlinx-coroutines-test` and `MainDispatcherExtension` are already in the library. A copy of the project ran such tests with this setup, and the published POM listed none of the test libraries.
- **Fakes live in `src/test`,** not in `src/testFixtures` as in apps. In the copy, turning test fixtures on published an extra `core-sdk-android-1.0.49-test-fixtures.aar`, and the library ships no fakes.
- **No coverage report.** Kover can come when more of the library is tested.

*Alternative:* check the logic once in a scratch project. That would not catch a mistake made later, for example when the old decryptor is removed.

### Take the Tink version that `datastore-tink` brings

That is 1.20.0. The latest is 1.24.0, but the Keystore classes the library uses are identical in both.

## Risks / Trade-offs

- [The migration loses Notepad's PIN, and its notes open without one] → Old copies are deleted only after the new file is written. The tasks check this on the Pixel 9a with values stored by 1.0.48.
- [A wrong file name makes the plain settings look empty in every app] → The path comes from the same DataStore helper as today. The tasks check it on the Pixel 9a with values stored by 1.0.48.
- [A stored value is read as missing while Keystore fails] → Same as today. The difference is that the next read can recover it.
- [A flow that is being collected ends after it emits the default for a failed read] → Plain keys already work this way. Today an encrypted key's flow stays open. DataStore keeps the data in memory after the first successful read, so only the first read can fail.
- [Removing an encrypted value now needs Keystore, because the whole file is rewritten] → The removal is refused and logged when Keystore fails. The app sees the value is still there.
- [The old key exists but never works again] → Encrypted keys stay unusable on that device while an old value is waiting. Today they are unusable there as well.
- [A backup restored on another device has no key] → The encrypted values are gone, as they are today.
- [Tink makes apps larger] → Its JAR is 3.3 MB, but the library uses only a few classes, so R8 should remove most of it. The tasks measure it.

## Migration Plan

1. Release 1.0.49 as usual: merge, then tag.
2. Rebuild and release `pin-lock-compose` against 1.0.49.
3. Update Notepad and check that a PIN set with 1.2.6 still works.
4. Update the other apps when they are next worked on.

There is no way back for an app that shipped 1.0.49: an older library cannot read the new file, so Notepad would open without its PIN. Fix problems with a newer version instead.

The old decryptor can go in a later change, once few Notepad users are left on 1.2.6 or older.
