package com.ellisjfrank.keynavforall.gesture

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

abstract class GestureProvider(val scope: CoroutineScope) {

    abstract fun init(): Boolean

//    abstract fun swipe(
//        start: Pair<Float, Float>,
//        end: Pair<Float, Float>,
//        duration: Duration,
//        onGestureComplete: () -> Unit,
//        onGestureFailure: () -> Unit,
//    )

//    abstract fun dispatchGesture(
//        paths: List<GesturePath>,
//        startTimeMillis: Long,
//        durationMillis: Long,
//
//        )

    val gestureStartTime = 50.milliseconds

    fun swipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        duration: Duration,
        onGestureComplete: () -> Unit,
        onGestureFailure: () -> Unit,
    ) {

        val startPoint = GesturePoint(
            listOf(startX),
            listOf(startY),
            gestureStartTime
        )

        val endPoint = GesturePoint(
            listOf(endX),
            listOf(endY),
            gestureStartTime + duration
        )

        val gesturePath = GesturePath(
            listOf(startPoint, endPoint),
            1
        )

        Log.d(this::class.simpleName, "Attempting to dispatch gesture with path: $gesturePath")
        val resultDeferred = scope.async(Dispatchers.IO) {
            try {
                return@async dispatchGesture(
                    gesturePath,
                )
            } catch (e: Exception) {
                Log.e(this::class.simpleName, "unable to complete gesture", e)
                return@async false
            }
        }

        scope.launch(Dispatchers.Main) {
            val result = resultDeferred.await()

            when (result) {
                true -> onGestureComplete()
                false -> onGestureFailure()
            }
        }
    }

    abstract suspend fun dispatchGesture(
        gesturePath: GesturePath,
    ): Boolean

    data class GesturePoint(
        val xs: List<Float>,
        val ys: List<Float>,
        val timeFromGestureStart: Duration,
    )

    data class GesturePath(
        val points: List<GesturePoint>,
        val pointerCount: Int
    ) {
        init {
            for ((xs, ys) in points) {
                require(xs.size == pointerCount)
                require(ys.size == pointerCount)
            }
        }
    }
}