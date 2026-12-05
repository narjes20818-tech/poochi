package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.model.VoiceStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

private const val TTS_TAG = "PetVoiceSpeaker"

class PetVoiceSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeechJob: Job? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var supportsPersian: Boolean = false

    @Volatile
    var isMuted: Boolean = false

    private val geminiTtsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            },
        )
    }

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val faLocale = Locale.forLanguageTag("fa-IR")
                val result = tts?.setLanguage(faLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                supportsPersian = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                if (supportsPersian) {
                    tts?.setPitch(VoiceStyle.PLAYFUL.ttsPitch)
                    tts?.setSpeechRate(VoiceStyle.PLAYFUL.ttsRate)
                }
                isReady = true
            }
        }
    }

    fun speakPersian(
        text: String,
        voiceStyle: VoiceStyle = VoiceStyle.PLAYFUL,
        forceCloudVoice: Boolean = false,
    ) {
        if (isMuted) return
        val clean = text
            .replace(Regex("\\[\\[.*?\\]\\]"), "")
            .replace(Regex("[\\p{So}\\p{Cn}]"), "")
            .trim()
            .take(500)
        if (clean.isEmpty()) return

        stop()

        if (!forceCloudVoice && isReady && supportsPersian) {
            try {
                tts?.setPitch(voiceStyle.ttsPitch)
                tts?.setSpeechRate(voiceStyle.ttsRate)
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "pouchi_reply")
                return
            } catch (e: Exception) {
                Log.w(TTS_TAG, "Local TTS failed, falling back to Gemini TTS", e)
            }
        }

        // Cloud Persian voice synthesis via Gemini TTS when device lacks fa-IR voice
        activeSpeechJob = scope.launch {
            try {
                val audioPart = withTimeout(18_000L) {
                    val response = geminiTtsModel.generateContent(
                        "Speak this Persian sentence aloud clearly in a ${voiceStyle.geminiToneHint}: $clean"
                    )
                    response.candidates.firstOrNull()
                        ?.content?.parts
                        ?.filterIsInstance<InlineDataPart>()
                        ?.firstOrNull()
                } ?: return@launch

                if (isMuted) return@launch
                val playableFile = withContext(Dispatchers.IO) {
                    writeAudioToCacheFile(audioPart.inlineData, audioPart.mimeType)
                } ?: return@launch

                playAudioFile(playableFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TTS_TAG, "Gemini TTS synthesis failed", e)
            }
        }
    }

    private fun writeAudioToCacheFile(bytes: ByteArray, mimeType: String): File? {
        if (bytes.isEmpty()) return null
        val lowerMime = mimeType.lowercase()
        val file = File(appContext.cacheDir, "pouchi_voice.wav")
        return try {
            FileOutputStream(file).use { out ->
                if (lowerMime.contains("l16") || lowerMime.contains("pcm")) {
                    val sampleRate = Regex("rate=(\\d+)").find(lowerMime)
                        ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24_000
                    out.write(buildWavHeader(bytes.size, sampleRate, channels = 1, bitsPerSample = 16))
                }
                out.write(bytes)
            }
            file
        } catch (e: Exception) {
            Log.w(TTS_TAG, "Failed writing TTS audio cache file", e)
            null
        }
    }

    private fun buildWavHeader(
        pcmDataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmDataSize + 36
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmDataSize)
        }.array()
    }

    private fun playAudioFile(file: File) {
        releaseMediaPlayer()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .build()
            )
            setOnPreparedListener {
                if (!isMuted) it.start()
            }
            setOnCompletionListener {
                releaseMediaPlayer()
            }
            setOnErrorListener { _, _, _ ->
                releaseMediaPlayer()
                true
            }
        }
        mediaPlayer = player
        try {
            player.setDataSource(file.absolutePath)
            player.prepareAsync()
        } catch (e: Exception) {
            Log.w(TTS_TAG, "Failed playing TTS file", e)
            releaseMediaPlayer()
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun stop() {
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        releaseMediaPlayer()
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
        scope.cancel()
    }
}
