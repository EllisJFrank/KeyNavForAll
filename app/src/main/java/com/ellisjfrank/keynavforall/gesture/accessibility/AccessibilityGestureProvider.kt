package com.ellisjfrank.keynavforall.gesture.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.gesture.GestureProvider

class AccessibilityGestureProvider(val context: Context): GestureProvider(context) {
    override fun init(): Boolean {
        // No initialization logic needed
        return true
    }

    override fun dispatchGesture(
        gesturePath: GesturePath,
        startTimeMillis: Long,
        durationMillis: Long,
        onGestureComplete: () -> Unit,
        onGestureFailure: () -> Unit,
    ) {
        val service = KeyNavForAllAccessibilityService.instance
        if (service == null) {
            onGestureFailure()
            return
        }

        val gesturePoints = gesturePath.getPoints()

        val firstX = gesturePoints.getOrNull(0)?.first
        val firstY = gesturePoints.getOrNull(0)?.second

        if (firstX == null || firstY == null) {
            onGestureFailure()
            return
        }

        val strokePath = Path().apply {
            moveTo(firstX, firstY)

            for (i in 1 until gesturePoints.size) {
                val point = gesturePoints[i]
                val x = point.first
                val y = point.second

                lineTo(x, y)
            }
        }

        val strokeDescription = GestureDescription.StrokeDescription(
            strokePath,
            startTimeMillis,
            durationMillis,
        )

        val gestureDescription = GestureDescription.Builder()
            .addStroke(strokeDescription)
            .build()

        service.dispatchGesture(
            gestureDescription,
            object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    onGestureComplete()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    onGestureFailure()
                }
            },
            null
        )
    }
}