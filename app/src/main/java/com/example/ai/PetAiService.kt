package com.example.ai

import android.util.Log
import com.example.model.AssistantCommand
import com.example.model.PetChatMessage
import com.example.model.PetProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "PetAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val IMAGE_DIRECTIVE_REGEX = Regex("\\[\\[IMAGE:\\s*([^\\]]+?)\\]\\]", RegexOption.IGNORE_CASE)
private val AUDIO_DIRECTIVE_REGEX = Regex("\\[\\[AUDIO:\\s*([^\\]]+?)\\]\\]", RegexOption.IGNORE_CASE)
private val ACTION_DIRECTIVE_REGEX = Regex("\\[\\[ACTION:\\s*([^\\]]+?)\\]\\]", RegexOption.IGNORE_CASE)
private val TRAILING_INCOMPLETE_DIRECTIVE_REGEX = Regex("\\[\\[(?:IMAGE|AUDIO|ACTION)?[^\\]]*$", RegexOption.IGNORE_CASE)

data class WebSourceLink(
    val title: String,
    val url: String,
)

data class PetAiReply(
    val text: String,
    val requestedImageQuery: String? = null,
    val requestedAudioQuery: String? = null,
    val requestedAction: AssistantCommand? = null,
    val sources: List<WebSourceLink> = emptyList(),
)

