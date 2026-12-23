# serialization Specification

## Purpose

Lets apps move data between JSON elements and plain Kotlin values, so that code without a model class for the data can still read and write it.

## Requirements

### Requirement: Whole numbers become integers
The library SHALL extract a JSON integer as an `Int`, or as a `Long` when it does not fit in an `Int`.

#### Scenario: Number that fits in an Int
- **WHEN** an app extracts the JSON number `7`
- **THEN** it gets the `Int` 7

#### Scenario: Number that fits only in a Long
- **WHEN** an app extracts the JSON number `9223372036854775807`
- **THEN** it gets the `Long` 9223372036854775807

### Requirement: Other numbers become a Double
The library SHALL extract every JSON number that is not extracted as an `Int` or a `Long` as a `Double`, whatever its value, so that the type does not depend on how many digits the number has.

#### Scenario: Short decimal
- **WHEN** an app extracts the JSON number `19.99`
- **THEN** it gets the `Double` 19.99

#### Scenario: Decimal with more digits than a Float holds
- **WHEN** an app extracts the JSON number `3.141592653589793` or `1234567.89`
- **THEN** it gets the `Double` with the same digits

#### Scenario: Whole number written as a decimal
- **WHEN** an app extracts the JSON number `5.0`
- **THEN** it gets the `Double` 5.0

#### Scenario: Whole number too large for a Long
- **WHEN** an app extracts the JSON number `12345678901234567890`
- **THEN** it gets the `Double` closest to it

#### Scenario: Number too large for a Double
- **WHEN** an app extracts the JSON number `1e400` or `-1e400`
- **THEN** it gets positive or negative infinity as a `Double`

#### Scenario: Decimal inside an object or an array
- **WHEN** an app extracts a JSON object or array that contains the number `19.99`
- **THEN** the map or list contains the `Double` 19.99

### Requirement: Doubles survive a round trip
The library SHALL return the same `Double` when an app converts a finite `Double` to JSON and extracts it again.

#### Scenario: Round trip of a Double
- **WHEN** an app converts the `Double` 3.141592653589793 to JSON and extracts it
- **THEN** it gets the `Double` 3.141592653589793

#### Scenario: Round trip of the largest Double
- **WHEN** an app converts the largest finite `Double` to JSON and extracts it
- **THEN** it gets the same `Double`, not infinity
