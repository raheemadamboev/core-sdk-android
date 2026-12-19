# Proposal

## Why

Android 17 QPR2 (API 37.2) is stable, and the build tools and most libraries here have newer stable releases. Version 1.0.49 is not released yet and already makes consumers rebuild, so upgrading in the same release costs them one round of updates instead of two.

Checking the upgrade also showed that 1.0.49 as it stands breaks minified apps that keep every library class, which has to be fixed before the release.

## What Changes

**Upgrade**

- Compile against API 37.2. The target level stays 37.
- Gradle 9.8.1 → 9.9.4, AGP 9.4.1 → 9.5.3, Kotlin 2.4.21 → 2.5.0.
- core-ktx 1.19.1 → 1.20.0, activity-ktx 1.13.0 → 1.13.1, DataStore 1.2.1 → 1.3.0, kotlinx-serialization 1.11.0 → 1.13.0, JUnit API 5.14.4 → 5.14.5.
- **BREAKING**: consumers need Kotlin 2.4 or newer, because older compilers cannot read code compiled with Kotlin 2.5.
- Consumers can keep compiling against API 37.0, although the library itself compiles against 37.2.

**Fixes**

- Minified apps that keep every library class build again without extra rules of their own.
- A value that fails to encrypt is no longer written to the log in plain text.

**Additions and cleanup**

- `BuildUtil` gets checks for API 37, 37.1 and 37.2.
- The opt-in for `ExperimentalEncodingApi` is removed, because the Base64 API it covered is stable.

## Capabilities

### New Capabilities

- `library-distribution`: what the published library asks of the apps that use it, such as their compile SDK and shrinker setup.
- `sdk-version-checks`: checks for the Android version a device runs, including minor releases.
- `preferences`: key-value storage for apps, covering how stored values survive upgrades and stay private.

### Modified Capabilities

None. The project has no specs yet.

## Impact

- **Build files:** `gradle/libs.versions.toml`, `CoreSDKAndroid/build.gradle.kts`, the Gradle wrapper (properties, JAR and both scripts) and `CoreSDKAndroid/proguard-rules.pro`.
- **Code:** `BuildUtil.kt` and one log message in `PreferencesImp.kt`. The upgrade itself needs no source changes.
- **Public API:** three functions are added; nothing is changed or removed.
- **Consumers:** `core-sdk-compose` is on Kotlin 2.3.21 and has to update Kotlin before it can use 1.0.49, as does any app on Kotlin 2.3 or older.
- **Docs:** `CLAUDE.md` describes the SDK level entries and the opt-ins, so it changes too.
