package com.ellisjfrank.keynavforall.focus

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.graphics.flatten
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.drawing.FocusDrawer
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import com.ellisjfrank.keynavforall.gesture.accessibility.AccessibilityGestureProvider
import com.ellisjfrank.keynavforall.gesture.shizuku.ShizukuGestureProvider
import com.ellisjfrank.keynavforall.settings.GestureProviderSetting
import com.ellisjfrank.keynavforall.settings.SettingsRepo
import java.util.concurrent.atomic.AtomicBoolean

class FocusManager(
    val context: Context,
    val settingsRepo: SettingsRepo,
) {

    private var rootNode: AccessibilityNodeInfo? = null

    var focusedNode: AccessibilityNodeInfo? = null
    private var focusDrawer: FocusDrawer? = null

    fun update(newRoot: AccessibilityNodeInfo) {
        Log.d(this::class.simpleName, "Updating with new root")

        val rootChanged = rootNode != newRoot
        rootNode = newRoot

        if (rootChanged) {
            Log.d(this::class.simpleName, "Root has changed")
            setInitialFocus()
            return
        }

        val focusedNodeStillExists = focusedNode?.refresh() ?: false

        if (focusedNodeStillExists) {
            Log.d(this::class.simpleName, "focused node still exists, redrawing focus highlight")

            drawFocusHighlight()
        } else {
            Log.d(this::class.simpleName, "focused node doesn't exist anymore, setting initial focus")
            setInitialFocus()
        }
    }

    private fun setInitialFocus() {
        val focusableNode = rootNode?.findAllClickableChildren()?.firstOrNull()
            ?: throw IllegalStateException("No focusable children in window")

        setFocus(focusableNode)
    }

    fun click(): Boolean {
        Log.d(this::class.simpleName, "Attempting to click focused node")
        return focusedNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    fun focusUp(): Boolean {
        Log.d(this::class.simpleName, "Moving focus up")
        val nextNode = focusedNode?.findFocusableUp()

        if (nextNode != null) {
            setFocus(nextNode)
            return true
        }

        return false
    }

    fun focusDown(): Boolean {
        Log.d(this::class.simpleName, "Moving focus down")
        val nextNode = focusedNode?.findFocusableDown()

        if (nextNode != null) {
            setFocus(nextNode)
            return true
        }

        return false
    }

    fun focusLeft(): Boolean {
        Log.d(this::class.simpleName, "Moving focus to left")
        val nextNode = focusedNode?.findFocusableLeft()

        if (nextNode != null) {
            setFocus(nextNode)
            return true
        }

        return false
    }

    fun focusRight(): Boolean {
        Log.d(this::class.simpleName, "Moving focus to right")
        val nextNode = focusedNode?.findFocusableRight()

        if (nextNode != null) {
            setFocus(nextNode)
            return true
        }

        return false
    }

    private var previousGestureStart: Pair<Float, Float>? = null
    private var gestureDispatched = AtomicBoolean(false)


    fun gesture(
        dir: GestureDirection,
        speed: GestureSpeed,
    ) {
        if (gestureDispatched.get()) {
            Log.w(this::class.simpleName, "gesture already dispatched")
            return
        }

        Log.d(this::class.simpleName, "dispatching gesture")

        gestureDispatched.set(true)

        val windowBounds = focusedNode?.windowBounds ?: return
        var startX = focusedNode?.bounds?.exactCenterX() ?: return
        var startY = focusedNode?.bounds?.exactCenterY() ?: return

        // If there was a previous gesture, use that gesture's start position
        startX = previousGestureStart?.first ?: startX
        startY = previousGestureStart?.second ?: startY

        if (startX <= 0) startX = 0f
        if (startY <= 0) startY = 0f

        val gestureLength = when (dir) {
            GestureDirection.UP, GestureDirection.DOWN -> {
                windowBounds.height().toFloat() / 3f
            }
            GestureDirection.LEFT, GestureDirection.RIGHT -> {
                windowBounds.width().toFloat() / 1.5f
            }
        }

        var endX = when (dir) {
            GestureDirection.UP -> startX
            GestureDirection.DOWN -> startX
            GestureDirection.LEFT -> startX + gestureLength
            GestureDirection.RIGHT -> startX - gestureLength
        }

        var endY = when (dir) {
            GestureDirection.UP -> startY + gestureLength
            GestureDirection.DOWN -> startY - gestureLength
            GestureDirection.LEFT -> startY
            GestureDirection.RIGHT -> startY
        }

        if (endX <=0 ) endX = 0f
        if (endY <= 0) endY = 0f

        val gesturePath = GestureProvider.GesturePath().apply {
            addPoint(Pair(startX, startY))
            addPoint(Pair(endX, endY))
        }

        val gestureProvider = getGestureProvider()

        if (previousGestureStart == null) {
            previousGestureStart = Pair(startX, startY)
        }

        val gestureDurationMillis = when (speed) {
            GestureSpeed.FAST -> gestureSpeedFast
            GestureSpeed.NORMAL -> gestureSpeedNormal
        }

        gestureProvider.dispatchGesture(
            gesturePath,
            50L,
            gestureDurationMillis,
            onGestureComplete = {
                Log.d(this::class.simpleName, "gesture succeeded")
                gestureDispatched.set(false)

                val x = previousGestureStart?.first ?: return@dispatchGesture
                val y = previousGestureStart?.second ?: return@dispatchGesture
                val node = findClickableNodeAtPosition(x.toInt(), y.toInt())
                    ?: return@dispatchGesture

                setFocus(node, false)
            },
            onGestureFailure = {
                Log.w(this::class.simpleName, "gesture failed")
                gestureDispatched.set(false)
            },
        )
    }

    private fun findClickableNodeAtPosition(x: Int, y: Int): AccessibilityNodeInfo? {
        val root = focusedNode?.getRoot()
        val allClickableNodes = root?.findAllClickableChildren().orEmpty()

        for (node in allClickableNodes) {
            if (node.bounds.contains(x, y)) {
                return node
            }
        }

        return null
    }

    enum class GestureDirection {
        UP,
        DOWN,
        LEFT,
        RIGHT
    }

    enum class GestureSpeed {
        FAST,
        NORMAL,
    }

    private val gestureSpeedFast = 50L
    private val gestureSpeedNormal = 300L

    fun drawFocusHighlight() {
        if (focusDrawer == null) {
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            focusDrawer = FocusDrawer(windowManager, context)
        }

        val bounds = focusedNode?.bounds ?: return

        focusDrawer?.setHighlightRect(bounds)
    }

    fun clearFocusHighlight() {
        focusDrawer?.clearHighlight()
    }

    private fun setFocus(
        targetNode: AccessibilityNodeInfo,
        clearPreviousGestureStart: Boolean = true
    ) {
        if (clearPreviousGestureStart) {
            previousGestureStart = null
        }

        // Update the manager's focused node then draw the highlight
        focusedNode = targetNode
        drawFocusHighlight()
    }

    private var cachedGestureProvider: GestureProvider? = null
    private fun getGestureProvider(): GestureProvider {
        val gestureProviderSetting = settingsRepo.settingsState.value.gestureProvider

        val gestureProvider = when (gestureProviderSetting) {
            GestureProviderSetting.ACCESSIBILITY -> {
                if (cachedGestureProvider is AccessibilityGestureProvider) {
                    cachedGestureProvider!!
                } else {
                    val gestureProvider = AccessibilityGestureProvider(context)
                    gestureProvider.init()
                    cachedGestureProvider = gestureProvider
                    gestureProvider
                }
            }

            GestureProviderSetting.SHIZUKU -> {
                if (cachedGestureProvider is ShizukuGestureProvider) {
                    cachedGestureProvider!!
                } else {
                    val gestureProvider = ShizukuGestureProvider(context)
                    gestureProvider.init()
                    cachedGestureProvider = gestureProvider
                    gestureProvider
                }
            }
        }

        return gestureProvider
    }
}