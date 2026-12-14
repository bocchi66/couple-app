package com.er.forever.core.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Motion Photo (Android Live / 动态照片) 工具：
 * 通过 XMP 元数据与结构化 MP4 Box 链校验识别内嵌 MP4 的 JPEG（兼容小米 HyperOS/MIUI MVIMG、
 * Ultra HDR Gainmap、OPPO、vivo、三星、Google Pixel、荣耀等），
 * 并按需将内嵌 MP4 提取到缓存文件用于播放。
 */
object MotionPhotoUtils {

    private val MICRO_VIDEO_OFFSET_REGEX = Regex("""GCamera:MicroVideoOffset="(\d+)"""")
    private val MOTION_PHOTO_ITEM_LENGTH_REGEX = Regex(
        """Item:Semantic="MotionPhoto"[\s\S]{0,160}?Item:Length="(\d+)"|Item:Length="(\d+)"[\s\S]{0,160}?Item:Semantic="MotionPhoto""""
    )
    private val VIDEO_MIME_LENGTH_REGEX = Regex(
        """Item:Mime="video/mp4"[\s\S]{0,160}?Item:Length="(\d+)"|Item:Length="(\d+)"[\s\S]{0,160}?Item:Mime="video/mp4""""
    )

    private val SAMSUNG_MARKER = "MotionPhoto_Data".toByteArray(StandardCharsets.US_ASCII)

    private val NEXT_MP4_BOXES = setOf(
        "moov", "mdat", "free", "wide", "meta", "uuid", "skip", "pdin"
    )

    private val isLiveCache = ConcurrentHashMap<String, Boolean>()
    private val videoFileCache = ConcurrentHashMap<String, File>()

    const val LIVE_FRAGMENT_PREFIX = "#live="

    fun buildLiveImageUrl(coverUrl: String, videoUrl: String): String {
        val cleanCover = stripLiveFragment(coverUrl)
        return "$cleanCover$LIVE_FRAGMENT_PREFIX$videoUrl"
    }

    fun stripLiveFragment(url: String): String {
        val idx = url.indexOf(LIVE_FRAGMENT_PREFIX)
        return if (idx >= 0) url.substring(0, idx) else url
    }

    fun extractLiveVideoUrl(url: String): String? {
        val idx = url.indexOf(LIVE_FRAGMENT_PREFIX)
        if (idx < 0) return null
        return url.substring(idx + LIVE_FRAGMENT_PREFIX.length).trim().takeIf { it.startsWith("http") }
    }

    fun extractMp4Bytes(imageBytes: ByteArray): ByteArray? {
        val offset = findEmbeddedMp4Offset(imageBytes)
        if (offset <= 0 || offset >= imageBytes.size) return null
        return imageBytes.copyOfRange(offset, imageBytes.size)
    }

    fun getCachedIsLive(key: String): Boolean? = isLiveCache[key]

    fun putCachedIsLive(key: String, isLive: Boolean) {
        isLiveCache[key] = isLive
    }

    fun getCachedVideoFile(key: String): File? =
        videoFileCache[key]?.takeIf { it.exists() && it.length() > 0L }

    fun isMotionPhoto(bytes: ByteArray): Boolean {
        return findEmbeddedMp4Offset(bytes) > 0
    }

    fun isMotionPhotoUri(context: Context, uri: Uri): Boolean {
        val key = uri.toString()
        isLiveCache[key]?.let { return it }
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return false
        val detected = isMotionPhoto(bytes)
        isLiveCache[key] = detected
        return detected
    }

    fun findEmbeddedMp4Offset(bytes: ByteArray): Int {
        if (bytes.size < 4096) return -1

        // 1. 检查前 128KB 中的 XMP 元数据（Google / 小米 / OPPO / vivo / 荣耀等）
        val headerLen = minOf(bytes.size, 131072)
        val headerStr = String(bytes, 0, headerLen, StandardCharsets.ISO_8859_1)

        MICRO_VIDEO_OFFSET_REGEX.find(headerStr)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { tailLen ->
            if (tailLen in 4096 until bytes.size) {
                val offset = bytes.size - tailLen
                if (looksLikeValidMp4Start(bytes, offset)) return offset
            }
        }

        val xmpMatch = MOTION_PHOTO_ITEM_LENGTH_REGEX.find(headerStr)
            ?: VIDEO_MIME_LENGTH_REGEX.find(headerStr)
        if (xmpMatch != null) {
            val lenStr = xmpMatch.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: xmpMatch.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
            val tailLen = lenStr?.toIntOrNull()
            if (tailLen != null && tailLen in 4096 until bytes.size) {
                val offset = bytes.size - tailLen
                if (looksLikeValidMp4Start(bytes, offset)) return offset
            }
        }

        // 2. 三星 MotionPhoto_Data 标记扫描
        val samsungIdx = indexOfBytes(bytes, SAMSUNG_MARKER, start = 4096)
        if (samsungIdx > 0) {
            val candidate = samsungIdx + SAMSUNG_MARKER.size
            if (looksLikeValidMp4Start(bytes, candidate)) return candidate
        }

        // 3. 结构化 MP4 Box 链扫描：ftyp 之后必须紧跟合法的下一级 MP4 Box（moov/mdat/free/meta 等）
        val startScan = 4096
        val limit = bytes.size - 24
        for (i in startScan until limit) {
            if (bytes[i + 4] == 'f'.code.toByte() &&
                bytes[i + 5] == 't'.code.toByte() &&
                bytes[i + 6] == 'y'.code.toByte() &&
                bytes[i + 7] == 'p'.code.toByte()
            ) {
                if (looksLikeValidMp4Start(bytes, i) && bytes.size - i >= 4096) {
                    return i
                }
            }
        }

        return -1
    }

    private fun looksLikeValidMp4Start(bytes: ByteArray, offset: Int): Boolean {
        if (offset < 0 || offset + 16 >= bytes.size) return false
        if (bytes[offset + 4] != 'f'.code.toByte() ||
            bytes[offset + 5] != 't'.code.toByte() ||
            bytes[offset + 6] != 'y'.code.toByte() ||
            bytes[offset + 7] != 'p'.code.toByte()
        ) {
            return false
        }
        val boxSize = ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
        if (boxSize !in 16..512) return false

        val nextBoxOffset = offset + boxSize
        if (nextBoxOffset + 8 > bytes.size) return false
        val nextBoxType = String(bytes, nextBoxOffset + 4, 4, StandardCharsets.US_ASCII)
        return nextBoxType in NEXT_MP4_BOXES
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, start: Int = 0): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        val maxStart = haystack.size - needle.size
        for (i in start..maxStart) {
            var match = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    match = false
                    break
                }
            }
            if (match) return i
        }
        return -1
    }

    fun extractMp4ToTempFile(context: Context, imageBytes: ByteArray, cacheKey: String): File? {
        val offset = findEmbeddedMp4Offset(imageBytes)
        if (offset <= 0 || offset >= imageBytes.size) {
            isLiveCache[cacheKey] = false
            return null
        }

        isLiveCache[cacheKey] = true
        val dir = File(context.cacheDir, "motion_photos").apply { mkdirs() }
        val safeName = cacheKey.hashCode().toUInt().toString(16)
        val outFile = File(dir, "live_$safeName.mp4")
        val expectedSize = (imageBytes.size - offset).toLong()
        if (!outFile.exists() || outFile.length() != expectedSize) {
            outFile.outputStream().use { out ->
                out.write(imageBytes, offset, imageBytes.size - offset)
            }
        }
        videoFileCache[cacheKey] = outFile
        return outFile
    }
}
