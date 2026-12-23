package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher

/**
 * Provides one [StandardTestDispatcher] as all three dispatchers. New coroutines wait until [scheduler] runs them.
 *
 * @param scheduler
 * Scheduler that keeps the virtual time of the coroutines.
 */
class StandardTestDispatcherProvider(
    scheduler: TestCoroutineScheduler
) : DispatcherProvider {
    private val dispatcher: TestDispatcher = StandardTestDispatcher(scheduler)

    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}