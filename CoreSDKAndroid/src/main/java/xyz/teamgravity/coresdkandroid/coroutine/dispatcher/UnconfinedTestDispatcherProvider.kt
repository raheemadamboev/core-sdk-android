package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/**
 * Provides one [UnconfinedTestDispatcher] as all three dispatchers. New coroutines start right away.
 *
 * @param scheduler
 * Scheduler that keeps the virtual time of the coroutines.
 */
class UnconfinedTestDispatcherProvider(
    scheduler: TestCoroutineScheduler
) : DispatcherProvider {
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(scheduler)

    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}