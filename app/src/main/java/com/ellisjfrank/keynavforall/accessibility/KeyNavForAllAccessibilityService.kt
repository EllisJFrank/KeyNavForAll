package com.ellisjfrank.keynavforall.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.ellisjfrank.keynavforall.accessibility.keyevents.KeyEventHandler
import com.ellisjfrank.keynavforall.focus.FocusManager
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import com.ellisjfrank.keynavforall.gesture.accessibility.AccessibilityGestureProvider
import com.ellisjfrank.keynavforall.gesture.shizuku.ShizukuGestureProvider
import com.ellisjfrank.keynavforall.settings.GestureProviderSetting
import com.ellisjfrank.keynavforall.settings.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@SuppressLint("AccessibilityPolicy")
class KeyNavForAllAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(Dispatchers.Main)
    val settingsRepo = SettingsRepo(this, scope)
    private var isEnabled = false
    private var isKeyboardShowing = false
    val focusManager: FocusManager = FocusManager(this, settingsRepo, scope)

    @SuppressLint("SwitchIntDef")
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        Log.d(this::class.simpleName, "Accessibility event: $event")
        scope.launch(Dispatchers.Default) {
            updateIsKeyboardShowing()

            if (!isEnabled) {
                return@launch
            }

            if (event.packageName == applicationContext.packageName) {
                return@launch
            }

            Log.d(
                this::class.simpleName,
                "Updating focusManager"
            )

            try {
                focusManager.update(rootInActiveWindow)
            } catch (e: Exception) {
                Log.w(this::class.simpleName, "Could not update focusManager", e)
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (isKeyboardShowing) {
            return false
        }

        return KeyEventHandler.handleEvent(event)
    }

    suspend fun toggleActive() {
        isEnabled = !isEnabled

        if (isEnabled) {
            KeyEventHandler.isActive = true
            focusManager.update(rootInActiveWindow)
        } else {
            KeyEventHandler.isActive = false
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

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        Log.d(this::class.simpleName, "Service Connected")
        val info = AccessibilityServiceInfo()
        _instance = this

        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

        info.flags += AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS

        serviceInfo = info
    }

    companion object {
        private var _instance: KeyNavForAllAccessibilityService? = null
        val instance: KeyNavForAllAccessibilityService?
            get() = _instance

    }
}