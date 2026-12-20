# Proposal

## Why

The library got its first unit tests in 1.0.49, but nothing shows which code they reach. A coverage report makes the untested code visible, so later test work can start where it matters most.

## What Changes

- Add the Kover Gradle plugin 0.9.11, the latest release.
- `./gradlew :CoreSDKAndroid:koverHtmlReportDebug` runs the local unit tests and writes an HTML coverage report.
- The report leaves out only the generated `BuildConfig`. Classes that need Android stay in it, although local tests cannot reach them: some hold real logic, and hiding them would make the number look better than it is.
- Coverage is reported, never enforced. There is no minimum, so low coverage fails no build.
- `CLAUDE.md` describes the command and what the report cannot measure.

The report starts at about 23% of lines (141 of 607).

**Out of scope**

- New tests. About 143 more lines can be tested without changing production code: `result`, `serialization`, `time`, `coroutine`, `collection`, the string and number extensions and `UpdateManager.Type`.
- An internal constructor for `ReviewManagerImp` and `UpdateManagerImp`, which create their Play clients themselves and so cannot run in local tests. It would open up about 115 more lines.
- Removing `Result.toString()`, which never runs because `Success` and `Error` are data classes and generate their own.
- A minimum coverage rule. The repo has no CI that would run it.

## Capabilities

### New Capabilities

None. This is build tooling, and the behavior of the library does not change.

### Modified Capabilities

None. `.openspec.yaml` sets `skip_specs: true`.

## Impact

- **Build files:** `gradle/libs.versions.toml`, `build.gradle.kts` and `CoreSDKAndroid/build.gradle.kts`.
- **Docs:** `CLAUDE.md`.
- **Code and public API:** no changes.
- **Consumers and JitPack:** no changes. In a trial copy of the project, the JitPack command ran no Kover task, and the AAR, POM, module file, sources and javadoc were byte-identical with and without the plugin.
- **Gradle:** Kover 0.9.11 adds two deprecation warnings, for `Task.getAnt()`, which is scheduled for removal in Gradle 10, and for `Configuration.setVisible`, scheduled for removal in Gradle 11. Kover needs an update before this project moves to Gradle 10.
