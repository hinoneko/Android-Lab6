package com.example.lab6

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint

enum class PType { NORMAL, MOVING, BREAKABLE, SPRING }

class Platform(
    context: Context,
    var x: Float,
    val y: Float,
    val type: PType,
    val w: Float,
    var vx: Float = 0f
) {
    val h = 18f
    var broken = false

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.color = context.getColor(when (type) {
            PType.NORMAL    -> R.color.platform_normal
            PType.MOVING    -> R.color.platform_moving
            PType.BREAKABLE -> R.color.platform_breakable
            PType.SPRING    -> R.color.platform_spring
        })
    }
    private val springPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.color = context.getColor(R.color.platform_spring_indicator)
        it.strokeWidth = 4f
        it.style = Paint.Style.STROKE
    }

    fun update(screenW: Float) {
        if (type != PType.MOVING) return
        x += vx
        if (x < 0f || x + w > screenW) vx = -vx
    }

    fun draw(canvas: Canvas, cam: Float) {
        if (broken) return
        val sy = y - cam
        canvas.drawRoundRect(x, sy, x + w, sy + h, 8f, 8f, paint)
        if (type == PType.SPRING)
            canvas.drawRect(x + w * 0.38f, sy - 15f, x + w * 0.62f, sy, springPaint)
    }
}
