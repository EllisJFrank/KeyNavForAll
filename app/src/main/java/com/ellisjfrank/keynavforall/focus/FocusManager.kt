package com.ellisjfrank.keynavforall.focus

import android.content.Context
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import com.ellisjfrank.keynavforall.drawing.FocusDrawer
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import com.ellisjfrank.keynavforall.gesture.accessibility.AccessibilityGestureProvider
import com.ellisjfrank.keynavforall.gesture.shizuku.ShizukuGestureProvider
import com.ellisjfrank.keynavforall.settings.GestureProviderSetting
import com.ellisjfrank.keynavforall.settings.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class FocusManager(
    val context: Context,
    val settingsRepo: SettingsRepo,
    val scope: CoroutineScope,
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

        val previousBounds = focusedNode?.bounds
        val focusedNodeStillExists = focusedNode?.refresh() ?: false

        if (focusedNodeStillExists) {
            drawFocusHighlight()
        } else {
            if (previousBounds == null) {
                setInitialFocus()
                return
            }

            val closestNode = findClickableNodeAtPosition(
                previousBounds.centerX(), previousBounds.centerY()
            )

            if (closestNode == null) {
                setInitialFocus()
                return
            }

            setFocus(closestNode)
        }
    }

    private fun setInitialFocus() {
        val focusableNode = rootNode?.findAllFocusableChildren()?.firstOrNull()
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


    fun swipe(
        dir: GestureDirection,
        duration: Duration,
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
                windowBounds.width().toFloat() / 3f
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

        val gestureProvider = getGestureProvider()

        if (previousGestureStart == null) {
            previousGestureStart = Pair(startX, startY)
        }

        gestureProvider.swipe(
            startX,
            startY,
            endX,
            endY,
            duration,
            onGestureComplete,
            onGestureFailure
        )
    }

    val onGestureComplete = onGestureComplete@{
        Log.d(this::class.simpleName, "gesture succeeded")

        scope.launch {
            // Add a delay, in case the screen is still scrolling
            delay(300.milliseconds)
            gestureDispatched.set(false)

            val x = previousGestureStart?.first ?: return@launch
            val y = previousGestureStart?.second ?: return@launch

            // try to focus on a node that is close to where the gesture started
            val node = findClickableNodeAtPosition(x.toInt(), y.toInt())
                ?: return@launch

            setFocus(node, false)
        }
        Unit
    }

    val onGestureFailure = onGestureFailure@{
        Log.w(this::class.simpleName, "gesture failed")
        gestureDispatched.set(false)
    }

    private fun findClickableNodeAtPosition(x: Int, y: Int): AccessibilityNodeInfo? {
        val root = focusedNode?.getRoot()
        val allClickableNodes = root?.findAllFocusableChildren().orEmpty()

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

    enum class GestureSpeed(val value: Duration) {
        FAST(50.milliseconds),
        NORMAL(300.milliseconds),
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
                    val gestureProvider = AccessibilityGestureProvider(scope)
                    gestureProvider.init()
                    cachedGestureProvider = gestureProvider
                    gestureProvider
                }
            }

            GestureProviderSetting.SHIZUKU -> {
                if (cachedGestureProvider is ShizukuGestureProvider) {
                    cachedGestureProvider!!
                } else {
                    val gestureProvider = ShizukuGestureProvider(scope)
                    gestureProvider.init()
                    cachedGestureProvider = gestureProvider
                    gestureProvider
                }
            }
        }

        return gestureProvider
    }
}