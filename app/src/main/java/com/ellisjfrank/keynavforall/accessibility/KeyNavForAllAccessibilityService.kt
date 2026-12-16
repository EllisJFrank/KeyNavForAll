package com.ellisjfrank.keynavforall.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.hardware.input.InputManager
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.ellisjfrank.keynavforall.focus.FocusManager
import com.ellisjfrank.keynavforall.focus.interactableChildCount
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import com.ellisjfrank.keynavforall.gesture.accessibility.AccessibilityGestureProvider
import com.ellisjfrank.keynavforall.gesture.shizuku.ShizukuGestureProvider

@SuppressLint("AccessibilityPolicy")
class KeyNavForAllAccessibilityService : AccessibilityService() {
    var isEnabled = false
    var isKeyboardShowing = false
    val focusManager: FocusManager = FocusManager(this, this)
    val gestureProvider: GestureProvider = ShizukuGestureProvider(this)

    @SuppressLint("SwitchIntDef")
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        Log.d(this::class.simpleName, "Accessibility event: $event")

        updateIsKeyboardShowing()

        if (!isEnabled) {
            return
        }

        if (event.packageName == applicationContext.packageName) {
            return
        }

        Log.d(
            this::class.simpleName,
            "Updating focusManager"
        )

        try {
            focusManager.update(rootInActiveWindow)
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "Could not update focusManager", e)
        }
    }

    val trackedDownPressed = mutableListOf<KeyEvent>()

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val result = onKeyEventInner(event)

        if (result) {
            Log.d(this::class.simpleName, "Consumed key event")
        } else {
            Log.d(this::class.simpleName, "did not consume key event")
        }

        return result
    }

    fun onKeyEventInner(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP) {
            val downPress = trackedDownPressed.find { downPress ->
                event.keyCode == downPress.keyCode
            }

            if (downPress != null) {
                trackedDownPressed.removeAll { downEvent ->
                    downEvent.keyCode == event.keyCode
                }

                if (
                    downPress.keyCode == KeyEvent.KEYCODE_NUMPAD_MULTIPLY
                    || downPress.keyCode == KeyEvent.KEYCODE_STAR
                    || downPress.keyCode == KeyEvent.KEYCODE_COMMA
                ) {
                    if (event.eventTime - downPress.eventTime >= 1500) {
                        toggleActive()
                    }
                }

                return true
            } else {
                return false
            }
        }

        if (isKeyboardShowing) {
            return false
        }

        // start tracking down press if enable key is pressed
        if (
            event.keyCode == KeyEvent.KEYCODE_NUMPAD_MULTIPLY
            || event.keyCode == KeyEvent.KEYCODE_STAR
            || event.keyCode == KeyEvent.KEYCODE_COMMA
            && event.action == KeyEvent.ACTION_DOWN
        ) {
            trackedDownPressed.add(event)
            return true
        }

        if (!isEnabled) {
            return false
        }

        if (event.action != KeyEvent.ACTION_DOWN) {
            return false
        }

        val result: Boolean? = try {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    focusManager.click()
                }

                KeyEvent.KEYCODE_DPAD_UP -> {
                    focusManager.focusUp()
                }

                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    focusManager.focusDown()
                }

                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    focusManager.focusLeft()
                }

                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    focusManager.focusRight()
                }

                KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> {
                    focusManager.gesture(FocusManager.GestureDirection.UP)
                    true
                }

                KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> {
                    focusManager.gesture(FocusManager.GestureDirection.DOWN)
                    true
                }

                KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> {
                    focusManager.gesture(FocusManager.GestureDirection.LEFT)
                    true
                }

                KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> {
                    focusManager.gesture(FocusManager.GestureDirection.RIGHT)
                    true
                }

                else -> null
            }
        } catch (e: Exception) {
            Log.e(
                this::class.simpleName,
                "Could take action on key event: ${event.keyCode}",
                e
            )

            false
        }

        if (result == false) {
            Log.d(
                this::class.simpleName,
                "No action taken for d-pad event: ${event.keyCode}"
            )
            Log.d(
                this::class.simpleName,
                "Amount of siblings: ${focusManager.focusedNode?.parent?.interactableChildCount}"
            )
        } else if (result == null) {
            return false
        }

        trackedDownPressed.add(event)
        return true
    }

    fun toggleActive() {
        isEnabled = !isEnabled

        if (isEnabled) {
            focusManager.update(rootInActiveWindow)
        } else {
            focusManager.clearFocusHighlight()
        }
    }

    fun updateIsKeyboardShowing() {
        for (window in windows) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                isKeyboardShowing = true
                return
            }
        }

        isKeyboardShowing = false
    }

    override fun onInterrupt() {
//        TODO("Not yet implemented")
    }

    override fun onServiceConnected() {
        Log.d(this::class.simpleName, "Service Connected")
        val info = AccessibilityServiceInfo()
        _instance = this

        val inputManager = getSystemService(INPUT_SERVICE) as InputManager
        inputManager.getInputDevice(0)

        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED +
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

        info.flags += AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS

        serviceInfo = info

        val result = gestureProvider.init()
        Log.d(this::class.simpleName, "GestureProvider initialized")
    }

    companion object {
        private var _instance: KeyNavForAllAccessibilityService? = null
        val instance: KeyNavForAllAccessibilityService?
            get() = _instance

    }
}