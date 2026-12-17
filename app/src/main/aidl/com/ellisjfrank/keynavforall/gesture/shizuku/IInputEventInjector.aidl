// IInputEventInjector.aidl
package com.ellisjfrank.keynavforall.gesture.shizuku;

import android.view.MotionEvent;

// Declare any non-default types here with import statements

interface IInputEventInjector {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
//    void basicTypes(int anInt, long aLong, boolean aBoolean, float aFloat,
//            double aDouble, String aString);

    boolean injectEvent(in MotionEvent event);
}