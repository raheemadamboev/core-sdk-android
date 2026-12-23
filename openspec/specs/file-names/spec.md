# file-names Specification

## Purpose

Lets apps work with the parts of a file name, such as the name without its extension, also when the name was typed by a user or comes from a download.

## Requirements

### Requirement: Name without its extension
The library SHALL remove the last extension of a file name together with its dot, and the spaces around the whole name.

#### Scenario: Name with one extension
- **WHEN** an app removes the extension of `notes.txt`
- **THEN** it gets `notes`

#### Scenario: Name with two extensions
- **WHEN** an app removes the extension of `notes.tar.gz`
- **THEN** it gets `notes.tar`

#### Scenario: Spaces around the name
- **WHEN** an app removes the extension of a name with a space before and after `notes.txt`
- **THEN** it gets `notes`

### Requirement: Spaces after the dot belong to the extension
The library SHALL remove the dot, and all spaces and tabs between it and the extension, together with the extension.

#### Scenario: One space after the dot
- **WHEN** an app removes the extension of `notes. txt`
- **THEN** it gets `notes`

#### Scenario: Several spaces or a tab after the dot
- **WHEN** an app removes the extension of a name with two spaces, or with a tab, between `notes.` and `txt`
- **THEN** it gets `notes`

#### Scenario: Space after the last of two dots
- **WHEN** an app removes the extension of `notes.tar. gz`
- **THEN** it gets `notes.tar`

#### Scenario: Nothing before the dot
- **WHEN** an app removes the extension of `. txt`
- **THEN** it gets an empty text

### Requirement: Spaces before the dot belong to the name
The library SHALL keep the spaces that stand directly before the dot of the extension.

#### Scenario: Space before the dot
- **WHEN** an app removes the extension of `notes .txt`
- **THEN** it gets `notes` with one space at the end

### Requirement: Name that has no extension
The library SHALL return a name that has no extension unchanged. A dot with nothing but spaces after it is not an extension.

#### Scenario: Name without a dot
- **WHEN** an app removes the extension of `notes`
- **THEN** it gets `notes`

#### Scenario: Dot with only a space after it
- **WHEN** an app removes the extension of `notes.` followed by a space
- **THEN** it gets the same text, with the dot and the space

### Requirement: Resources are found by file name
The library SHALL find a drawable or raw resource of the app by its name, with or without a file extension, and with or without spaces between the dot and the extension.

#### Scenario: Name with or without an extension
- **WHEN** an app has the drawable `ic_test` and looks up `ic_test` or `ic_test.png`
- **THEN** it gets the resource id of the drawable

#### Scenario: Space after the dot
- **WHEN** an app has the drawable `ic_test` and the raw file `data_test`, and looks up `ic_test. png` and `data_test. json`
- **THEN** it gets the resource id of each

#### Scenario: Missing resource
- **WHEN** an app looks up a name that none of its resources has
- **THEN** it gets 0
