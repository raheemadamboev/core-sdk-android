package xyz.teamgravity.coresdkandroid.coroutine

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

/**
 * Runs [block] while this mutex is locked. A coroutine that already holds the mutex through this function runs [block]
 * right away instead of waiting for itself, and so do the coroutines that it starts.
 *
 * @param block
 * Code to run.
 * @return Result of [block].
 */
suspend fun <T> Mutex.withReentrantLock(block: suspend () -> T): T {
    val key = ReentrantMutexContextKey(this)
    if (coroutineContext[key] != null) return block()
    return withContext(ReentrantMutexContextElement(key)) {
        withLock { block() }
    }
}

/**
 * Marks a coroutine as the holder of a mutex.
 *
 * @property key
 * Key of the mutex that the coroutine holds.
 */
class ReentrantMutexContextElement(
    override val key: ReentrantMutexContextKey
) : CoroutineContext.Element

/**
 * Identifies the [ReentrantMutexContextElement] of one mutex in a coroutine context.
 *
 * @property mutex
 * Mutex that the key stands for.
 */
data class ReentrantMutexContextKey(
    val mutex: Mutex
) : CoroutineContext.Key<ReentrantMutexContextElement>