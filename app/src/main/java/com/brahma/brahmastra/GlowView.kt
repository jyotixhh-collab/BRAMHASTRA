package com.brahma.brahmastra

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Paint
import android.os.SystemClock
import android.view.View

class GlowView(context: Context) : View(context) {

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
    }

    private val movie: Movie? = try {
        context.assets.open("astra.gif").use { stream ->
            Movie.decodeStream(stream)
        }
    } catch (e: Throwable) {
        null
    }

    private val startTime = SystemClock.uptimeMillis()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        val m = movie
        if (m != null && m.width() > 0 && m.height() > 0) {
            var duration = m.duration()
            if (duration <= 0) duration = 1000
            val now = (SystemClock.uptimeMillis() - startTime).toInt()
            m.setTime(now % duration)

            val w = width.toFloat()
            val h = height.toFloat()
            val scale = w / m.width().toFloat()
            val drawH = m.height() * scale
            val top = (h - drawH) / 2f

            canvas.save()
            canvas.translate(0f, top)
            canvas.scale(scale, scale)
            m.draw(canvas, 0f, 0f)
            canvas.restore()
        } else {
            canvas.drawText("fire.gif nahi mila", 40f, height / 2f, textPaint)
        }

        postInvalidateOnAnimation()
    }
}
