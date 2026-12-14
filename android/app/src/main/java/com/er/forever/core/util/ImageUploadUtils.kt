package com.er.forever.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class PreparedMediaUpload(
    val coverBytes: ByteArray,
    val liveVideoBytes: ByteArray?
)

object ImageUploadUtils {

    /**
     * 准备待上传媒体：
     * - 封面始终压缩为轻量的 JPEG，兼容对象存储“图片瘦身/CDN 压缩”；
     * - 若检测到 Motion Photo 实况照片，同步提取尾部完整 MP4 视频流，由调用方单独上传并通过 #live= 关联。
     */
    fun prepareMediaForUpload(
        context: Context,
        uri: Uri,
        maxLongEdge: Int = 2048,
        quality: Int = 85
    ): PreparedMediaUpload {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        val liveMp4 = if (rawBytes != null && rawBytes.size <= 40 * 1024 * 1024) {
            MotionPhotoUtils.extractMp4Bytes(rawBytes)
        } else {
            null
        }
        val coverBytes = compressDiaryImageToJpeg(context, uri, maxLongEdge = maxLongEdge, quality = quality)
        return PreparedMediaUpload(coverBytes = coverBytes, liveVideoBytes = liveMp4)
    }

    /**
     * 读取并准备待上传图片字节：
     * 如果是 Motion Photo（实况/动态照片），直接保留原始 JPEG 字节以防压缩破坏尾部内嵌 MP4；
     * 否则按正常流程缩放并压缩为 JPEG。
     */
    fun prepareImageBytesForUpload(
        context: Context,
        uri: Uri,
        maxLongEdge: Int = 2048,
        quality: Int = 85
    ): ByteArray {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (rawBytes != null && rawBytes.size <= 40 * 1024 * 1024 && MotionPhotoUtils.isMotionPhoto(rawBytes)) {
            return rawBytes
        }
        return compressDiaryImageToJpeg(context, uri, maxLongEdge = maxLongEdge, quality = quality)
    }

    fun compressDiaryImageToJpeg(
        context: Context,
        uri: Uri,
        maxLongEdge: Int = 2048,
        quality: Int = 85
    ): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) {
            throw IllegalStateException("无法读取所选图片")
        }

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > maxLongEdge * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalStateException("图片解码失败")

        val longEdge = max(decoded.width, decoded.height)
        val scaled = if (longEdge > maxLongEdge) {
            val scale = maxLongEdge.toFloat() / longEdge.toFloat()
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            scaled.recycle()
            out.toByteArray()
        }
    }

    fun uploadBytesToPresignedUrl(
        plainClient: OkHttpClient,
        uploadUrl: String,
        bytes: ByteArray,
        contentType: String
    ) {
        val request = Request.Builder()
            .url(uploadUrl)
            .put(bytes.toRequestBody(contentType.toMediaType()))
            .build()
        plainClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("图片上传失败（HTTP ${response.code}）")
            }
        }
    }
}
