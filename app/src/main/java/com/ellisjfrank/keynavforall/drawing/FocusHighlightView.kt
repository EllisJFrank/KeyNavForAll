package com.ellisjfrank.keynavforall.drawing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View

class FocusHighlightView(context: Context, focusedRectangle: Rect): View(context) {
    constructor(context: Context) : this(context, Rect())

    private var focusedRectangleF = RectF()

    init {
        val origin = intArrayOf(0,0)
        getLocationOnScreen(origin)

        focusedRectangle.offset(origin[0], origin[1])

        focusedRectangleF = RectF(focusedRectangle)
    }

    private val painter = Paint().apply {
        style = Paint.Style.STROKE
        color = Color.RED
        strokeWidth = 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        canvas.drawRoundRect(focusedRectangleF, 5f, 5f, painter)
    }
}