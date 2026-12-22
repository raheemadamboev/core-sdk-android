# update Specification

## Purpose

Tells apps when Google Play has a new version for them, whether the user must install it, and when it is ready to install, and runs the update without getting in the user's way more than needed.

## Requirements

### Requirement: The release priority decides the kind of an available update
The library SHALL treat an available update with a release priority of 4 or 5 as forced, and one with a lower priority as optional.

#### Scenario: High priority
- **WHEN** Google Play offers an update with priority 5
- **THEN** the app is told that a forced update is available

#### Scenario: Low priority
- **WHEN** Google Play offers an update with priority 2
- **THEN** the app is told that an optional update is available

#### Scenario: No update
- **WHEN** Google Play has no update for the app
- **THEN** the app is told nothing

### Requirement: An optional update is offered once, a forced one on every check
The library SHALL announce an available optional update once for as long as the app keeps running, and an available forced update on every check. An announcement counts only when the app received it.

#### Scenario: Second check with an optional update
- **WHEN** an optional update was announced and the app checks again
- **THEN** the app is told nothing

#### Scenario: Second check with a forced update
- **WHEN** a forced update was announced, the user did not start it, and the app checks again
- **THEN** the app is told again that a forced update is available

#### Scenario: Nobody was listening
- **WHEN** a check finds an optional update while the app does not listen, and the app later listens and checks again
- **THEN** the app is told that an optional update is available

### Requirement: Only an interrupted forced update asks to be resumed
When a check finds an update in progress, the library SHALL ask the app to start it again only if it is a forced update.

#### Scenario: Forced update interrupted
- **WHEN** a forced update was started, is still in progress, and the app checks
- **THEN** the app is asked to start the update right away

#### Scenario: Optional update downloads
- **WHEN** an optional update downloads in the background and the user returns to the app
- **THEN** the app is told nothing

#### Scenario: App restarted during an optional download
- **WHEN** the app is restarted while an optional update downloads, checks once, and the download then finishes
- **THEN** the check announces nothing, and the finished download is announced

### Requirement: An update in progress keeps its kind
The library SHALL treat an update in progress as the kind it was started with, whatever priority Google Play reports meanwhile. When the app was restarted since, the library SHALL use the reported priority, and SHALL treat the update as optional when there is none.

#### Scenario: Priority missing while the app keeps running
- **WHEN** the app starts a forced update, Google Play stops reporting its priority, and the app checks and starts the update again
- **THEN** the app is asked to start it, and it continues as a forced update

#### Scenario: App restarted, priority reported
- **WHEN** the app is restarted during a forced update and Google Play still reports priority 5
- **THEN** the app is asked to start the update right away

#### Scenario: App restarted, priority missing
- **WHEN** the app is restarted during an update and Google Play reports no priority
- **THEN** the app is not asked to start the update

### Requirement: A finished download is announced once
The library SHALL tell the app that an update is ready to install once for as long as the app keeps running, and SHALL announce nothing else about that update afterwards. The announcement counts only when the app received it.

#### Scenario: Download finishes while the app runs
- **WHEN** an optional update that the app started finishes downloading
- **THEN** the app is told that the update is ready to install

#### Scenario: Download finished before the app started
- **WHEN** the app starts after an update finished downloading, and checks
- **THEN** the app is told that the update is ready to install

#### Scenario: Check after the announcement
- **WHEN** the finished download was announced, the user did not install it, and the app checks again
- **THEN** the app is told nothing

#### Scenario: Nobody was listening
- **WHEN** the download finishes while the app does not listen, and the app later listens and checks
- **THEN** the app is told that the update is ready to install

### Requirement: Google Play confirms a finished download
The library SHALL announce a finished download only when Google Play itself reports it as downloaded, whatever other apps on the device claim.

#### Scenario: Another app claims that the download finished
- **WHEN** an update was started and another app sends the message that Google Play sends for a finished download
- **THEN** the app is told nothing

#### Scenario: Real download after a false claim
- **WHEN** another app sent such a message and the update then really finishes downloading
- **THEN** the app is told once that the update is ready to install

#### Scenario: Google Play cannot be asked
- **WHEN** a download finishes, Google Play does not answer the confirmation, and the app checks again later
- **THEN** the app is told on that check that the update is ready to install

### Requirement: Starting an update never crashes the app
When the screen that asked for the update is gone before Google Play answers, the library SHALL NOT start the update and SHALL NOT crash the app, and SHALL offer the update again on the next check.

#### Scenario: Screen closed while waiting
- **WHEN** the user accepts an optional update and leaves the screen before Google Play answers
- **THEN** the app keeps running and no update starts

#### Scenario: Next check
- **WHEN** an optional update could not start because its screen was gone, and the app checks again
- **THEN** the app is told again that an optional update is available

### Requirement: Failed requests to Google Play stay silent
When Google Play cannot be asked about updates, the library SHALL announce nothing and start nothing.

#### Scenario: Check fails
- **WHEN** the app checks and the request to Google Play fails
- **THEN** the app is told nothing

#### Scenario: Start fails
- **WHEN** the app starts an update and the request to Google Play fails
- **THEN** no update starts and the app keeps running

### Requirement: Apps can stop following a download
After the app stops the library from following a download, the library SHALL NOT announce that the download finished until the app checks or starts an update again.

#### Scenario: Stopped during the download
- **WHEN** the app stops following and the download then finishes
- **THEN** the app is told nothing

#### Scenario: Check after stopping
- **WHEN** the app stopped following, the download finished, and the app checks
- **THEN** the app is told that the update is ready to install
