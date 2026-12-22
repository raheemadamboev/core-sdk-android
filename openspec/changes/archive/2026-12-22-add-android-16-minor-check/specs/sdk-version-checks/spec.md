# Spec Delta

## ADDED Requirements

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
