# Tasks

## 1. Add Kover

- [x] 1.1 Add `kover` 0.9.11 to `[versions]` and `[plugins]` in `gradle/libs.versions.toml`, after the `junit` entries, and declare the plugin with `apply false` in the root `build.gradle.kts`; verify that `./gradlew help` succeeds
- [x] 1.2 Apply the plugin in `CoreSDKAndroid/build.gradle.kts` and add a `kover` block whose report filters exclude only `*.BuildConfig`, without a `verify` block; verify that `./gradlew :CoreSDKAndroid:koverHtmlReportDebug :CoreSDKAndroid:koverLogDebug` succeeds, prints a line coverage of about 23%, and that the report does not list `BuildConfig`
- [x] 1.3 Update `CLAUDE.md`: the report command and the path of the report (`CoreSDKAndroid/build/reports/kover/htmlDebug/index.html`), that coverage is reported and never enforced, that the report covers local tests only, so code that needs Android shows as uncovered, and that Kover needs an update before Gradle 10; verify that the command runs as written and the report is at that path

## 2. Check the published library

- [x] 2.1 Run the JitPack command from `CLAUDE.md` with a temporary Maven folder (`-Dmaven.repo.local`), once on the last commit before this change in a copy outside the repo and once on this change; verify that no Kover task runs and that the AAR, POM, module file, sources and javadoc are byte-identical
- [x] 2.2 Run `./gradlew :CoreSDKAndroid:check --warning-mode all`; verify that it succeeds, and that the only deprecations the change adds are `Task.getAnt()` and `Configuration.setVisible`, both from Kover

## Workflow follow-up

- Offer the matching edits to `gravity-android-testing` in the shared skills: the versions the Kover setup was verified with, and the filters a library needs.
- Archive the change once it is reviewed.
