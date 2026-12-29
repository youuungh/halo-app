package com.ninezero.halo.core.util

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppReturnMonitor @Inject constructor() {

    val awayMillis: Flow<Long> = callbackFlow {
        var leftAt: Long? = null
        val observer = object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                leftAt?.let { trySend(SystemClock.elapsedRealtime() - it) }
                leftAt = null
            }

            override fun onStop(owner: LifecycleOwner) {
                leftAt = SystemClock.elapsedRealtime()
            }
        }
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        lifecycle.addObserver(observer)
        awaitClose { lifecycle.removeObserver(observer) }
    }
}
