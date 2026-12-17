// IGestureDispatcher.aidl
package com.ellisjfrank.keynavforall.gesture.shizuku;

interface IGestureDispatcher {

    boolean dispatchGesture(
        int startX,
        int startY,
        int endX,
        int endY,
        int duration
    );

    void destroy();
}