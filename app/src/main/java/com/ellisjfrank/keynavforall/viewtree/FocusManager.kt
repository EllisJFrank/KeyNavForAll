package com.ellisjfrank.keynavforall.viewtree

import android.content.Context
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import com.ellisjfrank.keynavforall.drawing.FocusDrawer

class FocusManager(
    val context: Context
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
        val focusableNode = rootNode?.findAllClickableChildren()?.getOrNull(0)
            ?: throw IllegalStateException("No focusable children in window")

        setFocus(focusableNode)
    }

    private fun setFocusToInputFocus(): Boolean {
        val inputFocusedNode = rootNode?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)

        val node = inputFocusedNode?.findAllClickableChildren()?.getOrNull(0)

        if (node != null) {
            setFocus(node)
            return true
        }

        return false
    }

    fun click(): Boolean {
        Log.d(this::class.simpleName, "Attempting to click focused node")
        return focusedNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    fun focusIn(): Boolean {
        Log.d(this::class.simpleName, "Moving focus in")
        if (focusedNode?.isUseful() == true) {
            val nextNode = focusedNode?.findFirstInteractableChild()
                ?: return false
            setFocus(nextNode)
        } else {
            val usefulChild = focusedNode?.findUsefulChild()

            val nextNode = usefulChild?.findFirstInteractableChild()
                ?: return false

            setFocus(nextNode)
        }

        return true
    }

    fun focusOut(): Boolean {
        Log.d(this::class.simpleName, "Moving focus out")
        val parent = focusedNode?.findUsefulParent() ?: return false

        setFocus(parent)
        return true
    }

    private fun findFocusOutTarget(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val parent = node.parent
            ?: return null

        if (parent.interactableChildCount == 1) {
            return findFocusOutTarget(parent)
        }

        return parent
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

    fun scrollForward(): Boolean {
        return scroll(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    }

    fun scrollBackward(): Boolean {
        return scroll(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
    }

    private fun scroll(action: Int): Boolean {
        val scrollNode = focusedNode?.findScrollableParent()
            ?: return false

        clearInputFocus()
        val result = scrollNode.performAction(action)

        if (result) {
            setFocus(scrollNode)
        }

        return result
    }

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

    fun focusedNodeHasParent(): Boolean {
        return focusedNode?.parent != null
    }

    private fun setFocus(targetNode: AccessibilityNodeInfo, setInputFocus: Boolean = true) {
        // Try to move input focus to target
//        setInputFocus(targetNode)

        // Update the manager's focused node then draw the highlight
        focusedNode = targetNode
        drawFocusHighlight()
    }

    private fun clearInputFocus() {
        val inputFocusedNode = getInputFocusedNode()
        inputFocusedNode?.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS)
    }

    private fun getInputFocusedNode(): AccessibilityNodeInfo? {
        var inputFocusedNode: AccessibilityNodeInfo? = null
        inputFocusedNode = rootNode?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (inputFocusedNode == null) {
            inputFocusedNode = focusedNode?.getRoot()?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        }

        return inputFocusedNode
    }

    private fun setInputFocus(targetNode: AccessibilityNodeInfo) {
        if (targetNode.isFocused) {
            return
        }

        // Set input focus if it is focusable
        if (targetNode.isFocusable) {
            targetNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        }
    }
}