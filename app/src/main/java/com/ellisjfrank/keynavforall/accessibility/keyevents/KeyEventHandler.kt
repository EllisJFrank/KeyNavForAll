package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object KeyEventHandler {
    val handlerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val innerHandlers: List<InternalKeyEventHandler> = listOf(
        SwipeKeyEventHandler(handlerScope),
        ServiceToggleKeyEventHandler(handlerScope),
        NavigationKeyEventHandler(handlerScope),
    )

    private var _isActive = false
    var isActive: Boolean
        get() = _isActive
        set(value) {
            _isActive = value

            for (innerHandler in innerHandlers) {
                innerHandler.isActive = value
            }
        }

    fun handleEvent(event: KeyEvent): Boolean {
        val handler = innerHandlers.find { handler ->
            handler.trackedKeyCodes.contains(event.keyCode) && handler.isActive
        } ?: return false

        return handler.handleEvent(event)
    }
}