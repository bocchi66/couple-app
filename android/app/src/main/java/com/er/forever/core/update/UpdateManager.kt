package com.er.forever.core.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.er.forever.BuildConfig
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.dto.AppVersionDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient
) {
    suspend fun checkForUpdate(): Result<AppVersionDto?> = runCatching {
        val latest = api.listAppVersions().items.firstOrNull()
        if (latest != null && latest.versionCode > BuildConfig.VERSION_CODE && latest.apkUrl.isNotBlank()) {
            latest
        } else {
            null
        }
    }

    suspend fun downloadApk(
        url: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "er-update.apk")
            if (outFile.exists()) outFile.delete()

            val request = Request.Builder().url(url).build()
            plainOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("下载安装包失败（HTTP ${response.code}）")
                }
                val body = response.body ?: throw IllegalStateException("安装包响应为空")
                val totalBytes = body.contentLength().coerceAtLeast(1L)
                body.byteStream().use { input ->
                    outFile.outputStream().use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                        output.flush()
                    }
                }
            }
            outFile
        }
    }

    fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
