package com.unknown.foxyiswatching.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import com.unknown.foxyiswatching.R
import org.xmlpull.v1.XmlPullParser
import kotlin.math.max

class FoxyAnimationView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val frames = loadFrames()
    private val handler = Handler(Looper.getMainLooper())
    private var frameIndex = 0
    val durationMs = frames.size * 50L
    private val tick = object : Runnable {
        override fun run() {
            frameIndex++
            if (frameIndex < frames.size) {
                invalidate()
                handler.postDelayed(this, 50L)
            } else invalidate()
        }
    }

    init { handler.postDelayed(tick, 50L) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF000000.toInt())
        if (frames.isEmpty()) return
        val bitmap = frames[frameIndex.coerceAtMost(frames.lastIndex)]
        val scale = max(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val left = (width - dw) / 2f
        val top = (height - dh) / 2f
        canvas.drawBitmap(bitmap, null,
            Rect(left.toInt(), top.toInt(), (left + dw).toInt(), (top + dh).toInt()), paint)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        frames.forEach { if (!it.isRecycled) it.recycle() }
        super.onDetachedFromWindow()
    }

    private fun loadFrames(): List<Bitmap> {
        val atlas = BitmapFactory.decodeResource(resources, R.drawable.foxy_atlas) ?: return emptyList()
        val result = mutableListOf<Bitmap>()
        try {
            val parser = resources.getXml(R.xml.foxy)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "SubTexture") {
                    val x = parser.getAttributeIntValue(null, "x", 0)
                    val y = parser.getAttributeIntValue(null, "y", 0)
                    val w = parser.getAttributeIntValue(null, "width", 0)
                    val h = parser.getAttributeIntValue(null, "height", 0)
                    val fx = parser.getAttributeIntValue(null, "frameX", 0)
                    val fy = parser.getAttributeIntValue(null, "frameY", 0)
                    val fw = parser.getAttributeIntValue(null, "frameWidth", 1024)
                    val fh = parser.getAttributeIntValue(null, "frameHeight", 768)
                    if (w > 0 && h > 0 && x + w <= atlas.width && y + h <= atlas.height) {
                        val frame = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888)
                        Canvas(frame).drawBitmap(atlas, Rect(x, y, x + w, y + h),
                            Rect(-fx, -fy, -fx + w, -fy + h), paint)
                        result.add(Bitmap.createScaledBitmap(frame, fw / 2, fh / 2, true).also {
                            frame.recycle()
                        })
                    }
                }
                event = parser.next()
            }
            parser.close()
        } catch (_: Exception) {
            result.forEach { it.recycle() }; result.clear()
        } finally { atlas.recycle() }
        return result
    }
}
