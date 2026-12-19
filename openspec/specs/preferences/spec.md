# preferences Specification

## Purpose

Gives apps typed key-value storage with optional encryption per key, whose stored values survive library upgrades and stay private.

## Requirements

### Requirement: Stored values survive a library upgrade
Values stored by an earlier release of the library SHALL stay readable, with the same type and content, after the app takes a newer release.

#### Scenario: Plain values
- **WHEN** an app stored String, Int, Long and Boolean values with 1.0.48 and is updated to 1.0.49
- **THEN** every value reads back unchanged

#### Scenario: Encrypted values
- **WHEN** an app stored a value under an encrypted key with 1.0.48 and is updated to 1.0.49
- **THEN** the value decrypts to the original text

### Requirement: Values stay out of the log
The library SHALL NOT write a value that an app stores, or tries to store, to the log.

#### Scenario: Encryption fails
- **WHEN** a value for an encrypted key cannot be encrypted
- **THEN** the value is not stored, and the log records the failure without the value
