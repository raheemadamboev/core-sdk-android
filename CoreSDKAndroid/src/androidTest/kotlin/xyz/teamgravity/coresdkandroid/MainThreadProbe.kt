package xyz.teamgravity.coresdkandroid

import android.os.Looper
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class MainThreadProbe {

    private companion object {
        const val TIMEOUT_SECONDS = 5L
    }

    private val main: CompletableFuture<Boolean> = CompletableFuture()

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    fun record() {
        main.complete(Looper.getMainLooper().isCurrentThread)
    }

    // Waits in real time, because the recorded call happens on another thread.
    fun awaitMain(): Boolean {
        return main.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }
}
