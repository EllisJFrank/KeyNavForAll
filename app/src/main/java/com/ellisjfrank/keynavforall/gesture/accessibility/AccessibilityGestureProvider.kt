package com.ellisjfrank.keynavforall.gesture.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import com.ellisjfrank.keynavforall.accessibility.KeyNavForAllAccessibilityService
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AccessibilityGestureProvider(scope: CoroutineScope): GestureProvider(scope) {
    override fun init(): Boolean {
        // No initialization logic needed
        return true
    }

    // Accessibility gesture provider ignores GesturePoint.timeFromGestureStart except for the time
    // of the very last point
    override suspend fun dispatchGesture(gesturePath: GesturePath): Boolean {
        val service = KeyNavForAllAccessibilityService.instance ?: return false
        val pathCount = gesturePath.pointerCount

        val paths = Array(pathCount) { Path() }
        val startPoint = gesturePath.points.firstOrNull() ?: return false

        // set start points
        for (i in 0 until gesturePath.pointerCount) {
            val startX = startPoint.xs[i]
            val startY = startPoint.ys[i]

            val path = paths[i]
            path.moveTo(startX, startY)
        }

        for (point in gesturePath.points) {
            // first point is already handled
            if (point == gesturePath.points[0]) {
                continue
            }

            for (i in 0 until gesturePath.pointerCount) {
                val path = paths[i]
                val x = point.xs[i]
                val y = point.ys[i]

                path.lineTo(x, y)
            }
        }

        val endTime = gesturePath.points.last().timeFromGestureStart

        val gestureDescription = GestureDescription.Builder()

        for (path in paths) {
            val strokeDescription = GestureDescription.StrokeDescription(
                path,
                50L,
                endTime.inWholeMilliseconds
            )

            gestureDescription.addStroke(strokeDescription)
        }

        val gestureResult = CompletableDeferred<Boolean>()

        scope.launch(Dispatchers.Main) {
            service.dispatchGesture(
                gestureDescription.build(),
                object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        gestureResult.complete(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        gestureResult.complete(false)
                    }
                },
                null
            )
        }

        return gestureResult.await()
    }

//    override fun dispatchGesture(
//        gesturePath: GesturePath,
//        pointerId: Int,
//        startTimeMillis: Long,
//        durationMillis: Long,
//        onGestureComplete: () -> Unit,
//        onGestureFailure: () -> Unit,
//    ) {
//        val service = KeyNavForAllAccessibilityService.instance
//        if (service == null) {
//            onGestureFailure()
//            return
//        }
//
//        val gesturePoints = gesturePath.getPoints()
//
//        val firstX = gesturePoints.getOrNull(0)?.first
//        val firstY = gesturePoints.getOrNull(0)?.second
//
//        if (firstX == null || firstY == null) {
//            onGestureFailure()
//            return
//        }
//
//        val strokePath = Path().apply {
//            moveTo(firstX, firstY)
//
//            for (i in 1 until gesturePoints.size) {
//                val point = gesturePoints[i]
//                val x = point.first
//                val y = point.second
//
//                lineTo(x, y)
//            }
//        }
//
//        val strokeDescription = GestureDescription.StrokeDescription(
//            strokePath,
//            startTimeMillis,
//            durationMillis,
//        )
//
//        val gestureDescription = GestureDescription.Builder()
//            .addStroke(strokeDescription)
//            .build()
//
//        service.dispatchGesture(
//            gestureDescription,
//            object : AccessibilityService.GestureResultCallback() {
//                override fun onCompleted(gestureDescription: GestureDescription?) {
//                    onGestureComplete()
//                }
//
//                override fun onCancelled(gestureDescription: GestureDescription?) {
//                    onGestureFailure()
//                }
//            },
//            null
//        )
//    }
}