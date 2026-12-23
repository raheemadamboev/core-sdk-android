# Design

## Context

See proposal.md for the motivation. `removeExtension()` trims the text and cuts `extension().length + 1` characters from its end. `extension()` returns the extension without the spaces around it, so the cut is too short by the number of spaces after the dot.

A trial in a copy of the project returned this:

| Text | Now | With the fix |
| --- | --- | --- |
| `notes. txt` | `notes.` | `notes` |
| `notes.  txt` (two spaces) | `notes. ` (with a space at the end) | `notes` |
| `notes.tar. gz` | `notes.tar.` | `notes.tar` |
| `. txt` | `.` | empty text |
| `notes .txt` | `notes ` (with a space at the end) | `notes ` (with a space at the end) |

On the Pixel 9a, `ic_test. png` and `data_test. json` returned 0 with the current code and the right resource id with the fix.

## Goals / Non-Goals

**Goals:**

- The end of the name is found from the dot itself, not from the length of the extension.

**Non-Goals:**

- Changes to `extension()`, `isJsonExtension()` or `isPdfExtension()`. They already ignore the spaces.
- Telling a file name from a sentence. The text after the last dot counts as an extension, so `Dr. Smith` becomes `Dr`. It becomes `Dr.` today, which is no more useful.

## Decisions

### Cut at the last dot

```kotlin
fun String.removeExtension(): String {
    if (extension() == null) return this
    return trim().substringBeforeLast(".")
}
```

When `extension()` finds an extension, the trimmed text always has a dot before it, and `extension()` looks for the same last dot. Old and new code were compared on all 5461 texts of up to 6 characters made of a letter, a dot, a space and a tab. They differ on 700, and in each of those a space or tab follows the last dot.

Alternatives:

- **Count the spaces as well.** It gives the same result with more code, and keeps two places that must agree on what an extension is.
- **Treat `notes. txt` as a name without an extension.** `extension()` returns `txt` for it, and `isPdfExtension()` accepts `notes. pdf`, so the functions would contradict each other.
- **Leave it and correct the KDoc.** The resource lookups would still miss resources that exist.

### Keep a space before the dot

`notes .txt` still becomes `notes ` with the space, as Raheem decided. The space is part of the name, and it is there today, so nothing changes for a caller. A caller that does not want it can call `trimEnd()`.

### Leave the KDoc

It says that the extension is removed with its dot, which is true for every name after the fix.

## Risks / Trade-offs

- [An app outside `~/Gravity/projects` relies on the dot that stays] → Accepted. The result contradicts the KDoc, and only names with a space or tab after the last dot change.
