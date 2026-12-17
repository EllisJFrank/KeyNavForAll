package com.ellisjfrank.keynavforall.drawing

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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

    suspend fun setHighlightRect(rect: Rect) = withContext(Dispatchers.Main) {
        if (rect == previousRect) {
            return@withContext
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

    suspend fun clearHighlight() = withContext(Dispatchers.Main) {
        view ?: return@withContext

        try {
            windowManager.removeView(view)
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "Could not remove view", e)
        }

        view = null
        previousRect = null
    }
}