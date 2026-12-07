package com.er.forever.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.min

object AvatarUtils {

    fun buildAvatarUrl(
        baseUrl: String,
        userId: String,
        avatar: String,
        avatarKey: String
    ): String? {
        if (avatarKey.startsWith("http://") || avatarKey.startsWith("https://")) {
            return avatarKey
        }
        if (avatar.isNotBlank() && userId.isNotBlank()) {
            val base = baseUrl.trimEnd('/')
            return "$base/api/files/users/$userId/$avatar"
        }
        return null
    }

    fun compressAvatarToJpeg(
        context: Context,
        uri: Uri,
        maxSize: Int = 512
    ): ByteArray {
        val original = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: throw IllegalStateException("无法读取所选图片")

        val side = min(original.width, original.height)
        val xOffset = (original.width - side) / 2
        val yOffset = (original.height - side) / 2
        val square = Bitmap.createBitmap(original, xOffset, yOffset, side, side)
        if (square !== original) {
            original.recycle()
        }

        val scaled = if (side > maxSize) {
            Bitmap.createScaledBitmap(square, maxSize, maxSize, true).also {
                if (it !== square) square.recycle()
            }
        } else {
            square
        }

        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            scaled.recycle()
            out.toByteArray()
        }
    }
}
