package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestDispatcher

/**
 * Provides an existing test dispatcher as all three dispatchers.
 *
 * @param dispatcher
 * Test dispatcher to provide.
 */
class TestDispatcherProvider(
    dispatcher: TestDispatcher
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}