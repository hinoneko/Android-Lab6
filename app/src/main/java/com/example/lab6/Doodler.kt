package com.example.lab6

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap

class Doodler(context: Context, screenW: Float, screenH: Float, initialVy: Float) {
    var x = screenW / 2f
    var y = screenH * 0.7f
    var vx = 0f
    var vy = initialVy
    val r = 28f

    private val bitmap: Bitmap = AppCompatResources
        .getDrawable(context, R.drawable.ic_doodler)!!
        .toBitmap((r * 2).toInt(), (r * 2).toInt())

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(canvas: Canvas, cam: Float) {
        canvas.drawBitmap(bitmap, x - r, y - cam - r, paint)
    }
}
