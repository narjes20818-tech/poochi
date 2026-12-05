package com.example.assistant

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.PetAiService
import com.example.audio.PetVoiceSpeaker
import com.example.model.PetProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "WakeWordService"
private const val CHANNEL_ID = "pouchi_standby_channel"
private const val NOTIFICATION_ID = 4401

class WakeWordAssistantService : Service() {

    companion object {
        const val ACTION_START = "com.example.assistant.action.START_STANDBY"
        const val ACTION_STOP = "com.example.assistant.action.STOP_STANDBY"

        fun start(context: Context) {
            val intent = Intent(context, WakeWordAssistantService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeWordAssistantService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var assistantPrefs: AssistantPreferences
    private lateinit var aiService: PetAiService
    private lateinit var voiceSpeaker: PetVoiceSpeaker
    private lateinit var actionExecutor: PhoneActionExecutor

    private var speechRecognizer: SpeechRecognizer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isStopping = false
    private var isListeningActive = false
    private var isProcessingCommand = false
    private var awaitingFollowUpCommand = false

    override fun onCreate() {
        super.onCreate()
        assistantPrefs = AssistantPreferences(this)
        aiService = PetAiService()
        voiceSpeaker = PetVoiceSpeaker(this)
        actionExecutor = PhoneActionExecutor(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            assistantPrefs.setStandbyEnabled(false)
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic || !SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.w(TAG, "Cannot start standby listener: micGranted=$hasMic")
            assistantPrefs.setStandbyEnabled(false)
            AssistantBridge.setStandbyRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        val wakeWord = assistantPrefs.getWakeWord()
        val notification = buildNotification(
            title = "پوچی بیدار و آماده است 🐾",
            subtitle = "در حالت استندبای صدا بزن: «$wakeWord»",
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Foreground microphone service blocked by OS security policy", e)
            assistantPrefs.setStandbyEnabled(false)
            AssistantBridge.setStandbyRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLockIfNeeded()
        assistantPrefs.setStandbyEnabled(true)
        AssistantBridge.setStandbyRunning(true)
        isStopping = false
        scheduleListenCycle(delayMs = 250L)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireWakeLockIfNeeded() {
        if (wakeLock?.isHeld == true) return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "pouchi:StandbyWakeLock"
            )?.apply {
                setReferenceCounted(false)
                // Re-acquire up to 4 hours at a time during active standby mode
                acquire(4 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire partial wake lock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun scheduleListenCycle(delayMs: Long) {
        if (isStopping || isProcessingCommand) return
        mainHandler.removeCallbacks(startListeningRunnable)
        mainHandler.postDelayed(startListeningRunnable, delayMs)
    }

    private val startListeningRunnable = Runnable {
        if (isStopping || isProcessingCommand || isListeningActive) return@Runnable
        startListeningOnMain()
    }

    private fun startListeningOnMain() {
        if (isStopping || isProcessingCommand) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopServiceCleanly()
            return
        }
        try {
            destroyRecognizer()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningActive = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListeningActive = false
                }

                override fun onError(error: Int) {
                    isListeningActive = false
                    if (isStopping) return
                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            assistantPrefs.setStandbyEnabled(false)
                            stopServiceCleanly()
                        }
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            awaitingFollowUpCommand = false
                            AssistantBridge.setCommandListening(false)
                            scheduleListenCycle(450L)
                        }
                        else -> {
                            awaitingFollowUpCommand = false
                            AssistantBridge.setCommandListening(false)
                            scheduleListenCycle(1_600L)
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningActive = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val best = matches.firstOrNull { it.isNotBlank() }.orEmpty()
                    handleRecognizedTranscript(best)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        AssistantBridge.setLastHeardPhrase(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(recognizerIntent)
        } catch (e: Exception) {
            Log.w(TAG, "SpeechRecognizer cycle error", e)
            isListeningActive = false
            scheduleListenCycle(2_000L)
        }
    }

    private fun handleRecognizedTranscript(transcript: String) {
        if (isStopping) return
        val clean = transcript.trim()
        if (clean.isEmpty()) {
            scheduleListenCycle(450L)
            return
        }

        AssistantBridge.setLastHeardPhrase(clean)
        val wakeWord = assistantPrefs.getWakeWord()
        val matchResult = matchWakeWord(clean, wakeWord)

        if (awaitingFollowUpCommand) {
            awaitingFollowUpCommand = false
            AssistantBridge.setCommandListening(false)
            val commandText = matchResult?.remainder?.ifBlank { clean } ?: clean
            processAssistantCommand(commandText)
            return
        }

        if (matchResult == null) {
            // Wake word was not called; keep listening silently in background
            scheduleListenCycle(450L)
            return
        }

        if (matchResult.remainder.isBlank()) {
            // User called Pouchi by name alone ("پوچی!") -> greet and await their command!
            isProcessingCommand = true
            awaitingFollowUpCommand = true
            AssistantBridge.setCommandListening(true)
            updateNotification("جانم! گوش می‌کنم… 🐾", "دستورت رو بگو تا انجامش بدم")
            voiceSpeaker.speakPersian(
                text = "جانم! گوش می‌کنم!",
                voiceStyle = assistantPrefs.getVoiceStyle(),
            )
            serviceScope.launch {
                delay(1_450L)
                isProcessingCommand = false
                if (!isStopping) {
                    scheduleListenCycle(150L)
                }
            }
        } else {
            processAssistantCommand(matchResult.remainder)
        }
    }

    private fun processAssistantCommand(commandText: String) {
        isProcessingCommand = true
        AssistantBridge.setCommandListening(true)
        updateNotification("پوچی در حال انجام دستور… ✨", commandText)

        serviceScope.launch {
            try {
                val aiReply = aiService.streamPetReply(
                    pet = PetProfile(name = "پوچی"),
                    recentMessages = emptyList(),
                    userMessage = commandText,
                    isVoiceMode = true,
                    isAssistantCommandMode = true,
                    onPartialReply = {},
                )

                val execResult = aiReply.requestedAction?.let { cmd ->
                    actionExecutor.execute(cmd, fromBackgroundService = true)
                }

                val spokenResponse = buildString {
                    append(aiReply.text)
                    if (execResult != null && !execResult.executed) {
                        append(" ")
                        append(execResult.feedbackFa)
                    }
                }.trim()

                AssistantBridge.setLastStandbyReply(spokenResponse)
                AssistantBridge.emitWakeEvent(
                    WakeAssistantEvent(
                        userCommand = commandText,
                        replyText = spokenResponse,
                        executedFeedback = execResult?.feedbackFa,
                        command = aiReply.requestedAction,
                    )
                )

                updateNotification(
                    title = execResult?.feedbackFa ?: "پاسخ پوچی 🐾",
                    subtitle = spokenResponse,
                )

                voiceSpeaker.speakPersian(
                    text = spokenResponse,
                    voiceStyle = assistantPrefs.getVoiceStyle(),
                )
                // Give TTS breathing room so Pouchi does not listen to its own speaker output
                val estimatedSpeakMs = (spokenResponse.length * 65L).coerceIn(1_800L, 5_500L)
                delay(estimatedSpeakMs)
            } catch (e: Exception) {
                Log.w(TAG, "Standby command processing failed", e)
                val errReply = "ببخشید، الان ارتباطم برقرار نشد. دوباره صدام کن!"
                voiceSpeaker.speakPersian(errReply, voiceStyle = assistantPrefs.getVoiceStyle())
                delay(2_200L)
            } finally {
                AssistantBridge.setCommandListening(false)
                isProcessingCommand = false
                if (!isStopping) {
                    updateNotification(
                        title = "پوچی بیدار و آماده است 🐾",
                        subtitle = "در حالت استندبای صدا بزن: «${assistantPrefs.getWakeWord()}»",
                    )
                    scheduleListenCycle(500L)
                }
            }
        }
    }

    private data class WakeMatch(val remainder: String)

    private fun matchWakeWord(transcript: String, wakeWord: String): WakeMatch? {
        val normTranscript = normalizePersian(transcript)
        val normWake = normalizePersian(wakeWord)
        if (normWake.isBlank()) return null

        val idx = normTranscript.indexOf(normWake)
        if (idx < 0) return null

        val after = normTranscript.substring(idx + normWake.length)
            .removePrefix("جون")
            .removePrefix("جان")
            .removePrefix("عزیزم")
            .trim()
        return WakeMatch(remainder = after)
    }

    private fun normalizePersian(text: String): String {
        return text
            .lowercase()
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ك', 'ک')
            .replace('\u200c', ' ')
            .replace(Regex("[\\p{Punct}،؟؛!«»]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            isListeningActive = false
        }
    }

    private fun stopServiceCleanly() {
        isStopping = true
        mainHandler.removeCallbacks(startListeningRunnable)
        destroyRecognizer()
        voiceSpeaker.stop()
        releaseWakeLock()
        AssistantBridge.setStandbyRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "دستیار صوتی همیشه بیدار پوچی",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "گوش دادن پوچی به صدای بیدارباش در حالت استندبای"
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(title: String, subtitle: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(title, subtitle))
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, WakeWordAssistantService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "توقف شنود", stopPending)
            .build()
    }

    override fun onDestroy() {
        isStopping = true
        mainHandler.removeCallbacks(startListeningRunnable)
        destroyRecognizer()
        voiceSpeaker.shutdown()
        releaseWakeLock()
        AssistantBridge.setStandbyRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }
}
