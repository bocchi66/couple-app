package com.er.forever.core.ui.component

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.er.forever.core.i18n.LocalAppStrings
import com.er.forever.core.util.MotionPhotoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private val livePhotoHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}

private fun downloadBytes(url: String): ByteArray? {
    val req = Request.Builder().url(url).get().build()
    return livePhotoHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        resp.body?.bytes()
    }
}

private fun downloadLiveVideoToFile(context: android.content.Context, videoUrl: String): File? {
    MotionPhotoUtils.getCachedVideoFile(videoUrl)?.let { return it }
    val bytes = downloadBytes(videoUrl) ?: return null
    if (bytes.size < 1024) return null
    val dir = File(context.cacheDir, "motion_photos").apply { mkdirs() }
    val safeName = videoUrl.hashCode().toUInt().toString(16)
    val outFile = File(dir, "live_$safeName.mp4")
    if (!outFile.exists() || outFile.length() != bytes.size.toLong()) {
        outFile.writeBytes(bytes)
    }
    return outFile
}

@Composable
fun LivePhotoBadge(
    modifier: Modifier = Modifier,
    text: String = "LIVE"
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.56f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MotionPhotosOn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * 缩略图/卡片内使用的实况感知图片组件（网络 URL）：
 * 后台探测是否为 Motion Photo，若是则在右下角自动显示 LIVE 角标。
 */
@Composable
fun LiveAwareAsyncImage(
    imageUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val coverUrl = remember(imageUrl) { MotionPhotoUtils.stripLiveFragment(imageUrl) }
    val explicitLiveUrl = remember(imageUrl) { MotionPhotoUtils.extractLiveVideoUrl(imageUrl) }

    var isLive by remember(imageUrl) {
        mutableStateOf(
            explicitLiveUrl != null || MotionPhotoUtils.getCachedIsLive(coverUrl) == true
        )
    }

    LaunchedEffect(imageUrl) {
        if (explicitLiveUrl != null) {
            isLive = true
            return@LaunchedEffect
        }
        val cached = MotionPhotoUtils.getCachedIsLive(coverUrl)
        if (cached != null) {
            isLive = cached
            return@LaunchedEffect
        }
        if (coverUrl.startsWith("http")) {
            isLive = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = downloadBytes(coverUrl) ?: return@runCatching false
                    val mp4 = MotionPhotoUtils.extractMp4ToTempFile(context, bytes, coverUrl)
                    val detected = mp4 != null
                    MotionPhotoUtils.putCachedIsLive(coverUrl, detected)
                    detected
                }.getOrDefault(false)
            }
        }
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = coverUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
        )
        if (isLive) {
            LivePhotoBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
    }
}

/**
 * 写日记预览区使用的本地实况感知图片组件（Uri）：
 * 选图后立即检测是否为实况照片并在右下角显示 LIVE 角标，方便用户确认未被相册剥离。
 */
@Composable
fun LiveAwareLocalImage(
    uri: Uri,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val key = uri.toString()
    var isLive by remember(key) {
        mutableStateOf(MotionPhotoUtils.getCachedIsLive(key) == true)
    }

    LaunchedEffect(key) {
        isLive = withContext(Dispatchers.IO) {
            MotionPhotoUtils.isMotionPhotoUri(context, uri)
        }
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = uri,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
        )
        if (isLive) {
            LivePhotoBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            )
        }
    }
}

/**
 * 全屏大图查看器使用的实况图片播放组件：
 * - 点开大图后自动播放一次实况动态（播完停在静态图）；
 * - 点击左上角 LIVE 图标（或长按画面）可再次播放/暂停。
 */
