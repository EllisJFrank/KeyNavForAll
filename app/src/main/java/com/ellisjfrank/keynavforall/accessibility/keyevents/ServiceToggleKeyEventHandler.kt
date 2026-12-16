package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.util.Log
import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope

internal class ServiceToggleKeyEventHandler(
    handlerScope: CoroutineScope
): InternalKeyEventHandler(handlerScope) {
    val toggleKeys = listOf(
        KeyEvent.KEYCODE_STAR,
        KeyEvent.KEYCODE_NUMPAD_MULTIPLY,
        KeyEvent.KEYCODE_COMMA
    )

    override val trackedKeyCodes = mutableListOf<Int>().apply {
        addAll(toggleKeys)
    }.toList()

    override var isActive: Boolean
        set(_) {}
        get() {
            return true
        }

    override fun handleEventInner(event: InnerKeyEvent) {
        Log.d(this::class.simpleName, "received key event")

        if (event.isLongPress) {
            Log.d(this::class.simpleName, "received long press, toggling active")
            KeyEventHandler.isActive = !KeyEventHandler.isActive
        }
    }
}