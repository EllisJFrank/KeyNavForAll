package com.ellisjfrank.keynavforall.drawing

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.util.Log
import android.view.WindowManager

class FocusDrawer(
    val windowManager: WindowManager,
    val context: Context,
) {
    private var view: FocusHighlightView? = null
    private var previousRect: Rect? = null

    private val layoutParams = WindowManager.LayoutParams().apply {
        type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        format = PixelFormat.TRANSPARENT
        flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN +
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE +
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE

        width = WindowManager.LayoutParams.WRAP_CONTENT
        height = WindowManager.LayoutParams.WRAP_CONTENT
    }

    fun setHighlightRect(rect: Rect) {
        if (rect == previousRect) {
            return
        }

        clearHighlight()

        view = FocusHighlightView(context, rect)

        try {
            windowManager.addView(view, layoutParams)
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "Could not add view", e)
        }

        previousRect = rect
    }

    fun clearHighlight() {
        view ?: return

        try {
            windowManager.removeView(view)
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "Could not remove view", e)
        }

        view = null
        previousRect = null
    }
}