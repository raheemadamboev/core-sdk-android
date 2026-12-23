package xyz.teamgravity.coresdkandroid.coroutine.dispatcher

import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.android.asCoroutineDispatcher

// Runs on real threads. AndroidDispatcherProvider cannot, because MainDispatcherExtension replaces its Dispatchers.Main.
class RealDispatcherProvider : DispatcherProvider {
    override val main: CoroutineDispatcher = Handler(Looper.getMainLooper()).asCoroutineDispatcher()
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}
