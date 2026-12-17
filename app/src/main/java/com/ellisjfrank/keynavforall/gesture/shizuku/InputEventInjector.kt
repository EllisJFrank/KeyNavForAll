package com.ellisjfrank.keynavforall.gesture.shizuku

import android.content.Context
import android.hardware.input.InputManager
import android.hardware.input.InputManagerHidden
import android.util.Log
import android.view.MotionEvent
import dev.rikka.tools.refine.Refine
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper

class InputEventInjector(val context: Context) : IInputEventInjector.Stub() {

    override fun injectEvent(event: MotionEvent?): Boolean {
        event ?: return false

        val inputManager = try {
            getInputManagerHidden()
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "could not get input manager", e)
            return false
        }

        try {
            val result = inputManager.injectInputEvent(
                event,
                0 // Mode 2 tells it to wait for the event
            )
            event.recycle()
            return result
        } catch (e: Exception) {
            Log.e(this::class.simpleName, "could not inject event", e)
            return false
        }
    }

    private var cachedInputManagerHidden: InputManagerHidden? = null
    private fun getInputManagerHidden(): InputManagerHidden {
        if (cachedInputManagerHidden != null) return cachedInputManagerHidden!!

        Log.d(this::class.simpleName, "getting input service")
        val inputManager = context.getSystemService(Context.INPUT_SERVICE)
                as InputManager
        val inputManagerHidden = Refine.unsafeCast<InputManagerHidden>(inputManager)
        cachedInputManagerHidden = inputManagerHidden
        return inputManagerHidden
    }
}