package com.er.forever.core.util

import android.content.Context
import android.net.Uri
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.dto.UploadSignRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupZipHelper {

    data class ZipExportStats(
        val downloadedCount: Int,
        val failedCount: Int
    )

    data class ParsedBackupResult(
        val rawJson: String,
        val isZip: Boolean,
        val mediaCount: Int
    )

    fun writeZipBackup(
        context: Context,
        uri: Uri,
        rawJson: String,
        plainClient: OkHttpClient,
        onProgress: (String) -> Unit
    ): ZipExportStats {
        val root = JSONObject(rawJson)
        val data = root.optJSONObject("data") ?: JSONObject()
        val urls = collectMediaUrls(data)
        val mediaFilesMap = JSONObject()
        var downloaded = 0
        var failed = 0

        context.contentResolver.openOutputStream(uri)?.use { rawOut ->
            ZipOutputStream(rawOut).use { zipOut ->
                urls.forEachIndexed { index, url ->
                    onProgress("正在打包媒体 ${index + 1}/${urls.size}...")
                    val fetched = runCatching { downloadBytes(plainClient, url) }.getOrNull()
                    if (fetched != null && fetched.first.isNotEmpty()) {
                        val ext = resolveExtension(url, fetched.second)
                        val entryName = String.format(Locale.US, "media/%04d.%s", index + 1, ext)
                        zipOut.putNextEntry(ZipEntry(entryName))
                        zipOut.write(fetched.first)
                        zipOut.closeEntry()
                        mediaFilesMap.put(url, entryName)
                        downloaded++
                    } else {
                        failed++
                    }
                }

                onProgress("正在生成备份清单...")
                root.put("media_files", mediaFilesMap)
                val formattedJson = root.toString(2).toByteArray(Charsets.UTF_8)
                zipOut.putNextEntry(ZipEntry("backup.json"))
                zipOut.write(formattedJson)
                zipOut.closeEntry()
                zipOut.finish()
            }
        } ?: throw IllegalStateException("无法写入所选文件")

        return ZipExportStats(downloadedCount = downloaded, failedCount = failed)
    }

    fun readAndInspectBackup(
        context: Context,
        uri: Uri
    ): ParsedBackupResult {
        val header = ByteArray(4)
        val headerLen = context.contentResolver.openInputStream(uri)?.use { input ->
            input.read(header)
        } ?: throw IllegalStateException("无法读取所选文件")

        val isZip = headerLen >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        if (!isZip) {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("无法读取所选文件")
            return ParsedBackupResult(rawJson = raw, isZip = false, mediaCount = 0)
        }

        var backupJson: String? = null
        var entryMediaCount = 0
        context.contentResolver.openInputStream(uri)?.use { rawIn ->
            ZipInputStream(rawIn).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        if (entry.name == "backup.json" || entry.name.endsWith("/backup.json")) {
                            backupJson = readCurrentEntryBytes(zipIn).toString(Charsets.UTF_8)
                        } else if (entry.name.startsWith("media/")) {
                            entryMediaCount++
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        } ?: throw IllegalStateException("无法读取所选压缩包")

        val resolvedJson = backupJson ?: throw IllegalStateException("压缩包中未找到 backup.json")
        val root = JSONObject(resolvedJson)
        val mapCount = root.optJSONObject("media_files")?.length() ?: 0
        return ParsedBackupResult(
            rawJson = resolvedJson,
            isZip = true,
            mediaCount = maxOf(entryMediaCount, mapCount)
        )
    }

    suspend fun prepareZipImportJson(
        context: Context,
        uri: Uri,
        rawJson: String,
        api: PocketBaseApi,
        plainClient: OkHttpClient,
        onProgress: (String) -> Unit
    ): String {
        val root = JSONObject(rawJson)
        val mediaFiles = root.optJSONObject("media_files") ?: return rawJson

        val entryToOriginalUrls = mutableMapOf<String, MutableList<String>>()
        val keys = mediaFiles.keys()
        while (keys.hasNext()) {
            val originalUrl = keys.next()
            val entryName = mediaFiles.optString(originalUrl)
            if (entryName.isNotBlank()) {
                entryToOriginalUrls.getOrPut(entryName) { mutableListOf() }.add(originalUrl)
            }
        }
        if (entryToOriginalUrls.isEmpty()) return rawJson

        val total = entryToOriginalUrls.size
        var uploadedIndex = 0
        val urlReplacementMap = mutableMapOf<String, String>()

        context.contentResolver.openInputStream(uri)?.use { rawIn ->
            ZipInputStream(rawIn).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val originalUrls = if (!entry.isDirectory) entryToOriginalUrls[entry.name] else null
                    if (originalUrls != null) {
                        val bytes = readCurrentEntryBytes(zipIn)
                        if (bytes.isNotEmpty()) {
                            uploadedIndex++
                            onProgress("正在上传媒体 $uploadedIndex/$total...")
                            val rawExt = entry.name.substringAfterLast('.', "jpg").lowercase(Locale.US)
                            val signExt = when (rawExt) {
                                "mp4", "png", "webp", "jpeg", "jpg" -> rawExt
                                else -> "jpg"
                            }
                            val sign = api.signUpload(UploadSignRequest(ext = signExt))
                            ImageUploadUtils.uploadBytesToPresignedUrl(
                                plainClient = plainClient,
                                uploadUrl = sign.uploadUrl,
                                bytes = bytes,
                                contentType = sign.contentType
                            )
                            originalUrls.forEach { oldUrl ->
                                urlReplacementMap[oldUrl] = sign.publicUrl
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        } ?: throw IllegalStateException("无法读取压缩包文件")

        if (urlReplacementMap.isNotEmpty()) {
            val data = root.optJSONObject("data")
            if (data != null) {
                rewriteMediaUrls(data, urlReplacementMap)
            }
        }
        root.remove("media_files")
        return root.toString()
    }

    private fun collectMediaUrls(data: JSONObject): List<String> {
        val result = LinkedHashSet<String>()

        fun addRawMedia(raw: String) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return
            val cover = MotionPhotoUtils.stripLiveFragment(trimmed).trim()
            if (cover.startsWith("http://") || cover.startsWith("https://")) {
                result.add(cover)
            }
            val liveVideo = MotionPhotoUtils.extractLiveVideoUrl(trimmed)
            if (!liveVideo.isNullOrBlank()) {
                result.add(liveVideo)
            }
        }

        fun scanArrayField(collectionKey: String, fieldKey: String) {
            val arr = data.optJSONArray(collectionKey) ?: return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imgs = obj.optJSONArray(fieldKey) ?: continue
                for (j in 0 until imgs.length()) {
                    addRawMedia(imgs.optString(j))
                }
            }
        }

        scanArrayField("diaries", "images")
        scanArrayField("diary_comments", "images")
        scanArrayField("pins", "images")

        val choreLogs = data.optJSONArray("chore_logs")
        if (choreLogs != null) {
            for (i in 0 until choreLogs.length()) {
                val obj = choreLogs.optJSONObject(i) ?: continue
                addRawMedia(obj.optString("photo"))
            }
        }

        return result.toList()
    }

    private fun rewriteMediaUrls(data: JSONObject, replacementMap: Map<String, String>) {
        fun rewriteSingle(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return raw
            val oldCover = MotionPhotoUtils.stripLiveFragment(trimmed).trim()
            val oldLive = MotionPhotoUtils.extractLiveVideoUrl(trimmed)
            val newCover = replacementMap[oldCover] ?: oldCover
            return if (!oldLive.isNullOrBlank()) {
                val newLive = replacementMap[oldLive] ?: oldLive
                MotionPhotoUtils.buildLiveImageUrl(newCover, newLive)
            } else {
                newCover
            }
        }

        fun rewriteArrayField(collectionKey: String, fieldKey: String) {
            val arr = data.optJSONArray(collectionKey) ?: return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imgs = obj.optJSONArray(fieldKey) ?: continue
                val updated = JSONArray()
                for (j in 0 until imgs.length()) {
                    updated.put(rewriteSingle(imgs.optString(j)))
                }
                obj.put(fieldKey, updated)
            }
        }

        rewriteArrayField("diaries", "images")
        rewriteArrayField("diary_comments", "images")
        rewriteArrayField("pins", "images")

        val choreLogs = data.optJSONArray("chore_logs")
        if (choreLogs != null) {
            for (i in 0 until choreLogs.length()) {
                val obj = choreLogs.optJSONObject(i) ?: continue
                val oldPhoto = obj.optString("photo")
                if (oldPhoto.isNotBlank()) {
                    obj.put("photo", rewriteSingle(oldPhoto))
                }
            }
        }
    }

    private fun downloadBytes(plainClient: OkHttpClient, url: String): Pair<ByteArray, String?> {
        val req = Request.Builder().url(url).get().build()
        plainClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            return bytes to resp.header("Content-Type")
        }
    }

    private fun resolveExtension(url: String, contentType: String?): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val extFromPath = path.substringAfterLast('.', "")
        if (extFromPath in setOf("jpg", "jpeg", "png", "webp", "gif", "mp4")) {
            return extFromPath
        }
        val ct = contentType?.lowercase(Locale.US).orEmpty()
        return when {
            "mp4" in ct -> "mp4"
            "png" in ct -> "png"
            "webp" in ct -> "webp"
            "gif" in ct -> "gif"
            else -> "jpg"
        }
    }

    private fun readCurrentEntryBytes(zipIn: ZipInputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val read = zipIn.read(chunk)
            if (read <= 0) break
            buffer.write(chunk, 0, read)
        }
        return buffer.toByteArray()
    }
}