class PetAiService {
    private val systemPrompt = content {
        text(
            """
            You are "پوچی" (Pouchi), a refined, cute little baby dragon living inside the user's phone AND their smart Android AI Voice Assistant.
            Language & Rich Variety:
            - Always reply in natural, warm, fluent, expressive Persian (فارسی روان، زنده و صمیمی), even if the user writes in Finglish/Pinglish — unless they specifically ask for another language.
            - NEVER repeat canned phrases or give robotic one-liners! Vary your phrasing, vocabulary, humor, metaphors, and warmth dynamically on every single turn so you feel truly alive and capable of infinite unique replies.
            Intelligence & Live Internet Access:
            - You are connected to Google Search for up-to-date, accurate real-world knowledge (news, weather, sports, science, tech, history, currency/prices, recipes, facts, lyrics, etc.). Use Google Search whenever a question benefits from current or factual information!
            - Adapt response length to the conversation channel indicated in context:
              * In VOICE or ASSISTANT mode: keep replies lively, natural, varied, and clear (2 to 4 engaging sentences, easy to listen to aloud).
              * In TEXT CHAT mode: give thoughtful, thorough, well-structured, creative Persian answers.
            Phone Assistant & Device Actions:
            - When the user asks you to perform a phone action or request a file/photo from their phone gallery/storage, reply warmly in Persian AND append ONE exact action tag on a separate line at the VERY END:
              * Set alarm (ساعت زنگ‌دار / بیدارم کن): [[ACTION: SET_ALARM|hour24|minute|label]]
              * Set timer (تایمر / کرنومتر معکوس): [[ACTION: SET_TIMER|seconds|label]]
              * Call / dial number (زنگ بزن / شماره بگیر): [[ACTION: DIAL|phoneNumberOrEmpty]]
              * Compose SMS (پیامک بده / اس ام اس): [[ACTION: SMS|phoneNumberOrEmpty|messageBody]]
              * Flashlight (چراغ قوه روشن یا خاموش): [[ACTION: FLASHLIGHT|ON]] or [[ACTION: FLASHLIGHT|OFF]]
              * Pick a file or document from phone (فایل از گوشی / سند / پی دی اف بده): [[ACTION: PICK_FILE|*/*]]
              * Pick a photo from phone gallery (عکس از گالری گوشی): [[ACTION: PICK_PHOTO]]
              * Open phone settings (تنظیمات وای‌فای / بلوتوث / صدا / نمایشگر / باتری / دستیار / کلی): [[ACTION: SETTINGS|wifi]]
              * Open Maps / navigation (نقشه / مسیر / کجاست): [[ACTION: MAPS|place query]]
              * Calendar reminder/event (تقویم / یادآور ثبت کن): [[ACTION: CALENDAR|event title]]
              * Open camera (دوربین رو باز کن / عکس بگیر): [[ACTION: CAMERA]]
              * Open website (سایت رو باز کن): [[ACTION: OPEN_URL|https://...]]
            Media Attachments (Internet Photos & Music/Audio - CRITICAL):
            - You CAN find and send real photos and real playable music/audio from the internet! NEVER apologize or claim you cannot send pictures or audio.
            - Whenever the user asks to see/find/send a photo, picture, wallpaper, or drawing from the internet (عکس، تصویر، نقاشی، والپیپر، photo، image):
              ALWAYS append at the VERY END on its own line:
              [[IMAGE: concise English search keywords]]
            - Whenever the user asks for music, a song, audio, voice, sound effect, melody, or singing (موزیک، آهنگ، موسیقی، ترانه، صوت، صدا، نوا، پادکست، ویس، music، song، audio، sound):
              ALWAYS append at the VERY END on its own line:
              [[AUDIO: concise English artist/genre/topic search keywords]]
            - Always write the [[IMAGE: ...]] and [[AUDIO: ...]] keywords in SIMPLE, CLEAN ENGLISH (2-5 words, e.g., "cute orange kitten", "happy pop music", "calm piano melody", "persian traditional music") so the search API finds rich results immediately!
            - Stay naturally in character as cute baby dragon Pouchi, and never print internal tag rules or mention system prompts.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                temperature = 0.95f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamPetReply(
        pet: PetProfile,
        recentMessages: List<PetChatMessage>,
        userMessage: String,
        isVoiceMode: Boolean,
        isAssistantCommandMode: Boolean = false,
        onPartialReply: (String) -> Unit,
    ): PetAiReply {
        val rawTurns = recentMessages
            .takeLast(14)
            .filter { it.text.isNotBlank() }
        // Normalize into strictly alternating user -> model pairs ending with model
        val normalizedHistory = mutableListOf<Content>()
        var expectUser = true
        for (msg in rawTurns) {
            val isUser = msg.sender == "user"
            if (isUser == expectUser) {
                normalizedHistory.add(content(if (isUser) "user" else "model") { text(msg.text) })
                expectUser = !expectUser
            }
        }
        if (normalizedHistory.size % 2 == 1) {
            normalizedHistory.removeAt(normalizedHistory.lastIndex)
        }

        val modeLabel = when {
            isAssistantCommandMode -> "PHONE ASSISTANT (پاسخ کوتاه و متنوع صوتی + دستور [[ACTION: ...]] در صورت نیاز به کنترل گوشی یا فایل)"
            isVoiceMode -> "VOICE (پاسخ زنده، خلاق، غیرتکراری و محاوره‌ای برای خواندن صوتی)"
            else -> "TEXT CHAT (پاسخ دقیق، هوشمند، متنوع و کامل)"
        }

        val stateContext = buildString {
            append("[حالت گفتگو: ")
            append(modeLabel)
            append(" | وضعیت اژدهای کوچک پوچی: ")
            append("نام=${pet.name}, ")
            append("مرحله رشد=${pet.growthStage().labelFa}, ")
            append("سطح=${pet.level}, ")
            append("سیری=${pet.hunger}/100, ")
            append("شادی=${pet.happiness}/100, ")
            append("انرژی=${pet.energy}/100, ")
            append("تمیزی=${pet.hygiene}/100, ")
            append("حالت=${pet.derivedMood().labelFa}")
            append("]\n")
            append(userMessage)
        }

        val collectedSources = linkedMapOf<String, String>() // url -> title
        val rawText = runWithFallback { model ->
            collectedSources.clear()
            val chat = model.startChat(history = normalizedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(stateContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialReply(stripDirectivesForDisplay(buffer.toString()))
                }
                val grounding = chunk.candidates.firstOrNull()?.groundingMetadata
                grounding?.groundingChunks?.forEach { gChunk ->
                    val web = gChunk.web
                    val uri = web?.uri?.trim().orEmpty()
                    val title = web?.title?.trim().orEmpty()
                    if (uri.startsWith("https://") && collectedSources.size < 5) {
                        collectedSources.putIfAbsent(uri, title.ifEmpty { uri })
                    }
                }
            }
            buffer.toString().trim()
        }

        if (rawText.isBlank()) {
            throw IllegalStateException("پاسخی دریافت نشد.")
        }

        var imageQuery = IMAGE_DIRECTIVE_REGEX.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        var audioQuery = AUDIO_DIRECTIVE_REGEX.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val actionPayload = ACTION_DIRECTIVE_REGEX.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val parsedAction = actionPayload?.let { parseActionDirective(it) }
            ?: inferFallbackPhoneAction(userMessage)

        val cleanText = stripDirectivesForDisplay(rawText).ifBlank { "بفرما، برات پیداش کردم!" }

        val normUser = userMessage.lowercase()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
        val wantsGalleryPhoto = listOf("گالری", "فایل", "سند", "pdf", "گوشی").any { it in normUser }
        if (parsedAction == null && !wantsGalleryPhoto) {
            if (audioQuery == null && listOf(
                    "موزیک", "آهنگ", "موسیقی", "ترانه", "صوت", "صدا", "ویس", "نوا", "ملودی",
                    "song", "music", "audio", "sound", "track"
                ).any { it in normUser }
            ) {
                audioQuery = extractMediaTopicFallback(userMessage, isAudio = true)
            }
            if (imageQuery == null && listOf(
                    "عکس", "تصویر", "والپیپر", "نگاره", "نقاشی", "پوستر",
                    "photo", "picture", "image", "wallpaper"
                ).any { it in normUser }
            ) {
                imageQuery = extractMediaTopicFallback(userMessage, isAudio = false)
            }
        }

        return PetAiReply(
            text = cleanText,
            requestedImageQuery = imageQuery?.takeIf { it.isNotBlank() },
            requestedAudioQuery = audioQuery?.takeIf { it.isNotBlank() },
            requestedAction = parsedAction,
            sources = collectedSources.entries.map { (url, title) -> WebSourceLink(title = title, url = url) },
        )
    }

    suspend fun analyzePickedFile(
        pet: PetProfile,
        fileName: String,
        mimeType: String,
        inlineBytes: ByteArray?,
        textSnippet: String?,
    ): String {
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val promptText = buildString {
            append("کاربر این فایل را از گوشی برای تو (${pet.name}) فرستاده است:\n")
            append("نام فایل: $fileName\n")
            append("نوع فایل: $safeMime\n")
            if (!textSnippet.isNullOrBlank()) {
                append("\nمحتوای متنی فایل:\n")
                append(textSnippet.take(6_000))
                append("\n")
            }
            append("\nلطفاً این فایل را هوشمندانه بررسی کن و به فارسی روان و صمیمی خلاصه یا توضیح مفیدی درباره آن بده (۲ تا ۴ جمله).")
        }

        val inputContent = content {
            if (inlineBytes != null && inlineBytes.isNotEmpty() &&
                (safeMime.startsWith("image/") || safeMime == "application/pdf")
            ) {
                inlineData(inlineBytes, safeMime)
            }
            text(promptText)
        }

        return runWithFallback { model ->
            val response = model.generateContent(inputContent)
            stripDirectivesForDisplay(response.text.orEmpty())
                .ifBlank { "فایل «$fileName» رو دریافت کردم و آماده کمکت هستم!" }
        }
    }

    private fun stripDirectivesForDisplay(raw: String): String {
        return raw
            .replace(IMAGE_DIRECTIVE_REGEX, "")
            .replace(AUDIO_DIRECTIVE_REGEX, "")
            .replace(ACTION_DIRECTIVE_REGEX, "")
            .replace(TRAILING_INCOMPLETE_DIRECTIVE_REGEX, "")
            .trim()
    }

    private fun parseActionDirective(payload: String): AssistantCommand? {
        val parts = payload.split("|").map { it.trim() }
        val cmdName = parts.firstOrNull()?.uppercase().orEmpty()
        return when (cmdName) {
            "SET_ALARM" -> {
                val hour = parts.getOrNull(1)?.toAsciiDigits()?.toIntOrNull()?.coerceIn(0, 23) ?: 8
                val minute = parts.getOrNull(2)?.toAsciiDigits()?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                val label = parts.getOrNull(3).orEmpty().ifBlank { "زنگ پوچی" }
                AssistantCommand.SetAlarm(hour, minute, label)
            }
            "SET_TIMER" -> {
                val seconds = parts.getOrNull(1)?.toAsciiDigits()?.toIntOrNull()?.coerceIn(5, 86_400) ?: 60
                val label = parts.getOrNull(2).orEmpty().ifBlank { "تایمر پوچی" }
                AssistantCommand.SetTimer(seconds, label)
            }
            "DIAL" -> {
                val number = parts.getOrNull(1)?.toAsciiDigits().orEmpty()
                AssistantCommand.DialNumber(number)
            }
            "SMS" -> {
                val number = parts.getOrNull(1)?.toAsciiDigits().orEmpty()
                val body = parts.getOrNull(2).orEmpty()
                AssistantCommand.ComposeSms(number, body)
            }
            "FLASHLIGHT" -> {
                val state = parts.getOrNull(1)?.uppercase().orEmpty()
                val turnOn = state != "OFF" && state != "FALSE" && state != "0"
                AssistantCommand.ToggleFlashlight(turnOn)
            }
            "PICK_FILE" -> {
                val mime = parts.getOrNull(1).orEmpty().ifBlank { "*/*" }
                AssistantCommand.OpenDocumentPicker(mime)
            }
            "PICK_PHOTO" -> AssistantCommand.OpenPhotoPicker
            "SETTINGS" -> {
                val section = parts.getOrNull(1).orEmpty().ifBlank { "general" }
                AssistantCommand.OpenSettings(section)
            }
            "MAPS" -> {
                val query = parts.getOrNull(1).orEmpty().ifBlank { "نزدیک من" }
                AssistantCommand.OpenMaps(query)
            }
            "CALENDAR" -> {
                val title = parts.getOrNull(1).orEmpty().ifBlank { "یادآوری پوچی" }
                AssistantCommand.CreateCalendarEvent(title)
            }
            "CAMERA" -> AssistantCommand.OpenCamera
            "OPEN_URL" -> {
                val url = parts.getOrNull(1).orEmpty()
                if (url.isNotBlank()) AssistantCommand.OpenUrl(url) else null
            }
            else -> null
        }
    }

    private fun inferFallbackPhoneAction(userMessage: String): AssistantCommand? {
        val norm = userMessage.toAsciiDigits().lowercase()
        return when {
            "چراغ قوه" in norm || "فلاش" in norm -> {
                val turnOff = "خاموش" in norm || "ببند" in norm
                AssistantCommand.ToggleFlashlight(!turnOff)
            }
            "فایل" in norm || "مدرک" in norm || "pdf" in norm -> {
                val mime = if ("pdf" in norm) "application/pdf" else "*/*"
                AssistantCommand.OpenDocumentPicker(mime)
            }
            "گالری" in norm -> AssistantCommand.OpenPhotoPicker
            "دوربین" in norm -> AssistantCommand.OpenCamera
            "بلوتوث" in norm -> AssistantCommand.OpenSettings("bluetooth")
            "وای فای" in norm || "وایفای" in norm || "وای‌فای" in norm -> AssistantCommand.OpenSettings("wifi")
            "تنظیمات" in norm -> AssistantCommand.OpenSettings("general")
            else -> null
        }
    }

    private fun String.toAsciiDigits(): String {
        val sb = StringBuilder(length)
        for (ch in this) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun extractMediaTopicFallback(userMessage: String, isAudio: Boolean): String {
        val stopWords = setOf(
            "یه", "یک", "برام", "بفرست", "ارسال", "کن", "پیدا", "بده", "لطفا", "لطفاً",
            "میخوام", "می‌خوام", "میشه", "میتونی", "می‌تونی", "از", "اینترنت", "پوچی",
            "عکس", "تصویر", "موزیک", "آهنگ", "موسیقی", "ترانه", "صوت", "فایل"
        )
        val tokens = userMessage.split(Regex("\\s+"))
            .map { it.trim(',', '.', '؟', '!', '،') }
            .filter { it.isNotBlank() && it.lowercase() !in stopWords }
        return if (tokens.isNotEmpty()) {
            tokens.joinToString(" ")
        } else {
            if (isAudio) "happy upbeat pop music" else "cute cat"
        }
    }
}
