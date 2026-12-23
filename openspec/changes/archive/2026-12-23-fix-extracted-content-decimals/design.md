# Design

## Context

See proposal.md for the motivation. `extractedContent` tries the types of an unquoted JSON value one after another and returns the first that parses: Boolean, Int, Long, Float, Double, then the text itself. The Double step never runs, because `floatOrNull` accepts every text that `doubleOrNull` accepts and rounds it. `toExtractedMap()` calls `extractedContent` for each value.

The compiled library, run on sample numbers, returned this. The last column is the same chain without the Float step:

| JSON | Now | Now, read with `(x as Number).toDouble()` | Without the Float step |
| --- | --- | --- | --- |
| `0.1` | `0.1F` | `0.10000000149011612` | `0.1` |
| `19.99` | `19.99F` | `19.989999771118164` | `19.99` |
| `1234567.89` | `1234567.9F` | `1234567.875` | `1234567.89` |
| `12345678901234567890` | `1.2345679E19F` | `1.2345679395506094E19` | `1.2345678901234567E19` |
| `1e39` | `Infinity` as a Float | `Infinity` | `1.0E39` |
| `1e400` | `Infinity` as a Float | `Infinity` | `Infinity` |

Of the prices from 0.01 to 99.99, 9600 of 9999 come back changed when read as a Double now. Without the Float step, none of 200,000 random Doubles changed in a round trip through `toJsonElement()`.

## Goals / Non-Goals

**Goals:**

- The type of an extracted number depends only on whether it is extracted as an integer, never on how many digits it has.

**Non-Goals:**

- Keeping every digit of numbers that a Double cannot hold.
- Restoring the exact Kotlin type a number had before `toJsonElement()`. JSON does not record it: a small `Long` already comes back as an `Int`.
- Changes to `toJsonElement()`, `toJsonObject()` or `CoreJson`.

## Decisions

### Drop the Float step

Remove `floatOrNull` from the chain, so everything after the Long step is a Double. Android's own `org.json` parser uses the same order: Int, Long, Double.

Alternatives:

- **A Float when it keeps every digit, a Double otherwise.** The type would depend on the value: `price as Double` would work for one price and crash on the next.
- **`BigDecimal`.** It keeps every digit, but every caller would have to convert it, and no caller needs it.
- **Keep the Float and only document it.** Callers would still get wrong values from numbers as short as `0.1`.

### Keep infinity for numbers too large for a Double

`1e400` stays `Infinity`, which is what `double` of kotlinx.serialization returns. Falling through to the text would turn a number into a String without a warning, and throwing would make one bad number fail a whole map. The KDoc states it.

### Change the existing property

No new function and no deprecation. No project in `~/Gravity/projects` uses the package, and 1.0.49 is not released.

### KDoc

> Value of the element as a string, boolean, number, list, map or null. A whole number is an `Int`, or a `Long` when it does not fit. Every other number is a `Double`, which is infinite when the number is too large for it.

## Risks / Trade-offs

- [An app outside `~/Gravity/projects` casts a decimal to `Float` and crashes after the update] → The proposal marks the change as breaking, so it can go into the release notes of 1.0.49. `(x as Number).toFloat()` works before and after.
- [A `Float` put through `toJsonElement()` comes back as a `Double`] → Accepted. The value has the same digits, and JSON cannot tell the two apart.
