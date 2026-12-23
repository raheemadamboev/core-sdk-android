# dark-mode Specification

## Purpose

Lets apps ask whether the system is in dark mode right now, and separately whether their own screen is, because an app can choose a theme that differs from the system's.

## Requirements

### Requirement: Check the current state of the system
The library SHALL offer a check that tells whether the system is in dark mode at the moment of the call, whatever turned dark mode on or off.

#### Scenario: Dark theme always on
- **WHEN** the user turned the dark theme on and the check runs
- **THEN** it returns true

#### Scenario: Dark theme off
- **WHEN** the dark theme is off, nothing else turns it on, and the check runs
- **THEN** it returns false

#### Scenario: Schedule while the system is dark
- **WHEN** the dark theme follows a schedule, the system is dark, and the check runs
- **THEN** it returns true

#### Scenario: Schedule while the system is light
- **WHEN** the dark theme follows a schedule, the system is light, and the check runs
- **THEN** it returns false

#### Scenario: Schedule that Android has not applied yet
- **WHEN** the dark hours have started, Android still waits for the screen to turn off before it changes the theme, and the check runs
- **THEN** it returns false

#### Scenario: Battery saver
- **WHEN** the dark theme is off, battery saver makes the system dark, and the check runs
- **THEN** it returns true

### Requirement: The app's own theme does not change the system check
The system check SHALL ignore a theme that the app applies to its own resources or contexts.

#### Scenario: App in dark theme on a light system
- **WHEN** the system is light, the app made its own resources dark, and the system check runs
- **THEN** it returns false

#### Scenario: Context in light theme on a dark system
- **WHEN** the system is dark and the system check runs on a context that the app made light
- **THEN** it returns true

### Requirement: A night mode registered with Android replaces the system state
When the app registered a night mode for itself with Android, the system check SHALL return that choice, because Android reports it to the app in place of the system's state.

#### Scenario: App registered dark mode on a light system
- **WHEN** the system is light, the app registered dark mode for itself, Android has applied it, and the system check runs
- **THEN** it returns true

#### Scenario: App returns to the system's mode
- **WHEN** the app registered the automatic mode after that, Android has applied it, and the system check runs
- **THEN** it returns the state of the system again

### Requirement: Check the theme of a context
The library SHALL offer a check that tells whether a context uses dark mode, which includes a theme that the app chose for it.

#### Scenario: Context in dark theme
- **WHEN** the check runs on a context whose resources use dark mode
- **THEN** it returns true, also on a light system

#### Scenario: Context in light theme
- **WHEN** the check runs on a context whose resources use light mode
- **THEN** it returns false, also on a dark system
