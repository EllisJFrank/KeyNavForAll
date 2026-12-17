package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.util.Log
import android.view.KeyEvent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal abstract class InternalKeyEventHandler(
    val handlerScope: CoroutineScope,
) {
    abstract val trackedKeyCodes: List<Int>
    abstract var isActive: Boolean

    // Map of key code to it's tracked down event
    private val trackedDownPresses = mutableMapOf<Int, TrackedDownEvent>()
    private val exceptionHandler = CoroutineExceptionHandler { _, e ->
        Log.e(this::class.simpleName, "Could not execute key event", e)
    }

    fun handleEvent(event: KeyEvent): Boolean {
        Log.d(this::class.simpleName, "handling event: $event")

        if (!trackedKeyCodes.contains(event.keyCode)) {
            Log.d(this::class.simpleName, "not one of this handler keycodes, returning false")
            return false
        }

        if (event.action == KeyEvent.ACTION_UP) {
            Log.d(this::class.simpleName, "event was ACTION_UP, handling up event")
            return handleUpEvent(event)
        }

        if (!isActive) {
            Log.d(this::class.simpleName, "this handler is not active, returning false")
            return false
        }

        if (event.action != KeyEvent.ACTION_DOWN) {
            return false
        }

        Log.d(this::class.simpleName, "starting to track down event")
        trackDownEvent(event)

        val innerKeyEvent = InnerKeyEvent(
            event.keyCode,
            false
        )

        handlerScope.launch(Dispatchers.Default + exceptionHandler) {
            handleEventInner(innerKeyEvent)
        }

        return true
    }

    private fun trackDownEvent(event: KeyEvent) {
        require(event.action == KeyEvent.ACTION_DOWN)

        val trackingJob = handlerScope.launch {
            delay(LONG_CLICK_TIMEOUT.milliseconds)
            ensureActive()

            val innerKeyEvent = InnerKeyEvent(
                event.keyCode,
                true,
            )

            handlerScope.launch(exceptionHandler) {
                handleEventInner(innerKeyEvent)
            }
        }

        trackedDownPresses[event.keyCode] = TrackedDownEvent(
            trackingJob,
            event
        )
    }

    private fun handleUpEvent(event: KeyEvent): Boolean {
        require(event.action == KeyEvent.ACTION_UP)

        val downPress = trackedDownPresses[event.keyCode]

        if (downPress == null) {
            return false
        } else {
            downPress.trackingJob.cancel()
            trackedDownPresses.remove(downPress.event.keyCode)

            return true
        }
    }

    private data class TrackedDownEvent(
        val trackingJob: Job,
        val event: KeyEvent,
    )

    // This gets called if the action is a down press, and if trackedKeyCodes contains this event's keycode
    abstract suspend fun handleEventInner(event: InnerKeyEvent)

    class InnerKeyEvent(
        val keyCode: Int,
        val isLongPress: Boolean,
    )
}