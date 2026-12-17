package com.ellisjfrank.keynavforall.gesture

import android.content.Context
import kotlin.time.Duration

abstract class GestureProvider(context: Context) {

    abstract fun init(): Boolean

    abstract fun dispatchGesture(
        gesturePath: GesturePath,
        startTimeMillis: Long,
        durationMillis: Long,
        onGestureComplete: () -> Unit,
        onGestureFailure: () -> Unit,
    )

    class GesturePath {
        private val points = mutableListOf<Pair<Float, Float>>()

        fun addPoint(point: Pair<Float, Float>) {
            points.add(point)
        }

        fun getPoints(): List<Pair<Float, Float>> {
            return points
        }
    }
}