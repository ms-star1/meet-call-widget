package com.msstar.meetcallwidget.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import kotlin.math.abs
import kotlin.math.min

object AvatarRenderer {

    private val PALETTE = intArrayOf(
        Color.parseColor("#00897B"),
        Color.parseColor("#1A73E8"),
        Color.parseColor("#5E35B1"),
        Color.parseColor("#D81B60"),
        Color.parseColor("#F4511E"),
        Color.parseColor("#039BE5"),
        Color.parseColor("#43A047"),
        Color.parseColor("#6D4C41")
    )

    fun renderCircularAvatar(
        context: Context,
        displayName: String,
        photoUri: String?,
        sizePx: Int = 160
    ): Bitmap {
        if (!photoUri.isNullOrBlank()) {
            loadContactPhoto(context, photoUri, sizePx)?.let { photo ->
                return cropToCircle(photo, sizePx)
            }
        }
        return renderInitialsBitmap(displayName, sizePx)
    }

    private fun loadContactPhoto(context: Context, photoUri: String, targetSize: Int): Bitmap? {
        return try {
            context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                val decoded = BitmapFactory.decodeStream(stream) ?: return null
                if (decoded.width <= targetSize * 2 && decoded.height <= targetSize * 2) {
                    decoded
                } else {
                    val scale = targetSize.toFloat() / min(decoded.width, decoded.height)
                    val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, w, h, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun cropToCircle(source: Bitmap, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, paint)

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val minDim = min(source.width, source.height)
        val left = (source.width - minDim) / 2
        val top = (source.height - minDim) / 2
        val srcRect = Rect(left, top, left + minDim, top + minDim)
        val dstRect = Rect(0, 0, sizePx, sizePx)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    private fun renderInitialsBitmap(displayName: String, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val bgColor = PALETTE[abs(displayName.hashCode()) % PALETTE.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = extractInitials(displayName)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.42f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val y = radius - textBounds.exactCenterY()
        canvas.drawText(initials, radius, y, textPaint)

        return output
    }

    private fun extractInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }
}
