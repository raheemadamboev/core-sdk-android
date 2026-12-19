# Design

## Context

See `proposal.md` for the motivation. These constraints shape the approach:

- Production apps use this library through JitPack, so a clean build here does not prove that they still build.
- AGP copies the library's `compileSdk` into the AAR as the minimum every consumer must compile against, minor level included.
- The test helpers ship in `src/main` and JUnit is `compileOnly`, so the library has classes whose supertypes are missing in an app.
- Gravity apps keep every library class with `-keep class xyz.teamgravity.coresdkandroid.** { *; }`. The rule is intentional.
- The project has no tests and no test setup.

The whole combination was tried in a scratch copy first. It built with no source changes for the upgrade, no Kotlin warnings and no Gradle deprecations.

## Goals / Non-Goals

**Goals:**

- The latest stable version of everything, with no more build changes for consumers than the upgrade needs.
- A 1.0.49 that minified apps can use as it is.

**Non-Goals:**

- Adding a test setup to the project.
- Replacing the deprecated call in `Context.setLocale`. It changes resources in place by contract, and the replacement returns a new `Context`.
- Removing the other suppressed deprecations. They are the branches for Android versions below the replacement API, and minSdk is 26.
- Moving DataStore to `DataStore.Builder` or `datastore-tink`. Neither is required, and Tink would change how stored values are encrypted.
- Updating the sibling libraries.

## Decisions

### Take the newest stable Gradle, AGP and Kotlin together

Kotlin 2.5.0 lists Gradle up to 9.8.1 and AGP up to 9.4.1 as fully supported, and allows newer versions with possible deprecation warnings. The trial build showed none. The current set is past the range of Kotlin 2.4.21 in the same way.

*Alternative:* stay on Gradle 9.8.1 and AGP 9.4.1. Rejected, because AGP 9.4.1 itself causes the only Gradle deprecation in the build, and 9.5 fixes it.

### Split the compile SDK into major and minor, and pin the AAR to the major level

The catalog entry `sdk-compile` becomes `sdk-compile-major` and `sdk-compile-minor`. `aarMetadata.minCompileSdk` is set from `sdk-compile-major`, so the AAR asks for 37.0. The library uses no API newer than 37.0 that a consumer compiles against, and core-ktx asks for 37.0 as well.

*Alternative:* leave the default of 37.2. Rejected, because every consumer would have to move to 37.2 and AGP 9.4 for nothing in return.

### Fix R8 in the library's consumer rules

`-dontwarn org.junit.jupiter.api.extension.**` goes into `proguard-rules.pro`, which already ships to every app. In a minified test app the build failed without it and passed with it.

*Alternatives:* a rule in every app, which each new app would have to repeat; JUnit as `implementation`, which would put it into release builds; a separate artifact for the test helpers, which is cleaner but moves classes that consumers import.

### Name the minor checks `atLeast37Minor1()` and `atLeast37Minor2()`

They follow `atLeast37()` and read as "API 37, minor release 2". They compare `SDK_INT_FULL`, which exists only from API 36, so `atLeast36()` guards them.

*Alternatives:* `atLeast37_2()`, which breaks Kotlin naming; `atLeast(major, minor)`, which lint cannot treat as a guard, because the annotation takes a single level and not a major and minor pair.

### Drop the value from the log message

The message still says that encryption failed. `CryptoManagerImp` already logs the cause.

### Stay on JUnit 5

5.14.5 is the latest JUnit 5 release, and JUnit 5 is what the Gravity test setup uses. Lint keeps suggesting 6.1.3; that warning is expected.

## Risks / Trade-offs

- [DataStore 1.3.0 cannot read existing files, which would reset data in every app] → On the JVM, 1.2.1 and 1.3.0 read each other's files and wrote identical bytes. The tasks repeat the check on a device with the real library.
- [A consumer is on Kotlin 2.3 or older] → Its build fails at compile time with a message that names the Kotlin version, so it cannot reach users. The release notes have to say it.
- [The pinned minimum hides a later use of a 37.1 or 37.2 type in the public API] → Nothing checks this automatically. `CLAUDE.md` says when to raise it.
- [No automated tests cover the code changes] → Lint, the public API comparison and a minified consumer app stand in for them.

## Migration Plan

1. Release 1.0.49 as usual: merge, then tag. JitPack installs API 37.2 by itself, as it did for 37.0.
2. Update consumers one at a time. Those on Kotlin 2.3 or older update Kotlin first.

To roll back, release a new version with the old dependency versions. DataStore 1.2.1 reads the files that 1.3.0 writes, so no data is lost.
