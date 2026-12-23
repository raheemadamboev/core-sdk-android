# review Specification

## Purpose

Lets apps ask the user for an in-app review only after enough use, and never again once the user has reviewed or declined.

## Requirements

### Requirement: Every monitored launch counts
The library SHALL count each launch that the app reports, for as long as the user can still be asked.

#### Scenario: Not enough launches
- **WHEN** the app requires 10 launches, the install wait has passed, and the app reports its 9th launch
- **THEN** the user is not eligible

#### Scenario: Enough launches
- **WHEN** the app requires 10 launches, the install wait has passed, and the app reports its 10th launch
- **THEN** the user is eligible

### Requirement: The install wait starts at the first monitored launch
The library SHALL measure the install wait from the first launch that the app reports, not from the moment the app was installed.

#### Scenario: App adopts the review prompt after its install
- **WHEN** an app that was installed a month ago reports its first launch, and it requires 1 launch and an install wait of 3 days
- **THEN** the user is not eligible until 3 days after that launch

### Requirement: Waiting time counts whole 24-hour periods
The library SHALL count the install wait and the reminder interval in 24-hour periods from the stored moment, regardless of calendar dates and of the device's time zone.

#### Scenario: Just short of the wait
- **WHEN** the install wait is 3 days and 72 hours minus one millisecond have passed since the first monitored launch
- **THEN** the user is not eligible

#### Scenario: Wait reached
- **WHEN** the install wait is 3 days, 72 hours have passed since the first monitored launch, and the app has reported enough launches
- **THEN** the user is eligible

#### Scenario: Midnight in between
- **WHEN** the user postpones at 23:59 with a reminder interval of 1 day, and the app reports a launch at 00:01
- **THEN** the user is not eligible

#### Scenario: Time zone change
- **WHEN** the device moves to another time zone between two reported launches
- **THEN** the waiting time is the real time that passed, unchanged by the move

### Requirement: The user becomes eligible when every condition is met
On each reported launch, the library SHALL tell the app that the user can be asked once the launch count and the install wait are met and, after a postponement, the reminder interval too.

#### Scenario: Every condition met
- **WHEN** the app has reported enough launches, the install wait has passed, and the user never postponed
- **THEN** the app is told that the user is eligible

#### Scenario: Still eligible on a later launch
- **WHEN** the user was eligible, has not reviewed, declined or postponed since, and the app reports another launch
- **THEN** the app is told again that the user is eligible

### Requirement: Postponing delays the question
After the user postpones, the library SHALL NOT tell the app that the user is eligible until the reminder interval has passed since the postponement.

#### Scenario: Within the interval
- **WHEN** the user postponed and less than the reminder interval has passed
- **THEN** a reported launch does not make the user eligible

#### Scenario: Interval passed
- **WHEN** the user postponed and the reminder interval has passed
- **THEN** the next reported launch makes the user eligible

### Requirement: Reviewing or declining ends the questions
The library SHALL never again tell the app that the user is eligible after the user starts a review or declines.

#### Scenario: Declined
- **WHEN** the user declined and the app keeps reporting launches
- **THEN** the user is never eligible again

#### Scenario: Reviewed
- **WHEN** the user started a review, whether or not the in-app review flow worked
- **THEN** the user is never eligible again

### Requirement: A failed in-app review opens the store page
When Google Play cannot provide or show the in-app review flow, the library SHALL open the app's page in Google Play instead.

#### Scenario: Review flow fails
- **WHEN** the user starts a review and Google Play cannot provide the in-app review flow
- **THEN** the app's Google Play page opens

### Requirement: Each announcement reaches one listener
The library SHALL deliver each announcement that the user is eligible to exactly one listener of the app, and SHALL keep it until a listener receives it.

#### Scenario: Two listeners
- **WHEN** two parts of the app listen and the user becomes eligible
- **THEN** only one of them receives the announcement

#### Scenario: Listener starts late
- **WHEN** the user becomes eligible before the app starts listening
- **THEN** the app receives the announcement once it starts listening

### Requirement: Review state survives library upgrades
The library SHALL keep reading the review state that earlier releases stored, so the launch count, the start of the install wait, a postponement and a decline carry over to a newer release.

#### Scenario: Update in the middle of counting
- **WHEN** an app on 1.0.48 has counted 5 launches since a first launch 4 days ago and is updated
- **THEN** the next reported launch counts as the 6th, and the install wait still starts at that first launch

#### Scenario: Declined before the update
- **WHEN** the user declined on 1.0.48 and the app is updated
- **THEN** the user is never eligible again
