# preferences Specification

## Purpose

Gives apps typed key-value storage with optional encryption per key, whose stored values survive library upgrades and stay private.

## Requirements

### Requirement: Stored values survive a library upgrade
Values stored by an earlier release of the library SHALL stay readable, with the same type and content, after the app takes a newer release. This does not cover an Int, Long or Boolean stored under an encrypted key before 1.0.49, whose type was never recorded.

#### Scenario: Plain values
- **WHEN** an app stored String, Int, Long and Boolean values with 1.0.48 and is updated to 1.0.49
- **THEN** every value reads back unchanged

#### Scenario: Encrypted values
- **WHEN** an app stored a String under an encrypted key with 1.0.48 and is updated to 1.0.49
- **THEN** the value decrypts to the original text

### Requirement: Values stay out of the log
The library SHALL NOT write a value that an app stores, or tries to store, to the log.

#### Scenario: Encryption fails
- **WHEN** a value for an encrypted key cannot be encrypted
- **THEN** the value is not stored, and the log records the failure without the value

### Requirement: Encrypted values are protected on the device
The library SHALL keep the names and values of encrypted keys unreadable in the app's files, and SHALL NOT return encrypted data that was changed outside the library.

#### Scenario: Reading the files
- **WHEN** a value is stored under an encrypted key and someone reads the app's files
- **THEN** neither the name of the key nor the value can be found in them

#### Scenario: Changed data
- **WHEN** the stored encrypted data was changed outside the library
- **THEN** the getters emit the default

### Requirement: Old encrypted values move by themselves
The library SHALL move every value that an earlier release encrypted to the current storage before the first read or write of an encrypted key completes, without the app listing its keys or calling anything. Values SHALL move as Strings, because earlier releases did not record their type.

#### Scenario: First read after the update
- **WHEN** an app stored a String under an encrypted key with 1.0.48, is updated, and reads that key
- **THEN** the getter emits the original value, and the old copy is gone from the app's files

#### Scenario: First write after the update
- **WHEN** an app stored a value under an encrypted key with 1.0.48, is updated, and stores a new value under that key before reading it
- **THEN** the key holds the new value, also after the app restarts

#### Scenario: Plain values
- **WHEN** the old encrypted values move
- **THEN** every value of a plain key stays unchanged

### Requirement: Moving never loses a value
The library SHALL delete the old copy of an encrypted value only after its new copy is stored.

#### Scenario: Interrupted move
- **WHEN** the app is killed after the new copy is stored and before the old one is deleted
- **THEN** the next start finishes the move, and the value reads back unchanged

#### Scenario: Old key temporarily unavailable
- **WHEN** the key of the old encryption cannot be used for a moment
- **THEN** the getter emits the default, the old copy stays, and a later read emits the original value

#### Scenario: Old copy that cannot be decrypted
- **WHEN** an old encrypted value can never be decrypted, because its key is gone
- **THEN** the getter emits the default, the old copy stays, and new values can be stored under that key

#### Scenario: Removed value
- **WHEN** an app removes a value that was moved, and restarts
- **THEN** the value does not come back

### Requirement: Temporary failures keep stored values
When the device's key storage is temporarily unavailable, the library SHALL leave stored encrypted values intact and SHALL NOT crash the app.

#### Scenario: Read during the failure
- **WHEN** an app reads an encrypted key while the key storage is unavailable
- **THEN** the getter emits the default, and a later read emits the stored value

#### Scenario: Write during the failure
- **WHEN** an app stores or removes a value under an encrypted key while the key storage is unavailable
- **THEN** the change is not made, the earlier value stays, and the log records the failure without the value

### Requirement: A lost key does not block encrypted keys
When the encryption key is gone for good, the library SHALL treat the encrypted values as missing and SHALL accept new ones.

#### Scenario: App data restored on another device
- **WHEN** a backup with encrypted values is restored on a device that does not have their key
- **THEN** the getters emit the default, and new values can be stored and read back

### Requirement: Apps without encrypted keys are unaffected
The library SHALL NOT create an encryption key or an encrypted file for an app that never reads or writes an encrypted key.

#### Scenario: Only plain keys
- **WHEN** an app reads and writes only plain keys
- **THEN** the device's key storage holds no key of the library, and the app's files contain no encrypted file
