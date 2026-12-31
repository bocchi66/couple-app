package com.er.forever.core.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

const val MAX_DIARY_VOICE_SECONDS = 180

fun formatVoiceDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

class DiaryVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(): Result<File> = runCatching {
        cancel()
        val file = File(context.cacheDir, "diary_voice_${System.currentTimeMillis()}.m4a")
        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        instance.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(44_100)
            setAudioChannels(1)
            setMaxDuration(MAX_DIARY_VOICE_SECONDS * 1000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = instance
        outputFile = file
        startedAtMs = System.currentTimeMillis()
        file
    }.onFailure {
        cancel()
    }

    fun normalizedAmplitude(): Float {
        val rec = recorder ?: return 0f
        val amp = runCatching { rec.maxAmplitude }.getOrDefault(0)
        return (amp / 18_000f).coerceIn(0f, 1f)
    }

    fun elapsedSeconds(): Int {
        if (startedAtMs <= 0L) return 0
        return ((System.currentTimeMillis() - startedAtMs) / 1000L)
            .toInt()
            .coerceIn(0, MAX_DIARY_VOICE_SECONDS)
    }

    /**
     * 结束录音并返回 (录音文件, 时长秒数)。若录音过短或失败则返回 null 并清理临时文件。
     */
    fun stop(): Pair<File, Int>? {
        val rec = recorder
        val file = outputFile
        val elapsedSec = if (startedAtMs > 0L) {
            (((System.currentTimeMillis() - startedAtMs) + 400L) / 1000L)
                .toInt()
                .coerceIn(1, MAX_DIARY_VOICE_SECONDS)
        } else {
            0
        }
        val rawElapsedMs = if (startedAtMs > 0L) System.currentTimeMillis() - startedAtMs else 0L
        recorder = null
        outputFile = null
        startedAtMs = 0L

        if (rec == null || file == null) {
            runCatching { file?.delete() }
            return null
        }

        val stoppedOk = runCatching {
            rec.stop()
        }.isSuccess
        runCatching { rec.reset() }
        runCatching { rec.release() }

        if (!stoppedOk || rawElapsedMs < 600L || !file.exists() || file.length() <= 256L) {
            runCatching { file.delete() }
            return null
        }
        return file to elapsedSec
    }

    fun cancel() {
        val rec = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        startedAtMs = 0L
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        runCatching { file?.delete() }
    }
}

data class VoicePlaybackState(
    val activeKey: String? = null,
    val isPreparing: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

class DiaryVoicePlayer(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var progressJob: Job? = null

    fun toggle(key: String, source: String, fallbackDurationSec: Int = 0) {
        if (source.isBlank()) return
        val current = _state.value
        if (current.activeKey == key && (current.isPlaying || current.isPreparing)) {
            stop()
            return
        }

        stop()
        val fallbackDurationMs = fallbackDurationSec.coerceAtLeast(0) * 1000
        _state.value = VoicePlaybackState(
            activeKey = key,
            isPreparing = true,
            isPlaying = false,
            positionMs = 0,
            durationMs = fallbackDurationMs
        )

        val mp = MediaPlayer()
        player = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(source)
            mp.setOnPreparedListener { readyPlayer ->
                if (player !== readyPlayer) return@setOnPreparedListener
                val totalMs = readyPlayer.duration.takeIf { it > 0 } ?: fallbackDurationMs
                readyPlayer.start()
                _state.value = VoicePlaybackState(
                    activeKey = key,
                    isPreparing = false,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = totalMs
                )
                startProgressLoop(key, readyPlayer, totalMs)
            }
            mp.setOnCompletionListener {
                if (player === it) {
                    stop()
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                if (player === mp) {
                    stop()
                }
                true
            }
            mp.prepareAsync()
        }.onFailure {
            stop()
        }
    }

    private fun startProgressLoop(key: String, mp: MediaPlayer, totalMs: Int) {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive && player === mp) {
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                _state.value = _state.value.copy(
                    activeKey = key,
                    isPreparing = false,
                    isPlaying = playing,
                    positionMs = pos,
                    durationMs = totalMs.coerceAtLeast(pos)
                )
                if (!playing) break
                delay(120L)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        val mp = player
        player = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        _state.value = VoicePlaybackState()
    }
}
