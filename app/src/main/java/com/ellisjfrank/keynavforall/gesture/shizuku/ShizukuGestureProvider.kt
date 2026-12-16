package com.ellisjfrank.keynavforall.gesture.shizuku

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import com.ellisjfrank.keynavforall.gesture.GestureProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.ShizukuProvider
import rikka.shizuku.SystemServiceHelper

class ShizukuGestureProvider(val context: Context): GestureProvider(context) {
    private val _isBound = MutableStateFlow<Boolean?>(null)
    val isBound = _isBound.asStateFlow()

    var scope = CoroutineScope(Dispatchers.Main)
    val shizukuRequestCode = 1000
    var gestureProviderService: IGestureDispatcher? = null


    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d("ShizukuGestureProvider", "GestureDispatcherUserService successfully connected")
            gestureProviderService = IGestureDispatcher.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.e("ShizukuGestureProvider", "GestureDispatcherUserService disconnected")
            gestureProviderService = null
        }
    }

    fun bindService() {
        val args = Shizuku.UserServiceArgs(
            ComponentName(
                "com.ellisjfrank.keynavforall",
                GestureDispatcherUserService::class.qualifiedName!!,
            ),
        )
            .daemon(false)
            .processNameSuffix("GestureDispatcherService")
            .debuggable(true)
            .version(3)

        Shizuku.bindUserService(args, serviceConnection)
        Log.d(this::class.simpleName, "Gesture dispatcher has been bound")
    }


    override fun init(): Boolean {
        Log.d(this::class.simpleName, "Initializing ShizukuGestureProvider")

//        ShizukuProvider.enableMultiProcessSupport(true)
//        ShizukuProvider.requestBinderForNonProviderProcess(context)

        if (!hasShizukuPermission()) {
            Shizuku.requestPermission(shizukuRequestCode)
        }

        bindService()

        return true
    }

    private fun hasShizukuPermission(): Boolean {
        if (!Shizuku.pingBinder()) return false

        return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }

    // Shizuku gesture implementation can only handle 2 point gestures.
    // start time and duration will be ignored
    @SuppressLint("PrivateApi")
    override fun dispatchGesture(
        gesturePath: GesturePath,
        startTimeMillis: Long,
        durationMillis: Long,
        onGestureComplete: () -> Unit,
        onGestureFailure: () -> Unit
    ) {
        if (!hasShizukuPermission()) {
            onGestureFailure()
            throw IllegalStateException("App does not have shizuku permission")
        }

        if (gestureProviderService == null) {
            onGestureFailure()
            throw IllegalStateException(
                "called ShizukuGestureProvider.dispatchGesture before gestureProviderService was instantiated"
            )
        }

        if (gestureProviderService?.asBinder()?.pingBinder() == false) {
            onGestureFailure()
            throw IllegalStateException(
                "GestureDispatcherUserService was created but is now offline"
            )
        }

        val startPoint = gesturePath.getPoints().getOrNull(0)
        val endPoint = gesturePath.getPoints().getOrNull(1)

        if (startPoint == null || endPoint == null) {
            onGestureFailure()
            throw IllegalStateException(
                "gesturePath must have 2 non-null x,y points at index 0 and 1"
            )
        }

        val startX = startPoint.first.toInt()
        val startY = startPoint.second.toInt()

        val endX = endPoint.first.toInt()
        val endY = endPoint.second.toInt()

        scope.launch {
            try {
                Log.d(this::class.simpleName, "sending gesture to shizuku user service")
                val result = gestureProviderService?.dispatchGesture(
                    startX, startY, endX, endY
                )
                Log.d(this::class.simpleName, "got back result: $result")

                if (result == true) {
                    onGestureComplete()
                } else {
                    Log.w(this::class.simpleName, "dispatch gesture command failed")
                    onGestureFailure()
                }
            } catch (e: Exception) {
                Log.e(
                    this::class.simpleName,
                    "gestureProviderService could not dispatch gesture",
                    e
                )

                onGestureFailure()
            }
        }
    }
}