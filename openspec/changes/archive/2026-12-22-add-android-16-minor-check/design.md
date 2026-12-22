# Design

## Context

See `proposal.md` for the motivation. These facts shape the approach:

- `Build.VERSION.SDK_INT_FULL` exists only from API 36. It is not a constant, so the compiled check reads the field on the device, and Android 8 to 15 would fail with `NoSuchFieldError` without a guard. The `VERSION_CODES_FULL` values are constants that the compiler copies in, so they need no guard.
- `SDK_INT_FULL` encodes a release as major × 100,000 + minor: `BAKLAVA_1` is 3,600,001. API 36.1 has 435 APIs, against 87 for 37.1 and 393 for 37.2.
- The archived `upgrade-sdk-and-dependencies` design guarded the 37.1 and 37.2 checks with `atLeast36()`, the lowest guard under which the field exists.

## Goals / Non-Goals

**Goals:**

- Every minor release the SDK knows has a check of its own, which lint accepts as a guard for exactly that level.

**Non-Goals:**

- A check for API 36.0 through `SDK_INT_FULL`. `atLeast36()` already answers it.
- Checks for minor releases newer than 37.2. They come with the SDK that adds them.

## Decisions

### Name the check `atLeast36Minor1()`

It follows `atLeast37Minor1()` and `atLeast37Minor2()`, and reads as "API 36, minor release 1".

### Guard each minor check with its own major check

`atLeast36Minor1()` compares `SDK_INT_FULL` after `atLeast36()`, `atLeast37Minor1()` and `atLeast37Minor2()` after `atLeast37()`. Every check then reads the same way, and the 37 checks skip the field read on API 36. The results are the same as with `atLeast36()`, because an API 36 device reports at most 36.1, below 37.1. Lint accepts the field inside either guard, since both are 36 or higher.

*Alternative:* keep `atLeast36()` as the guard of all minor checks, as the archived design chose. It is the lowest safe guard, but it reads as if the 37 checks were about Android 16.

## Risks / Trade-offs

- [The Pixel 9a runs Android 17, so the device test sees only the true result of the new check] → The test compares against `SDK_INT_FULL` the same way as the 37 checks, and the false results on API 36.0 and older follow from the guard and the encoding, which lint and the constant values confirm.
