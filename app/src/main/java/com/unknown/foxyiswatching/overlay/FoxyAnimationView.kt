package com.unknown.foxyiswatching.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.Log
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
    private val frameDelayMs = 100L
    val durationMs = frames.size * frameDelayMs

    private val tick = object : Runnable {
        override fun run() {
            if (frameIndex < frames.lastIndex) {
                frameIndex++
                invalidate()
                handler.postDelayed(this, frameDelayMs)
            }
        }
    }

    init {
        if (frames.isNotEmpty()) handler.postDelayed(tick, frameDelayMs)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Keep transparent pixels transparent so the app behind Foxy remains visible.
        if (frames.isEmpty()) {
            Log.e(TAG, "No se pudo cargar ningún fotograma del atlas de Foxy")
            return
        }

        val bitmap = frames[frameIndex.coerceIn(0, frames.lastIndex)]
        val scale = max(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val left = (width - dw) / 2f
        val top = (height - dh) / 2f
        canvas.drawBitmap(
            bitmap,
            null,
            Rect(left.toInt(), top.toInt(), (left + dw).toInt(), (top + dh).toInt()),
            paint
        )
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        frames.forEach { if (!it.isRecycled) it.recycle() }
        super.onDetachedFromWindow()
    }

    private fun loadFrames(): List<Bitmap> {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val atlas = BitmapFactory.decodeResource(resources, R.drawable.foxy_atlas, options)
            ?: run {
                Log.e(TAG, "No se pudo decodificar foxy_atlas.png")
                return emptyList()
            }
        val result = mutableListOf<Bitmap>()

        try {
            resources.getXml(R.xml.foxy).use { parser ->
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "SubTexture") {
                        fun attr(name: String, fallback: Int = 0): Int =
                            parser.getAttributeValue(null, name)?.toIntOrNull() ?: fallback

                        val x = attr("x")
                        val y = attr("y")
                        val requestedWidth = attr("width")
                        val requestedHeight = attr("height")
                        val frameX = attr("frameX")
                        val frameY = attr("frameY")
                        val frameWidth = attr("frameWidth", 1024).coerceAtLeast(1)
                        val frameHeight = attr("frameHeight", 768).coerceAtLeast(1)

                        // Some atlas entries extend a few pixels beyond the PNG edge.
                        // Clamp the crop instead of silently dropping those frames.
                        val cropWidth = minOf(requestedWidth, atlas.width - x)
                        val cropHeight = minOf(requestedHeight, atlas.height - y)

                        if (x >= 0 && y >= 0 && cropWidth > 0 && cropHeight > 0) {
                            // Render directly at half resolution to avoid a full-size
                            // temporary bitmap for every atlas frame.
                            val outputWidth = max(1, frameWidth / 2)
                            val outputHeight = max(1, frameHeight / 2)
                            val frame = Bitmap.createBitmap(
                                outputWidth, outputHeight, Bitmap.Config.ARGB_8888
                            )
                            Canvas(frame).drawBitmap(
                                atlas,
                                Rect(x, y, x + cropWidth, y + cropHeight),
                                RectF(
                                    -frameX * 0.5f,
                                    -frameY * 0.5f,
                                    (-frameX + cropWidth) * 0.5f,
                                    (-frameY + cropHeight) * 0.5f
                                ),
                                paint
                            )
                            result.add(frame)
                        } else {
                            Log.w(TAG, "Fotograma descartado por coordenadas inválidas: $x,$y")
                        }
                    }
                    event = parser.next()
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Error leyendo el atlas XML de Foxy", error)
            result.forEach { if (!it.isRecycled) it.recycle() }
            result.clear()
        } finally {
            atlas.recycle()
        }

        Log.i(TAG, "Fotogramas Foxy cargados: ${result.size}")
        return result
    }

    companion object {
        private const val TAG = "FoxyAnimationView"
    }
}
