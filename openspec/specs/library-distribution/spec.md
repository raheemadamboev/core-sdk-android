# library-distribution Specification

## Purpose

Defines what the published library asks of the apps and libraries that use it, so that taking a new version does not force build changes they do not need.

## Requirements

### Requirement: Compile SDK asked of consumers
The published library SHALL let consumers compile against API level 37.0, even when the library itself is compiled against a later minor release of Android 17.

#### Scenario: Consumer on the major release
- **WHEN** an app that compiles against API 37.0 adds the library
- **THEN** the app builds without raising its compile SDK

#### Scenario: Consumer on an older major release
- **WHEN** an app that compiles against API 36 adds the library
- **THEN** the build fails with a message that names the compile SDK it needs

### Requirement: Minified apps build without extra rules
The published library SHALL carry every shrinker rule that its own classes need, so a minified app does not have to add rules for classes that only tests use.

#### Scenario: App keeps every library class
- **WHEN** an app with code shrinking enabled keeps all classes of the library and has no test framework among its runtime dependencies
- **THEN** its release build succeeds

#### Scenario: App has no keep rule for the library
- **WHEN** an app with code shrinking enabled adds the library without a keep rule for it
- **THEN** its release build succeeds
