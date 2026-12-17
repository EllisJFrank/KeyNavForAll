package com.ellisjfrank.keynavforall.accessibility.keyevents

import android.view.KeyEvent
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.focus.FocusManager
import com.ellisjfrank.keynavforall.settings.SwipeTimeSetting
import kotlinx.coroutines.CoroutineScope


internal class SwipeKeyEventHandler(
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
        val gestureSpeed = when (event.isLongPress) {
            true -> FocusManager.GestureSpeed.FAST
            false -> FocusManager.GestureSpeed.NORMAL
        }

        val dir = when {
            upKeyCodes.contains(event.keyCode) -> FocusManager.GestureDirection.UP
            downKeyCodes.contains(event.keyCode) -> FocusManager.GestureDirection.DOWN
            leftKeyCodes.contains(event.keyCode) -> FocusManager.GestureDirection.LEFT
            rightKeyCodes.contains(event.keyCode) -> FocusManager.GestureDirection.RIGHT
            else -> throw IllegalStateException("handleEventInner received event with keycode that doesn't belong to this handler")
        }

        val settings = KeyNavForAllAccessibilityService.instance?.settingsRepo?.settingsState
        val swipeSpeeds = settings?.value?.swipeTime ?: SwipeTimeSetting.default

        val duration = when (event.isLongPress) {
            true -> swipeSpeeds.swipeTimeQuick
            false -> swipeSpeeds.swipeTimeNormal
        }

        focusManager?.swipe(dir, duration)
    }
}