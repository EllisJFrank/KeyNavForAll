package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.view.KeyEvent
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow

object KeyEventHandler {
    val handlerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val innerHandlers: List<InternalKeyEventHandler> = listOf(
        GestureKeyEventHandler(handlerScope),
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

    val trackedKeyCodes: List<Int> = mutableListOf<Int>().apply {
        for (innerHandler in innerHandlers) {
            addAll(innerHandler.trackedKeyCodes)
        }
    }

    fun handleEvent(event: KeyEvent): Boolean {
        val handler = innerHandlers.find { handler ->
            handler.trackedKeyCodes.contains(event.keyCode) && handler.isActive
        } ?: return false

        return handler.handleEvent(event)
    }
}