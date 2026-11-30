package com.brahma.brahmastra

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
    }

    private val logo: Bitmap? = loadLogo(context)
    private val startTime = System.currentTimeMillis()

    private fun loadLogo(ctx: Context): Bitmap? {
        return try {
            val id = ctx.resources.getIdentifier("logo_new", "drawable", ctx.packageName)
            if (id == 0) {
                null
            } else {
                val opts = BitmapFactory.Options()
                opts.inSampleSize = 2
                BitmapFactory.decodeResource(ctx.resources, id, opts)
            }
        } catch (e: Throwable) {
            null
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val t = (System.currentTimeMillis() - startTime) / 1000f

        val floatY = (sin(t * 2f) * 25f).toFloat()
        val logoSize = w * 0.7f

        val rays = 48
        for (i in 0 until rays) {
            val angle = (i.toFloat() / rays) * 2f * PI.toFloat() + t * 0.3f
            val pulse = (sin(t * 3f + i) * 0.5f + 0.5f)
            val inner = logoSize * 0.45f
            val outer = inner + 60f + pulse * 140f
            rayPaint.color = Color.argb((80 + pulse * 150).toInt(), 255, 120, 0)
            rayPaint.strokeWidth = 3f + pulse * 5f
            canvas.drawLine(
                cx + cos(angle) * inner, cy + floatY + sin(angle) * inner,
                cx + cos(angle) * outer, cy + floatY + sin(angle) * outer,
                rayPaint
            )
        }

        val bmp = logo
        if (bmp != null && bmp.width > 0) {
            val ratio = bmp.height.toFloat() / bmp.width.toFloat()
            val dw = logoSize
            val dh = logoSize * ratio
            val left = cx - dw / 2f
            val top = cy + floatY - dh / 2f
            val src = android.graphics.Rect(0, 0, bmp.width, bmp.height)
            val dst = android.graphics.RectF(left, top, left + dw, top + dh)
            canvas.drawBitmap(bmp, src, dst, bitmapPaint)
        } else {
            canvas.drawText("logo_new nahi mila", 40f, h / 2f, textPaint)
        }

        postInvalidateOnAnimation()
    }
}
        
