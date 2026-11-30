package com.brahma.brahmastra

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlowView(context: Context) : View(context) {

    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val logo = try {
        val id = resources.getIdentifier("logo_new", "drawable", context.packageName)
        val opts = BitmapFactory.Options()
opts.inSampleSize = 2
BitmapFactory.decodeResource(resources, id, opts)
    } catch (e: Exception) {
        null
    }

    private var startTime = System.currentTimeMillis()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        val t = (System.currentTimeMillis() - startTime) / 1000f
        val cx = width / 2f
        val baseY = height / 2f
        val floatY = baseY + sin(t * 2f) * (height * 0.04f)

        val logoSize = width * 0.55f

        // रेडिएशन की किरणें
        val rayCount = 48
        for (i in 0 until rayCount) {
            val angle = (i.toFloat() / rayCount) * 2f * PI.toFloat() + t * 0.4f
            val phase = ((t * 0.9f + i * 0.13f) % 1f)
            val inner = logoSize * 0.45f + phase * logoSize * 0.9f
            val outer = inner + logoSize * 0.18f
            val alpha = ((1f - phase) * 200).toInt().coerceIn(0, 255)
            rayPaint.color = Color.argb(alpha, 255, 110, 20)
            rayPaint.strokeWidth = 4f + (1f - phase) * 6f
            canvas.drawLine(
                cx + cos(angle) * inner, floatY + sin(angle) * inner,
                cx + cos(angle) * outer, floatY + sin(angle) * outer,
                rayPaint
            )
        }

        // लोगो
        logo?.let {
            val ratio = it.height.toFloat() / it.width.toFloat()
val w = logoSize
val h = logoSize * ratio
val rect = RectF(
    cx - w / 2, floatY - h / 2,
    cx + w / 2, floatY + h / 2
)
canvas.drawBitmap(it, null, rect, bitmapPaint)
        }
if (logo == null) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = Color.WHITE
    p.textSize = 48f
    canvas.drawText("logo_new nahi mila", 40f, height / 2f, p)
}
        postInvalidateOnAnimation()
    }
}
