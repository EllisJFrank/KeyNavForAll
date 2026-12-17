package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.util.Log
import android.view.KeyEvent
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.focus.FocusManager
import kotlinx.coroutines.CoroutineScope

internal class NavigationKeyEventHandler(
    handlerScope: CoroutineScope
): InternalKeyEventHandler(handlerScope) {
    private val upKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_UP)
    private val downKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_DOWN)
    private val leftKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_LEFT)
    private val rightKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_RIGHT)
    private val centerKeyCodes = listOf(
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
    )

    override val trackedKeyCodes = mutableListOf<Int>().apply {
        addAll(upKeyCodes)
        addAll(downKeyCodes)
        addAll(leftKeyCodes)
        addAll(rightKeyCodes)
        addAll(centerKeyCodes)
    }

    override var isActive = false

    private val focusManager get() = KeyNavForAllAccessibilityService.instance?.focusManager

    override suspend fun handleEventInner(event: InnerKeyEvent) {
        val keyCode = event.keyCode

        val result = when {
            upKeyCodes.contains(keyCode) -> focusManager?.focusUp()
            downKeyCodes.contains(keyCode) -> focusManager?.focusDown()
            leftKeyCodes.contains(keyCode) -> focusManager?.focusLeft()
            rightKeyCodes.contains(keyCode) -> focusManager?.focusRight()
            centerKeyCodes.contains(keyCode) -> focusManager?.click()
            else -> null
        }

        if (result != true) {
            Log.w(this::class.simpleName, "was not able to execute navigation event")
        }
    }
}