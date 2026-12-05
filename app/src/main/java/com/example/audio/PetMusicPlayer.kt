package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val MUSIC_TAG = "PetMusicPlayer"
private const val MEDIA_USER_AGENT = "PouchiPetApp/1.0 (Android; VirtualPet)"

data class AudioPlaybackState(
    val activeUrl: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val progress: Float = 0f,
    val durationMs: Int = 0,
    val positionMs: Int = 0,
    val error: String? = null,
)

class PetMusicPlayer(
    private val appContext: Context? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            val vol = if (value) 0f else 1f
            try {
                mediaPlayer?.setVolume(vol, vol)
            } catch (_: Exception) {
            }
        }

    fun togglePlay(rawUrl: String) {
        val url = when {
            rawUrl.startsWith("https://") -> rawUrl
            rawUrl.startsWith("http://") -> "https://" + rawUrl.substring(7)
            else -> return
        }

        val current = _state.value
        val mp = mediaPlayer
        if ((current.activeUrl == url || current.activeUrl == rawUrl) && mp != null && !current.isBuffering && current.error == null) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    _state.value = current.copy(isPlaying = false, error = null)
                    progressJob?.cancel()
                } else {
                    mp.start()
                    _state.value = current.copy(isPlaying = true, error = null)
                    startProgressUpdates()
                }
                return
            } catch (e: Exception) {
                Log.w(MUSIC_TAG, "Error toggling playback, restarting", e)
            }
        }

        stop()
        _state.value = AudioPlaybackState(
            activeUrl = rawUrl,
            isPlaying = false,
            isBuffering = true,
            progress = 0f,
        )

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { readyPlayer ->
                val vol = if (isMuted) 0f else 1f
                readyPlayer.setVolume(vol, vol)
                readyPlayer.start()
                _state.value = AudioPlaybackState(
                    activeUrl = rawUrl,
                    isPlaying = true,
                    isBuffering = false,
                    progress = 0f,
                    durationMs = readyPlayer.duration.coerceAtLeast(0),
                    positionMs = 0,
                )
                startProgressUpdates()
            }
            setOnCompletionListener {
                progressJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    progress = 0f,
                    positionMs = 0,
                )
            }
            setOnErrorListener { _, what, extra ->
                Log.e(MUSIC_TAG, "MediaPlayer error what=$what extra=$extra for $url")
                progressJob?.cancel()
                _state.value = AudioPlaybackState(
                    activeUrl = rawUrl,
                    isPlaying = false,
                    isBuffering = false,
                    error = "پخش این فایل صوتی ممکن نشد. دوباره بزن یا آهنگ دیگری بخواه.",
                )
                true
            }
        }
        mediaPlayer = player
        try {
            val ctx = appContext
            if (ctx != null) {
                player.setDataSource(
                    ctx.applicationContext,
                    Uri.parse(url),
                    mapOf("User-Agent" to MEDIA_USER_AGENT),
                )
            } else {
                player.setDataSource(url)
            }
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(MUSIC_TAG, "Failed to prepare audio URL", e)
            stop()
            _state.value = AudioPlaybackState(
                activeUrl = rawUrl,
                error = "خطا در بارگذاری فایل صوتی",
            )
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    _state.value = _state.value.copy(
                        durationMs = dur,
                        positionMs = pos,
                        progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    )
                }
                delay(250L)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = AudioPlaybackState()
    }

    fun shutdown() {
        stop()
        scope.cancel()
    }
}
