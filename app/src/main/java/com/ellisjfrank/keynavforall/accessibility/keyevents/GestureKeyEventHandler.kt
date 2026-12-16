package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.view.KeyEvent
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.focus.FocusManager
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow


internal class GestureKeyEventHandler(
    handlerScope: CoroutineScope,
): InternalKeyEventHandler(handlerScope) {
    val upKeyCodes = listOf(
        KeyEvent.KEYCODE_5,
        KeyEvent.KEYCODE_NUMPAD_5,
    )

    val downKeyCodes = listOf(
        KeyEvent.KEYCODE_8,
        KeyEvent.KEYCODE_NUMPAD_7,
    )

    val leftKeyCodes = listOf(
        KeyEvent.KEYCODE_7,
        KeyEvent.KEYCODE_NUMPAD_7,
    )

    val rightKeyCodes = listOf(
        KeyEvent.KEYCODE_9,
        KeyEvent.KEYCODE_NUMPAD_9,
    )

    override val trackedKeyCodes: List<Int> = mutableListOf<Int>().apply {
        addAll(upKeyCodes)
        addAll(downKeyCodes)
        addAll(leftKeyCodes)
        addAll(rightKeyCodes)
    }.toList()

    override var isActive = false

    private val focusManager get() = KeyNavForAllAccessibilityService.instance?.focusManager

    override fun handleEventInner(event: InnerKeyEvent) {
        when {
            upKeyCodes.contains(event.keyCode) -> focusManager?.gesture(FocusManager.GestureDirection.UP)
            downKeyCodes.contains(event.keyCode) -> focusManager?.gesture(FocusManager.GestureDirection.DOWN)
            leftKeyCodes.contains(event.keyCode) -> focusManager?.gesture(FocusManager.GestureDirection.LEFT)
            rightKeyCodes.contains(event.keyCode) -> focusManager?.gesture(FocusManager.GestureDirection.RIGHT)
        }
    }
}