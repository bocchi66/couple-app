package com.er.forever.feature.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object AvatarMarkerHelper {

    suspend fun createAvatarMarkerBitmap(
        context: Context,
        avatarUrl: String?,
        fallbackName: String,
        borderColorInt: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        val loadedBitmap: Bitmap? = if (!avatarUrl.isNullOrBlank()) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(avatarUrl)
                    .size(120, 120)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                (result as? SuccessResult)?.image?.toBitmap()
            }.getOrNull()
        } else {
            null
        }

        val width = 112
        val height = 128
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val cx = width / 2f
        val cy = 54f
        val outerRadius = 48f
        val borderWidth = 6f
        val innerRadius = outerRadius - borderWidth

        // 底部小三角指针
        val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColorInt
            style = Paint.Style.FILL
        }
        val pointerPath = Path().apply {
            moveTo(cx - 14f, cy + outerRadius - 6f)
            lineTo(cx + 14f, cy + outerRadius - 6f)
            lineTo(cx, height - 4f)
            close()
        }
        canvas.drawPath(pointerPath, pointerPaint)

        // 外圈彩色描边
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColorInt
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, outerRadius, borderPaint)

        // 内圈白底
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, innerRadius + 2f, whitePaint)

        // 头像或昵称首字
        val saveCount = canvas.save()
        val clipPath = Path().apply {
            addCircle(cx, cy, innerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        if (loadedBitmap != null) {
            val srcSize = minOf(loadedBitmap.width, loadedBitmap.height)
            val srcLeft = (loadedBitmap.width - srcSize) / 2
            val srcTop = (loadedBitmap.height - srcSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
            val dstRect = RectF(
                cx - innerRadius,
                cy - innerRadius,
                cx + innerRadius,
                cy + innerRadius
            )
            canvas.drawBitmap(loadedBitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(38, Color.red(borderColorInt), Color.green(borderColorInt), Color.blue(borderColorInt))
            }
            canvas.drawCircle(cx, cy, innerRadius, bgPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColorInt
                textSize = 40f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val initial = fallbackName.trim().take(1).ifBlank { "我" }
            val fm = textPaint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(initial, cx, baseline, textPaint)
        }
        canvas.restoreToCount(saveCount)

        out
    }

    fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * earthRadiusKm * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun formatDistance(km: Double): String {
        return when {
            km < 0.1 -> "就在身边"
            km < 1.0 -> "相距 ${(km * 1000).toInt()} m"
            km < 100.0 -> String.format(Locale.US, "相距 %.1f km", km)
            else -> "相距 ${km.toInt()} km"
        }
    }

    fun formatRelativeTime(iso: String): String {
        if (iso.isBlank()) return ""
        val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return ""
        val mins = Duration.between(instant, Instant.now()).toMinutes().coerceAtLeast(0)
        return when {
            mins < 1 -> "刚刚更新"
            mins < 60 -> "${mins} 分钟前"
            mins < 24 * 60 -> "${mins / 60} 小时前"
            else -> "${mins / (24 * 60)} 天前"
        }
    }
}
