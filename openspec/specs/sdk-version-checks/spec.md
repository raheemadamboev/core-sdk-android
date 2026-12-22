# sdk-version-checks Specification

## Purpose

Lets apps ask whether a device runs at least a given Android version, including minor releases, before they call an API that needs it.

## Requirements

### Requirement: Check for the Android 16 minor release
The library SHALL offer a check that tells whether the device runs API level 36.1 or newer.

#### Scenario: Device on the minor release
- **WHEN** the check runs on a device with API 36.1 or newer
- **THEN** it returns true

#### Scenario: Device on the major release
- **WHEN** the check runs on a device with API 36.0
- **THEN** it returns false

#### Scenario: Device that predates minor releases
- **WHEN** the check runs on a device with an API level from 26 to 35
- **THEN** it returns false and does not crash

### Requirement: Check for Android 17
The library SHALL offer a check that tells whether the device runs API level 37 or newer.

#### Scenario: Device on Android 17
- **WHEN** the check runs on a device with API 37.0 or newer
- **THEN** it returns true

#### Scenario: Device on an older version
- **WHEN** the check runs on a device with API 36.1 or older
- **THEN** it returns false

### Requirement: Checks for Android 17 minor releases
The library SHALL offer separate checks for API levels 37.1 and 37.2.

#### Scenario: Device on the minor release
- **WHEN** the check for 37.2 runs on a device with API 37.2 or newer
- **THEN** it returns true

#### Scenario: Device on an earlier minor release
- **WHEN** the check for 37.2 runs on a device with API 37.1
- **THEN** it returns false

#### Scenario: Device that predates minor releases
- **WHEN** either check runs on a device with an API level from 26 to 35
- **THEN** it returns false and does not crash

### Requirement: Checks count as guards in Android Lint
Android Lint SHALL treat each check as a guard for exactly the API level it stands for.

#### Scenario: Matching guard
- **WHEN** code calls an API added in 37.2 inside the 37.2 check
- **THEN** lint reports no missing version check

#### Scenario: Guard that is too low
- **WHEN** code calls an API added in 37.2 inside the 37.1 check
- **THEN** lint reports that the call needs API level 37.2
