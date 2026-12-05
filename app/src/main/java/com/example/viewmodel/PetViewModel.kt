package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PetAiService
import com.example.ai.PetMediaSearchService
import com.example.assistant.AssistantBridge
import com.example.assistant.AssistantPreferences
import com.example.assistant.PhoneActionExecutor
import com.example.audio.AudioPlaybackState
import com.example.audio.PetMusicPlayer
import com.example.audio.PetSoundEngine
import com.example.audio.PetVoiceSpeaker
import com.example.data.PetRepository
import com.example.model.AssistantCommand
import com.example.model.FoodItem
import com.example.model.PetAccessory
import com.example.model.PetChatMessage
import com.example.model.PetDialoguePool
import com.example.model.PetOutfit
import com.example.model.PetProfile
import com.example.model.PetReaction
import com.example.model.PetRoom
import com.example.model.PetSkin
import com.example.model.PetUiState
import com.example.model.VoiceStyle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "PetViewModel"
private const val TICK_INTERVAL_MS = 18_000L

class PetViewModel(
    private val repository: PetRepository,
    private val aiService: PetAiService,
    private val soundEngine: PetSoundEngine,
    private val currentUserId: String,
    private val voiceSpeaker: PetVoiceSpeaker? = null,
    private val mediaSearchService: PetMediaSearchService = PetMediaSearchService(),
    private val musicPlayer: PetMusicPlayer = PetMusicPlayer(),
    private val assistantPrefs: AssistantPreferences? = null,
    private val actionExecutor: PhoneActionExecutor? = null,
) : ViewModel() {

    private val _currentRoom = MutableStateFlow(PetRoom.LIVING)
    val currentRoom: StateFlow<PetRoom> = _currentRoom.asStateFlow()

    private val _isTextChatOpen = MutableStateFlow(false)
    val isTextChatOpen: StateFlow<Boolean> = _isTextChatOpen.asStateFlow()

    private val _isAssistantSheetOpen = MutableStateFlow(false)
    val isAssistantSheetOpen: StateFlow<Boolean> = _isAssistantSheetOpen.asStateFlow()

    private val _wakeWord = MutableStateFlow(assistantPrefs?.getWakeWord() ?: "پوچی")
    val wakeWord: StateFlow<String> = _wakeWord.asStateFlow()

    private val _voiceStyle = MutableStateFlow(assistantPrefs?.getVoiceStyle() ?: VoiceStyle.PLAYFUL)
    val voiceStyle: StateFlow<VoiceStyle> = _voiceStyle.asStateFlow()

    val isStandbyRunning: StateFlow<Boolean> = AssistantBridge.isStandbyRunning
    val lastHeardPhrase: StateFlow<String?> = AssistantBridge.lastHeardPhrase

    private val _reaction = MutableStateFlow<PetReaction>(PetReaction.Idle)
    val reaction: StateFlow<PetReaction> = _reaction.asStateFlow()

    private val _speechBubble = MutableStateFlow<String?>(null)
    val speechBubble: StateFlow<String?> = _speechBubble.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isAiResponding = MutableStateFlow(false)
    val isAiResponding: StateFlow<Boolean> = _isAiResponding.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _bathFoamLevel = MutableStateFlow(0f)
    val bathFoamLevel: StateFlow<Float> = _bathFoamLevel.asStateFlow()

    private val _isShowering = MutableStateFlow(false)
    val isShowering: StateFlow<Boolean> = _isShowering.asStateFlow()

    val audioPlaybackState: StateFlow<AudioPlaybackState> = musicPlayer.state

    private var pendingHeartCoins = 0L
    private var heartFlushJob: Job? = null
    private var lastPurrSoundMs = 0L

    val petState: StateFlow<PetUiState<PetProfile>> = repository.observePet(currentUserId)
        .map<PetProfile?, PetUiState<PetProfile>> { pet ->
            if (pet == null) PetUiState.Loading else PetUiState.Success(pet)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing pet", root)
            emit(PetUiState.Error(root.localizedMessage ?: "خطا در دریافت اطلاعات پوچی"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PetUiState.Loading,
        )

    val messages: StateFlow<List<PetChatMessage>> = repository.observeMessages(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing chat messages", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            val initResult = repository.ensurePetExists(currentUserId)
            initResult.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "خطا در آماده‌سازی پوچی"
            }
        }

        // Celebrate level-up & physical growth transitions
        viewModelScope.launch {
            var prevLevel: Long? = null
            petState.collect { state ->
                val pet = (state as? PetUiState.Success)?.data ?: return@collect
                val old = prevLevel
                if (old != null && pet.level > old) {
                    soundEngine.playWakeChime()
                    _reaction.value = PetReaction.GrowingUp
                    _statusMessage.value = "${pet.name} به سطح ${pet.level} (${pet.growthStage().labelFa}) رشد کرد!"
                    launch {
                        delay(1_800L)
                        if (_reaction.value is PetReaction.GrowingUp) {
                            _reaction.value = if (pet.sleeping) PetReaction.Sleeping else PetReaction.Idle
                        }
                    }
                }
                prevLevel = pet.level
            }
        }

        // Gentle life cycle tick for hunger/energy/sleep restoration
        viewModelScope.launch {
            while (true) {
                delay(TICK_INTERVAL_MS)
                val pet = (petState.value as? PetUiState.Success)?.data ?: continue
                repository.applyTimeTick(pet)
            }
        }

        // Reflect standby wake-word listening & assistant launch state in live UI
        viewModelScope.launch {
            AssistantBridge.isCommandListening.collect { listening ->
                if (listening && !_isAiResponding.value) {
                    _reaction.value = PetReaction.Listening
                    _speechBubble.value = "جانم! گوش می‌کنم… 👂"
                } else if (!listening && _reaction.value is PetReaction.Listening) {
                    val pet = (petState.value as? PetUiState.Success)?.data
                    _reaction.value = if (pet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
                }
            }
        }

        viewModelScope.launch {
            AssistantBridge.wakeEvents.collect { event ->
                _speechBubble.value = event.replyText
                _reaction.value = PetReaction.Talking
                if (!event.executedFeedback.isNullOrBlank()) {
                    _statusMessage.value = event.executedFeedback
                }
                val pet = (petState.value as? PetUiState.Success)?.data
                if (pet != null) {
                    repository.saveChatMessage(currentUserId, sender = "user", text = event.userCommand)
                    repository.saveChatMessage(
                        userId = currentUserId,
                        sender = "pet",
                        text = event.replyText,
                        mood = pet.derivedMood().name.lowercase(),
                    )
                }
                delay(1_100L)
                if (_reaction.value is PetReaction.Talking) {
                    _reaction.value = if (pet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
                }
            }
        }

        viewModelScope.launch {
            AssistantBridge.assistLaunchCounter
                .drop(1)
                .collect {
                    _currentRoom.value = PetRoom.LIVING
                    _isTextChatOpen.value = false
                    _reaction.value = PetReaction.Listening
                    _speechBubble.value = "سلام! دستیار صوتی پوچی آماده دستوره 🐾"
                    soundEngine.playWakeChime()
                }
        }
    }

    fun selectRoom(room: PetRoom) {
        _currentRoom.value = room
    }

    fun openTextChat() {
        _isTextChatOpen.value = true
    }

    fun closeTextChat() {
        _isTextChatOpen.value = false
    }

    fun openAssistantSheet() {
        _isAssistantSheetOpen.value = true
    }

    fun closeAssistantSheet() {
        _isAssistantSheetOpen.value = false
    }

    fun setWakeWord(phrase: String) {
        val clean = phrase.trim().take(32).ifEmpty { "پوچی" }
        _wakeWord.value = clean
        assistantPrefs?.setWakeWord(clean)
    }

    fun setVoiceStyle(style: VoiceStyle) {
        _voiceStyle.value = style
        assistantPrefs?.setVoiceStyle(style)
    }

    fun testVoiceStyle(style: VoiceStyle) {
        musicPlayer.stop()
        voiceSpeaker?.speakPersian(
            text = "سلام! من پوچی هستم، دستیار زنده و باهوش گوشی تو! این صدای ${style.labelFa} منه.",
            voiceStyle = style,
        )
    }

    fun onVoiceListeningStateChanged(listening: Boolean) {
        if (listening) {
            _reaction.value = PetReaction.Listening
            _speechBubble.value = "دارم با دقت بهت گوش میدم… 👂"
        } else if (_reaction.value is PetReaction.Listening) {
            val pet = (petState.value as? PetUiState.Success)?.data
            _reaction.value = if (pet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
        }
    }

    fun triggerQuickCommand(command: AssistantCommand) {
        val res = actionExecutor?.execute(command, fromBackgroundService = false)
        if (res != null) {
            _statusMessage.value = res.feedbackFa
            _speechBubble.value = res.feedbackFa
            if (!_isMuted.value) {
                voiceSpeaker?.speakPersian(res.feedbackFa, voiceStyle = _voiceStyle.value)
            }
        }
    }

    private val laughPhrases = listOf(
        "هاهاها قلقلکم اومد! دستت درد نکنه! 😄❤️",
        "وای چقدر کیف میده! بازم نوازشم کن! 🥰✨",
        "هاهاها وای مردم از خنده! قلقلکی شدم! 😆🎉",
        "عاشقتم! دستات خیلی مهربونه! 💕🐉",
    )

    private val pokePhrases = listOf(
        "آخ! نزن دردم اومد! 😾😢",
        "چرا می‌زنی؟ مگه من چیکار کردم؟ 🥺💔",
        "نزن لطفا! با من مهربون باش! 😭",
        "آیییی! دردم گرفت! قهر می‌کنما! 😿",
    )

    fun onPetPoked() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playOwSound()
        _reaction.value = PetReaction.AngryCrying
        val phrase = pokePhrases.random()
        _speechBubble.value = phrase
        _statusMessage.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
        viewModelScope.launch {
            delay(1_900L)
            if (_reaction.value is PetReaction.AngryCrying) {
                val latest = (petState.value as? PetUiState.Success)?.data
                _reaction.value = if (latest?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
            }
        }
    }

    fun onPetStroked(coinsFromRub: Long = 3L) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        _reaction.value = PetReaction.HappyPetting
        pendingHeartCoins += coinsFromRub.coerceAtLeast(1L)

        val now = System.currentTimeMillis()
        if (now - lastPurrSoundMs >= 900L) {
            lastPurrSoundMs = now
            soundEngine.playHappyPurr()
            if (kotlin.random.Random.nextFloat() < 0.35f && !_isAiResponding.value) {
                val phrase = laughPhrases.random()
                _speechBubble.value = phrase
                if (!_isMuted.value) {
                    voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
                }
            }
        }
        scheduleHeartCoinsFlush()
    }

    fun triggerFlight() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playWhooshFlight()
        _reaction.value = PetReaction.Flying
        val phrase = "وووووی! من دارم پرواز می‌کنم! چقدر بال‌هام قوی شده! 🚀✨"
        _speechBubble.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
        viewModelScope.launch {
            delay(3_000L)
            if (_reaction.value is PetReaction.Flying) {
                val latest = (petState.value as? PetUiState.Success)?.data
                _reaction.value = if (latest?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
            }
        }
    }

    fun onSlideTapped() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playSlideWhoosh()
        _reaction.value = PetReaction.Sliding
        val phrase = "وووووی سرسره خیلی کیف داد! بازم بریم! 🛝✨"
        _speechBubble.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
        viewModelScope.launch {
            repository.petPouchi(pet, coinReward = 4L, happinessGain = 12L, xpGain = 10L)
            delay(2_400L)
            if (_reaction.value is PetReaction.Sliding) {
                val latest = (petState.value as? PetUiState.Success)?.data
                _reaction.value = if (latest?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
            }
        }
    }

    fun onPoolTapped() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playSplashWater()
        _reaction.value = PetReaction.Swimming
        val phrase = "آخیش! آب‌تنی توی استخر چقدر حال میده! 🏊‍♂️💦"
        _speechBubble.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
        viewModelScope.launch {
            repository.bathPouchi(pet, hygieneGain = 25L, coinsReward = 4L, xpGain = 10L)
            delay(2_800L)
            if (_reaction.value is PetReaction.Swimming) {
                val latest = (petState.value as? PetUiState.Success)?.data
                _reaction.value = if (latest?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
            }
        }
    }

    fun onBallPassedToPet() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playBounceBall()
        val phrase = "عجب پرتابی! حالا نوبت منه! بگیرش! ⚽🎉"
        _speechBubble.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
        viewModelScope.launch {
            repository.rewardMiniGame(pet, coinsEarned = 2L, xpEarned = 5L)
        }
    }

    fun onPetBoredPassBall() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playBounceBall()
        val phrase = "حوصلم سر رفته، بیا با هم توپ‌بازی کنیم! ⚽😃"
        _speechBubble.value = phrase
        if (!_isMuted.value) {
            voiceSpeaker?.speakPersian(phrase, voiceStyle = _voiceStyle.value)
        }
    }

    fun onHeartTapped(bonusCoins: Long = 2L) {
        if ((petState.value as? PetUiState.Success)?.data == null) return
        soundEngine.playCoinDing()
        pendingHeartCoins += bonusCoins.coerceAtLeast(1L)
        scheduleHeartCoinsFlush()
    }

    private fun scheduleHeartCoinsFlush() {
        heartFlushJob?.cancel()
        heartFlushJob = viewModelScope.launch {
            delay(500L)
            val coinsToAward = pendingHeartCoins
            if (coinsToAward > 0L) {
                pendingHeartCoins = 0L
                val latestPet = (petState.value as? PetUiState.Success)?.data ?: return@launch
                soundEngine.playCoinDing()
                val res = repository.petPouchi(
                    pet = latestPet,
                    coinReward = coinsToAward.coerceAtMost(80L),
                    happinessGain = 6L,
                    xpGain = 12L,
                )
                res.onFailure { _statusMessage.value = it.localizedMessage }
            }
            delay(850L)
            if (_reaction.value is PetReaction.HappyPetting) {
                val latestPet = (petState.value as? PetUiState.Success)?.data
                _reaction.value = if (latestPet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
            }
        }
    }

    fun scrubSoap(amount: Float = 0.24f) {
        if ((petState.value as? PetUiState.Success)?.data == null) return
        _bathFoamLevel.value = (_bathFoamLevel.value + amount).coerceIn(0f, 1f)
        _reaction.value = PetReaction.Soaping
        soundEngine.playBubblePop()
    }

    fun rinseWithShower() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        if (_isShowering.value) return
        val hadFoam = _bathFoamLevel.value > 0.12f
        _isShowering.value = true
        _reaction.value = PetReaction.Showering
        soundEngine.playSplashWater()

        viewModelScope.launch {
            repeat(4) {
                delay(180L)
                _bathFoamLevel.value = (_bathFoamLevel.value - 0.28f).coerceAtLeast(0f)
            }
            _bathFoamLevel.value = 0f
            val hygieneGain = if (hadFoam) 100L else 45L
            val coinsReward = if (hadFoam) 14L else 8L
            val xpGain = if (hadFoam) 26L else 14L
            repository.bathPouchi(pet, hygieneGain = hygieneGain, coinsReward = coinsReward, xpGain = xpGain)
                .onSuccess {
                    soundEngine.playCoinDing()
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
            _isShowering.value = false
            _reaction.value = PetReaction.HappyPetting
            delay(1_100L)
            if (_reaction.value is PetReaction.HappyPetting) {
                _reaction.value = PetReaction.Idle
            }
        }
    }

    fun quickBubbleBath() {
        if (_isShowering.value) return
        viewModelScope.launch {
            scrubSoap(0.85f)
            delay(450L)
            rinseWithShower()
        }
    }

    fun onFoodDraggedNearPet(emoji: String) {
        _reaction.value = PetReaction.AnticipatingFood(emoji)
    }

    fun onFoodDragEnded() {
        if (_reaction.value is PetReaction.AnticipatingFood) {
            val pet = (petState.value as? PetUiState.Success)?.data
            _reaction.value = if (pet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
        }
    }

    fun feedPet(food: FoodItem) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        val qty = pet.foodInventory[food.id] ?: 0L
        if (qty <= 0L) {
            _statusMessage.value = "${food.nameFa} تمام شده! از فروشگاه بخر."
            return
        }
        soundEngine.playEatChomp()
        _reaction.value = PetReaction.Eating(food.emoji)
        viewModelScope.launch {
            val res = repository.feedPet(pet, food)
            res.onFailure { _statusMessage.value = it.localizedMessage }
            delay(1_300L)
            if (_reaction.value is PetReaction.Eating) {
                _reaction.value = PetReaction.Idle
            }
        }
    }

    fun toggleSleep() {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        val targetSleep = !pet.sleeping
        if (targetSleep) {
            soundEngine.playSleepLullaby()
            _reaction.value = PetReaction.Sleeping
        } else {
            soundEngine.playWakeChime()
            _reaction.value = PetReaction.Idle
        }
        viewModelScope.launch {
            val res = repository.toggleSleep(pet, targetSleep)
            res.onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun sendTalkMessage(rawText: String, isVoiceMode: Boolean = true) {
        val userText = rawText.trim()
        if (userText.isEmpty() || _isAiResponding.value) return
        val pet = (petState.value as? PetUiState.Success)?.data ?: return

        _aiError.value = null
        _isAiResponding.value = true
        _reaction.value = PetReaction.Talking
        _streamingReply.value = ""
        _speechBubble.value = "دارم فکر می‌کنم…"

        viewModelScope.launch {
            repository.saveChatMessage(currentUserId, sender = "user", text = userText)
                .onFailure { err -> Log.w(TAG, "Failed to persist user message", err) }

            try {
                val aiReply = aiService.streamPetReply(
                    pet = pet,
                    recentMessages = messages.value,
                    userMessage = userText,
                    isVoiceMode = isVoiceMode,
                    onPartialReply = { partial ->
                        _streamingReply.value = partial
                        if (partial.isNotBlank()) {
                            _speechBubble.value = partial
                        }
                    }
                )

                val imageDeferred = async {
                    aiReply.requestedImageQuery?.let { query ->
                        mediaSearchService.searchImage(query)
                    }
                }
                val audioDeferred = async {
                    aiReply.requestedAudioQuery?.let { query ->
                        mediaSearchService.searchAudioOrMusic(query)
                    }
                }
                val imageResult = imageDeferred.await()
                val audioResult = audioDeferred.await()

                val execResult = aiReply.requestedAction?.let { cmd ->
                    actionExecutor?.execute(cmd, fromBackgroundService = false)
                }

                _streamingReply.value = null
                _speechBubble.value = aiReply.text
                soundEngine.playHappyPurr()

                if (execResult != null) {
                    _statusMessage.value = execResult.feedbackFa
                } else if (aiReply.requestedImageQuery != null && imageResult == null) {
                    _statusMessage.value = "الان عکس اینترنتی پیدا نشد؛ اتصال اینترنت رو چک کن و دوباره بگو!"
                } else if (aiReply.requestedAudioQuery != null && audioResult == null) {
                    _statusMessage.value = "الان فایل صوتی اینترنتی پیدا نشد؛ دوباره تلاش کن!"
                }

                if (audioResult != null && isVoiceMode) {
                    musicPlayer.togglePlay(audioResult.audioUrl)
                } else if (isVoiceMode) {
                    val spoken = if (execResult != null && !execResult.executed) {
                        "${aiReply.text} ${execResult.feedbackFa}"
                    } else {
                        aiReply.text
                    }
                    voiceSpeaker?.speakPersian(spoken, voiceStyle = _voiceStyle.value)
                }

                repository.saveChatMessage(
                    userId = currentUserId,
                    sender = "pet",
                    text = aiReply.text,
                    mood = pet.derivedMood().name.lowercase(),
                    imageUrl = imageResult?.imageUrl,
                    audioUrl = audioResult?.audioUrl,
                    audioTitle = audioResult?.title,
                    audioArtist = audioResult?.artist,
                    audioArtworkUrl = audioResult?.artworkUrl,
                    sourceTitles = aiReply.sources.map { it.title },
                    sourceUrls = aiReply.sources.map { it.url },
                )
                repository.rewardTalkTurn(pet)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiError.value = "پوچی الان کمی دیر جواب داد. دوباره امتحان کن!"
                _speechBubble.value = "اوه! صدام نرسید، دوباره بگو!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                val friendly = e.localizedMessage ?: "ارتباط با پوچی برقرار نشد."
                _aiError.value = friendly
                _speechBubble.value = "الان نتونستم جواب بدم، دوباره تلاش کن!"
            } finally {
                _streamingReply.value = null
                _isAiResponding.value = false
                delay(900L)
                if (_reaction.value is PetReaction.Talking) {
                    val latestPet = (petState.value as? PetUiState.Success)?.data
                    _reaction.value = if (latestPet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
                }
            }
        }
    }

    fun handlePickedFileUri(context: Context, uri: Uri) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        if (_isAiResponding.value) return

        _isAiResponding.value = true
        _reaction.value = PetReaction.Talking
        _speechBubble.value = "دارم فایل رو با دقت بررسی می‌کنم… 📄"

        viewModelScope.launch {
            try {
                val (fileName, mimeType, bytes, textSnippet) = withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val detectedMime = resolver.getType(uri) ?: "application/octet-stream"
                    var displayName = uri.lastPathSegment ?: "فایل انتخابی"
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                displayName = cursor.getString(idx) ?: displayName
                            }
                        }
                    }

                    val rawBytes = resolver.openInputStream(uri)?.use { input ->
                        val maxBytes = 2 * 1024 * 1024
                        val buffer = ByteArray(maxBytes)
                        var total = 0
                        while (total < maxBytes) {
                            val read = input.read(buffer, total, maxBytes - total)
                            if (read <= 0) break
                            total += read
                        }
                        buffer.copyOf(total)
                    }

                    val snippet = if (rawBytes != null &&
                        (detectedMime.startsWith("text/") ||
                            detectedMime == "application/json" ||
                            detectedMime == "application/xml")
                    ) {
                        rawBytes.toString(Charsets.UTF_8).take(6_000)
                    } else {
                        null
                    }

                    val inlineBytes = if (rawBytes != null &&
                        (detectedMime.startsWith("image/") || detectedMime == "application/pdf")
                    ) {
                        rawBytes
                    } else {
                        null
                    }

                    FileReadPayload(displayName, detectedMime, inlineBytes, snippet)
                }

                repository.saveChatMessage(
                    userId = currentUserId,
                    sender = "user",
                    text = "📄 فایل ارسال‌شده از گوشی: $fileName",
                )

                val analysis = aiService.analyzePickedFile(
                    pet = pet,
                    fileName = fileName,
                    mimeType = mimeType,
                    inlineBytes = bytes,
                    textSnippet = textSnippet,
                )

                _speechBubble.value = analysis
                _statusMessage.value = "فایل «$fileName» بررسی شد!"
                soundEngine.playHappyPurr()
                voiceSpeaker?.speakPersian(analysis, voiceStyle = _voiceStyle.value)

                repository.saveChatMessage(
                    userId = currentUserId,
                    sender = "pet",
                    text = analysis,
                    mood = pet.derivedMood().name.lowercase(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed analyzing picked file", e)
                _statusMessage.value = "نتونستم فایل رو بخونم، دوباره امتحان کن."
                _speechBubble.value = "متأسفانه نتونستم محتوای این فایل رو بخونم!"
            } finally {
                _isAiResponding.value = false
                delay(900L)
                if (_reaction.value is PetReaction.Talking) {
                    val latestPet = (petState.value as? PetUiState.Success)?.data
                    _reaction.value = if (latestPet?.sleeping == true) PetReaction.Sleeping else PetReaction.Idle
                }
            }
        }
    }

    private data class FileReadPayload(
        val fileName: String,
        val mimeType: String,
        val inlineBytes: ByteArray?,
        val textSnippet: String?,
    )

    fun toggleAudioPlayback(url: String) {
        voiceSpeaker?.stop()
        musicPlayer.togglePlay(url)
    }

    fun speakMessageAloud(text: String) {
        musicPlayer.stop()
        voiceSpeaker?.speakPersian(text, voiceStyle = _voiceStyle.value)
    }

    fun buyFood(food: FoodItem) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        if (pet.coins < food.priceCoins) {
            _statusMessage.value = "سکه کافی نداری! با نوازش و گفتگو سکه جمع کن."
            return
        }
        soundEngine.playCoinDing()
        viewModelScope.launch {
            repository.buyFood(pet, food)
                .onSuccess { _statusMessage.value = "یک ${food.nameFa} خریدی!" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun equipOrBuySkin(skin: PetSkin) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        val owned = pet.unlockedSkins.contains(skin.id)
        if (!owned && pet.coins < skin.priceCoins) {
            _statusMessage.value = "برای خرید رنگ ${skin.nameFa} به ${skin.priceCoins} سکه نیاز داری."
            return
        }
        soundEngine.playCoinDing()
        viewModelScope.launch {
            repository.equipOrBuySkin(pet, skin)
                .onSuccess {
                    _statusMessage.value = if (owned) "رنگ ${skin.nameFa} انتخاب شد!" else "رنگ ${skin.nameFa} خریداری و پوشیده شد!"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun equipOrBuyAccessory(accessory: PetAccessory) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        val owned = pet.unlockedAccessories.contains(accessory.id)
        if (!owned && pet.coins < accessory.priceCoins) {
            _statusMessage.value = "برای خرید ${accessory.nameFa} به ${accessory.priceCoins} سکه نیاز داری."
            return
        }
        soundEngine.playCoinDing()
        viewModelScope.launch {
            repository.equipOrBuyAccessory(pet, accessory)
                .onSuccess {
                    _statusMessage.value = if (owned) "${accessory.nameFa} انتخاب شد!" else "${accessory.nameFa} خریداری شد!"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun equipOrBuyOutfit(outfit: PetOutfit) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        val owned = pet.unlockedOutfits.contains(outfit.id)
        if (!owned && pet.coins < outfit.priceCoins) {
            _statusMessage.value = "برای خرید ${outfit.nameFa} به ${outfit.priceCoins} سکه نیاز داری."
            return
        }
        soundEngine.playCoinDing()
        viewModelScope.launch {
            repository.equipOrBuyOutfit(pet, outfit)
                .onSuccess {
                    _statusMessage.value = if (owned) "${outfit.nameFa} پوشیده شد!" else "${outfit.nameFa} خریداری و پوشیده شد!"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun completeMiniGame(coinsEarned: Long, xpEarned: Long) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        soundEngine.playCoinDing()
        _reaction.value = PetReaction.HappyPetting
        viewModelScope.launch {
            repository.rewardMiniGame(pet, coinsEarned = coinsEarned, xpEarned = xpEarned)
                .onSuccess {
                    _statusMessage.value = "+$coinsEarned سکه و +$xpEarned رشد دریافت شد!"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
            delay(1_200L)
            if (_reaction.value is PetReaction.HappyPetting) {
                _reaction.value = PetReaction.Idle
            }
        }
    }

    fun renamePet(newName: String) {
        val pet = (petState.value as? PetUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.renamePet(pet, newName)
                .onSuccess { _statusMessage.value = "نام پوچی به «${newName.trim()}» تغییر کرد!" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        soundEngine.isMuted = next
        voiceSpeaker?.isMuted = next
        musicPlayer.isMuted = next
        if (next) voiceSpeaker?.stop()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearSpeechBubble() {
        _speechBubble.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceSpeaker?.shutdown()
        musicPlayer.shutdown()
    }
}
