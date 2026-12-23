package xyz.teamgravity.coresdkandroid.coroutine

import kotlinx.coroutines.CancellableContinuation
import kotlin.coroutines.resume

/**
 * Resumes the coroutine. Does nothing when it was already resumed or cancelled.
 *
 * @param result
 * Value that the suspended call returns.
 */
fun <T> CancellableContinuation<T?>.safelyResume(result: T?) {
    if (isActive) resume(result)
}

/**
 * Resumes the coroutine. Does nothing when it was already resumed or cancelled.
 *
 * @param result
 * Value that the suspended call returns.
 */
fun CancellableContinuation<Boolean>.safelyResume(result: Boolean) {
    if (isActive) resume(result)
}

/**
 * Resumes the coroutine. Does nothing when it was already resumed or cancelled.
 */
fun CancellableContinuation<Unit>.safelyResume() {
    if (isActive) resume(Unit)
}