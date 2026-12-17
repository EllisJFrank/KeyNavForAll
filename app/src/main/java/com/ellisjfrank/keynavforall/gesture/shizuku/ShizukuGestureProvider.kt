package com.ellisjfrank.keynavforall.gesture.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import kotlinx.coroutines.CoroutineScope
import rikka.shizuku.Shizuku

const val MILLIS_PER_FRAME = 1000.toLong() / 60.toLong()

class ShizukuGestureProvider(scope: CoroutineScope): GestureProvider(scope) {
    private var isReady = false
    val shizukuRequestCode = 1000


    override fun init(): Boolean {
        Log.d(this::class.simpleName, "Initializing ShizukuGestureProvider")

        if (!hasShizukuPermission()) {
            Shizuku.requestPermission(shizukuRequestCode)
        }

        if (!bindUserService()) return false

        return true
    }

    private fun hasShizukuPermission(): Boolean {
        if (!Shizuku.pingBinder()) return false

        return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }

    private var inputEventInjector: IInputEventInjector? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d("ShizukuGestureProvider", "GestureDispatcherUserService successfully connected")
            inputEventInjector = IInputEventInjector.Stub.asInterface(service)
            isReady = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.e("ShizukuGestureProvider", "GestureDispatcherUserService disconnected")
            inputEventInjector = null
            isReady = false
        }
    }

    private fun bindUserService(): Boolean {
        if (!hasShizukuPermission()) return false

        val args = Shizuku.UserServiceArgs(
            ComponentName(
                "com.ellisjfrank.keynavforall",
                InputEventInjector::class.qualifiedName!!,
            ),
        )
            .daemon(false)
            .processNameSuffix("GestureDispatcherService")
            .debuggable(true)
            .version(3)

        Shizuku.bindUserService(args, serviceConnection)
        Log.d(this::class.simpleName, "Gesture dispatcher has been bound")

        return true
    }

    override suspend fun dispatchGesture(
        gesturePath: GesturePath,
    ): Boolean {
        if (!isReady) return false

        val startPoint = gesturePath.points.getOrNull(0) ?: return false

        val events = mutableListOf<MotionEvent>()

        val gestureStartTime = SystemClock.uptimeMillis()

        val downEvent = createMotionEvent(
            startPoint.xs,
            startPoint.ys,
            MotionEvent.ACTION_DOWN,
            gestureStartTime + startPoint.timeFromGestureStart.inWholeMilliseconds
        )

        events.add(downEvent)

        for (i in gesturePath.points.indices) {
            // First point already handled
            if (i == gesturePath.points.indices.first) {
                continue
            }

            val point = gesturePath.points[i]
            val prevPoint = gesturePath.points[i - 1]

            val moveStart = prevPoint.timeFromGestureStart.inWholeMilliseconds + 10
            val moveEnd = point.timeFromGestureStart.inWholeMilliseconds
            val moveDeltaTime = moveEnd - moveStart
            val totalFramesForMove = moveDeltaTime / MILLIS_PER_FRAME

            val xsIncrements = Array(point.xs.size) { 0f }
            val ysIncrements = Array(point.ys.size) { 0f }

            for (i in point.xs.indices) {
                val startX = prevPoint.xs[i]
                val endX = point.xs[i]
                val dx = endX - startX

                val incrementPerFrame = dx / totalFramesForMove
                xsIncrements[i] = incrementPerFrame
            }

            for (i in point.ys.indices) {
                val startY = prevPoint.ys[i]
                val endY = point.ys[i]
                val dy = endY - startY

                val incrementPerFrame = dy / totalFramesForMove

                ysIncrements[i] = incrementPerFrame
            }

            val currentXs = prevPoint.xs.toMutableList()
            val currentYs = prevPoint.ys.toMutableList()

            for (currentFrame in 0 until totalFramesForMove) {
                for (i in currentXs.indices) {
                    val increment = xsIncrements[i]
                    val currentX = currentXs[i]
                    currentXs[i] = currentX + increment
                }

                for (i in currentYs.indices) {
                    val increment = ysIncrements[i]
                    val currentY = currentYs[i]
                    currentYs[i] = currentY + increment
                }

                val timeInMove = (currentFrame * MILLIS_PER_FRAME)
                val timeInGesture = moveStart + timeInMove

                val moveEvent = createMotionEvent(
                    currentXs,
                    currentYs,
                    MotionEvent.ACTION_MOVE,
                    timeInGesture + gestureStartTime
                )
                events.add(moveEvent)

                Log.d(
                    this::class.simpleName,
                    "adding move event with xs: $currentXs, and ys: $currentYs"
                )
            }
        }

        val endPoint = gesturePath.points.lastOrNull() ?: return false
        val endTime = gestureStartTime +
                gesturePath.points.last().timeFromGestureStart.inWholeMilliseconds

        val upEvent = createMotionEvent(
            endPoint.xs,
            endPoint.ys,
            MotionEvent.ACTION_UP,
            endTime
        )
        events.add(upEvent)

        for (event in events) {
            Log.d(this::class.simpleName, "injecting event")
            val result = try {
                inputEventInjector?.injectEvent(event)
            } catch (e: Exception) {
                Log.e(this::class.simpleName, "could not inject motion event", e)
                false
            }

            event.recycle()

            if (result != true) {
                return false
            }
        }

        return true
    }

    private fun createMotionEvent(
        xs: List<Float>,
        ys: List<Float>,
        action: Int, // ie MotionEvent.ACTION_DOWN
        eventTime: Long,
    ): MotionEvent {
        require(xs.size == ys.size)

        val pointerCount = xs.size

        val pointerProperties = mutableListOf<MotionEvent.PointerProperties>()
        val pointerCoords = mutableListOf<MotionEvent.PointerCoords>()

        for (pointerIndex in 0 until pointerCount) {
            val properties = MotionEvent.PointerProperties().apply {
                id = pointerIndex
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
            pointerProperties.add(properties)

            val coords = MotionEvent.PointerCoords().apply {
                x = xs[pointerIndex]
                y = ys[pointerIndex]
            }

            pointerCoords.add(coords)
        }

        return MotionEvent.obtain(
            eventTime,
            eventTime,
            action,
            pointerCount,
            pointerProperties.toTypedArray(),
            pointerCoords.toTypedArray(),
            0, // metaState
            0, // buttonState
            1.0f, // x precision
            1.0f, // y precision
            0, // device id (zero indicates non-physical device)
            0, // edge flags
            InputDevice.SOURCE_TOUCHSCREEN,
            0 // motion event flags
        )
    }
}