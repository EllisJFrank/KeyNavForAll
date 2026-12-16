package com.ellisjfrank.keynavforall.gesture.shizuku

import android.util.Log
import kotlin.system.exitProcess


class GestureDispatcherUserService: IGestureDispatcher.Stub() {
    override fun dispatchGesture(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
    ): Boolean {
        Log.d(this::class.simpleName, "Starting gesture command")
        val process = Runtime.getRuntime().exec(
            arrayOf(
                "input", "swipe", "$startX", "$startY", "$endX", "$endY"
            )
        )
        Log.d(this::class.simpleName, "starting command, waiting for result")

        val result = process.waitFor()
        Log.d(this::class.simpleName, "got result: $result")

        return result == 0
    }

    override fun destroy() {
        exitProcess(0)
    }
}