@Composable
fun LivePhotoFullscreenView(
    imageUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val coverUrl = remember(imageUrl) { MotionPhotoUtils.stripLiveFragment(imageUrl) }
    val explicitLiveUrl = remember(imageUrl) { MotionPhotoUtils.extractLiveVideoUrl(imageUrl) }

    var liveVideoFile by remember(imageUrl) {
        mutableStateOf(
            if (explicitLiveUrl != null) {
                MotionPhotoUtils.getCachedVideoFile(explicitLiveUrl)
            } else {
                MotionPhotoUtils.getCachedVideoFile(coverUrl)
            }
        )
    }
    var isPlaying by remember(imageUrl) { mutableStateOf(false) }
    var hasAutoPlayed by remember(imageUrl) { mutableStateOf(false) }
    var playTrigger by remember(imageUrl) { mutableIntStateOf(0) }
    var videoAspectRatio by remember(imageUrl) { mutableFloatStateOf(0f) }

    LaunchedEffect(imageUrl) {
        isPlaying = false
        hasAutoPlayed = false
        if (explicitLiveUrl != null) {
            liveVideoFile = withContext(Dispatchers.IO) {
                runCatching { downloadLiveVideoToFile(context, explicitLiveUrl) }.getOrNull()
            }
            return@LaunchedEffect
        }
        val cachedFile = MotionPhotoUtils.getCachedVideoFile(coverUrl)
        if (cachedFile != null) {
            liveVideoFile = cachedFile
            return@LaunchedEffect
        }
        if (coverUrl.startsWith("http")) {
            liveVideoFile = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = downloadBytes(coverUrl) ?: return@runCatching null
                    MotionPhotoUtils.extractMp4ToTempFile(context, bytes, coverUrl)
                }.getOrNull()
            }
        }
    }

    // 点开大图检测到实况视频后，自动播放一次
    LaunchedEffect(liveVideoFile) {
        if (liveVideoFile != null && !hasAutoPlayed) {
            hasAutoPlayed = true
            playTrigger += 1
            isPlaying = true
        }
    }

    Box(
        modifier = modifier.pointerInput(liveVideoFile) {
            if (liveVideoFile != null) {
                detectTapGestures(
                    onLongPress = {
                        playTrigger += 1
                        isPlaying = true
                    },
                    onTap = {
                        if (isPlaying) isPlaying = false
                    }
                )
            }
        },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        val videoFile = liveVideoFile
        if (videoFile != null && isPlaying) {
            var mediaPlayerHolder by remember(videoFile, playTrigger) {
                mutableStateOf<MediaPlayer?>(null)
            }

            DisposableEffect(videoFile, playTrigger) {
                onDispose {
                    runCatching {
                        mediaPlayerHolder?.stop()
                        mediaPlayerHolder?.release()
                    }
                    mediaPlayerHolder = null
                }
            }

            val videoModifier = if (videoAspectRatio > 0f) {
                Modifier.aspectRatio(videoAspectRatio)
            } else {
                Modifier.fillMaxSize()
            }

            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            private var surface: Surface? = null

                            override fun onSurfaceTextureAvailable(
                                st: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                val s = Surface(st)
                                surface = s
                                val mp = MediaPlayer()
                                mediaPlayerHolder = mp
                                runCatching {
                                    mp.setDataSource(videoFile.absolutePath)
                                    mp.setSurface(s)
                                    mp.isLooping = false
                                    mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                        if (vw > 0 && vh > 0) {
                                            videoAspectRatio = vw.toFloat() / vh.toFloat()
                                        }
                                    }
                                    mp.setOnPreparedListener { player ->
                                        player.start()
                                    }
                                    mp.setOnCompletionListener {
                                        isPlaying = false
                                    }
                                    mp.setOnErrorListener { _, _, _ ->
                                        isPlaying = false
                                        true
                                    }
                                    mp.prepareAsync()
                                }.onFailure {
                                    isPlaying = false
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(
                                st: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) = Unit

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                runCatching {
                                    mediaPlayerHolder?.stop()
                                    mediaPlayerHolder?.release()
                                }
                                mediaPlayerHolder = null
                                surface?.release()
                                surface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                },
                modifier = videoModifier
            )
        }

        if (videoFile != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (isPlaying) {
                            isPlaying = false
                        } else {
                            playTrigger += 1
                            isPlaying = true
                        }
                    },
                shape = RoundedCornerShape(999.dp),
                color = if (isPlaying) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.62f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPlaying) s.livePlaying else s.liveReplay,
                        color = if (isPlaying) MaterialTheme.colorScheme.onPrimary else Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
