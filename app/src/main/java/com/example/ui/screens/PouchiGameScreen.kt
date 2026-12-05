package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.assistant.AssistantBridge
import com.example.assistant.AssistantPickerRequest
import com.example.audio.AudioPlaybackState
import com.example.model.FoodItem
import com.example.model.MiniGameType
import com.example.model.PetAccessory
import com.example.model.PetChatMessage
import com.example.model.PetOutfit
import com.example.model.PetProfile
import com.example.model.PetReaction
import com.example.model.PetRoom
import com.example.model.PetSkin
import com.example.model.PetUiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.AssistantSettingsSheet
import com.example.ui.components.DedicatedTextChatScreen
import com.example.ui.components.FullScreenRoomModal
import com.example.ui.components.PetCharacterStage
import com.example.ui.components.PetSpeechBubble
import com.example.ui.components.PouchiMainMediaCard
import com.example.ui.components.PouchiUnifiedBottomBar
import com.example.ui.components.PouchiWebImage
import com.example.ui.components.RoomBackdrop
import com.example.ui.components.RoomModalType
import com.example.ui.components.TopPetHud
import com.example.ui.components.rememberPouchiImageLoader
import com.example.ui.games.MiniGameScreenOverlay
import com.example.viewmodel.PetViewModel
import kotlinx.coroutines.launch

@Composable
fun PouchiGameScreen(
    viewModel: PetViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val petState by viewModel.petState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val currentRoom by viewModel.currentRoom.collectAsStateWithLifecycle()
    val isTextChatOpen by viewModel.isTextChatOpen.collectAsStateWithLifecycle()
    val isAssistantSheetOpen by viewModel.isAssistantSheetOpen.collectAsStateWithLifecycle()
    val wakeWord by viewModel.wakeWord.collectAsStateWithLifecycle()
    val voiceStyle by viewModel.voiceStyle.collectAsStateWithLifecycle()
    val isStandbyRunning by viewModel.isStandbyRunning.collectAsStateWithLifecycle()
    val lastHeardPhrase by viewModel.lastHeardPhrase.collectAsStateWithLifecycle()
    val reaction by viewModel.reaction.collectAsStateWithLifecycle()
    val speechBubble by viewModel.speechBubble.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isAiResponding by viewModel.isAiResponding.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val bathFoamLevel by viewModel.bathFoamLevel.collectAsStateWithLifecycle()
    val isShowering by viewModel.isShowering.collectAsStateWithLifecycle()
    val audioPlaybackState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()

    var showRenameDialog by remember { mutableStateOf(false) }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.handlePickedFileUri(context, uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.handlePickedFileUri(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        AssistantBridge.pickerRequests.collect { request ->
            when (request) {
                is AssistantPickerRequest.OpenDocument -> {
                    documentPickerLauncher.launch(arrayOf(request.mimeType.ifBlank { "*/*" }))
                }
                is AssistantPickerRequest.OpenPhotoPicker -> {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            }
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    when (val state = petState) {
        is PetUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.loading_pet),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        is PetUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.widthIn(max = 420.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = {
                            signOutUser(credentialManager, scope)
                        }) {
                            Text(stringResource(R.string.sign_out))
                        }
                    }
                }
            }
        }
        is PetUiState.Success -> {
            val pet = state.data
            var activeMiniGame by remember { mutableStateOf<MiniGameType?>(null) }
            var activeRoomModal by remember { mutableStateOf<RoomModalType?>(null) }

            BackHandler(
                enabled = activeRoomModal == null &&
                    activeMiniGame == null &&
                    !isTextChatOpen &&
                    !isAssistantSheetOpen &&
                    currentRoom != PetRoom.LIVING
            ) {
                viewModel.selectRoom(PetRoom.LIVING)
            }

            PouchiActiveContent(
                pet = pet,
                messages = messages,
                currentRoom = currentRoom,
                isStandbyRunning = isStandbyRunning,
                reaction = reaction,
                speechBubble = speechBubble,
                isAiResponding = isAiResponding,
                isMuted = isMuted,
                bathFoamLevel = bathFoamLevel,
                isShowering = isShowering,
                audioPlaybackState = audioPlaybackState,
                snackbarHostState = snackbarHostState,
                onSelectRoom = { targetRoom ->
                    when (targetRoom) {
                        PetRoom.GAMES -> {
                            viewModel.selectRoom(PetRoom.GAMES)
                            activeRoomModal = RoomModalType.GAMES
                        }
                        PetRoom.SHOP -> {
                            viewModel.selectRoom(PetRoom.SHOP)
                            activeRoomModal = RoomModalType.SHOP
                        }
                        else -> {
                            if (currentRoom == targetRoom) {
                                activeRoomModal = modalForRoom(targetRoom)
                            } else {
                                viewModel.selectRoom(targetRoom)
                            }
                        }
                    }
                },
                onOpenRoomTools = { targetRoom ->
                    activeRoomModal = modalForRoom(targetRoom)
                },
                onOpenTalkModal = { activeRoomModal = RoomModalType.TALK },
                onOpenTextChat = viewModel::openTextChat,
                onOpenAssistant = viewModel::openAssistantSheet,
                onDismissSpeechBubble = viewModel::clearSpeechBubble,
                onPetStroked = { viewModel.onPetStroked() },
                onPetPoked = viewModel::onPetPoked,
                onFlyStarted = viewModel::triggerFlight,
                onSlideTapped = viewModel::onSlideTapped,
                onPoolTapped = viewModel::onPoolTapped,
                onBallFlingToPet = viewModel::onBallPassedToPet,
                onPetBoredPassBall = viewModel::onPetBoredPassBall,
                onHeartTapped = { viewModel.onHeartTapped() },
                onPlayToyReward = { viewModel.onHeartTapped(2L) },
                onToggleAudio = viewModel::toggleAudioPlayback,
                onRenameClick = { showRenameDialog = true },
                onToggleMute = viewModel::toggleMute,
                onSignOut = { signOutUser(credentialManager, scope) },
            )

            // Full-Screen Room Action / Store / Games / Talk Modals
            activeRoomModal?.let { modal ->
                FullScreenRoomModal(
                    modalType = modal,
                    pet = pet,
                    messageCount = messages.size,
                    wakeWord = wakeWord,
                    isStandbyRunning = isStandbyRunning,
                    isAiResponding = isAiResponding,
                    aiError = aiError,
                    bathFoamLevel = bathFoamLevel,
                    isShowering = isShowering,
                    onClose = { activeRoomModal = null },
                    onFeedTap = viewModel::feedPet,
                    onGoToShop = {
                        viewModel.selectRoom(PetRoom.SHOP)
                        activeRoomModal = RoomModalType.SHOP
                    },
                    onSoapTap = { viewModel.scrubSoap() },
                    onShowerTap = viewModel::rinseWithShower,
                    onQuickBath = viewModel::quickBubbleBath,
                    onToggleSleep = viewModel::toggleSleep,
                    onLaunchGame = { game -> activeMiniGame = game },
                    onBuyFood = viewModel::buyFood,
                    onSelectOutfit = viewModel::equipOrBuyOutfit,
                    onSelectSkin = viewModel::equipOrBuySkin,
                    onSelectAccessory = viewModel::equipOrBuyAccessory,
                    onSendVoiceMessage = { text -> viewModel.sendTalkMessage(text, isVoiceMode = true) },
                    onOpenTextChat = viewModel::openTextChat,
                    onOpenAssistant = viewModel::openAssistantSheet,
                    onVoiceListeningChanged = viewModel::onVoiceListeningStateChanged,
                    onDismissAiError = viewModel::clearAiError,
                    onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                )
            }

            // Separate Dedicated Smart Text Chat Room
            if (isTextChatOpen) {
                DedicatedTextChatScreen(
                    pet = pet,
                    messages = messages,
                    streamingReply = streamingReply,
                    isAiResponding = isAiResponding,
                    aiError = aiError,
                    audioPlaybackState = audioPlaybackState,
                    onSendMessage = { text -> viewModel.sendTalkMessage(text, isVoiceMode = false) },
                    onToggleAudio = viewModel::toggleAudioPlayback,
                    onSpeakAloud = viewModel::speakMessageAloud,
                    onDismissAiError = viewModel::clearAiError,
                    onClose = viewModel::closeTextChat,
                )
            }

            if (isAssistantSheetOpen) {
                AssistantSettingsSheet(
                    wakeWord = wakeWord,
                    voiceStyle = voiceStyle,
                    isStandbyRunning = isStandbyRunning,
                    lastHeardPhrase = lastHeardPhrase,
                    onSaveWakeWord = viewModel::setWakeWord,
                    onSelectVoiceStyle = viewModel::setVoiceStyle,
                    onTestVoiceStyle = viewModel::testVoiceStyle,
                    onQuickCommand = viewModel::triggerQuickCommand,
                    onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    onDismiss = viewModel::closeAssistantSheet,
                )
            }

            activeMiniGame?.let { gameType ->
                MiniGameScreenOverlay(
                    gameType = gameType,
                    pet = pet,
                    onExit = { activeMiniGame = null },
                    onGameComplete = { coins, xp ->
                        activeMiniGame = null
                        viewModel.completeMiniGame(coins, xp)
                    },
                )
            }

            if (showRenameDialog) {
                RenamePetDialog(
                    currentName = pet.name,
                    onDismiss = { showRenameDialog = false },
                    onSave = { newName ->
                        showRenameDialog = false
                        viewModel.renamePet(newName)
                    },
                )
            }
        }
    }
}

private fun modalForRoom(room: PetRoom): RoomModalType = when (room) {
    PetRoom.LIVING -> RoomModalType.TALK
    PetRoom.KITCHEN -> RoomModalType.KITCHEN
    PetRoom.BATHROOM -> RoomModalType.BATHROOM
    PetRoom.BEDROOM -> RoomModalType.BEDROOM
    PetRoom.GAMES -> RoomModalType.GAMES
    PetRoom.SHOP -> RoomModalType.SHOP
}

@Composable
private fun PouchiActiveContent(
    pet: PetProfile,
    messages: List<PetChatMessage>,
    currentRoom: PetRoom,
    isStandbyRunning: Boolean,
    reaction: PetReaction,
    speechBubble: String?,
    isAiResponding: Boolean,
    isMuted: Boolean,
    bathFoamLevel: Float,
    isShowering: Boolean,
    audioPlaybackState: AudioPlaybackState,
    snackbarHostState: SnackbarHostState,
    onSelectRoom: (PetRoom) -> Unit,
    onOpenRoomTools: (PetRoom) -> Unit,
    onOpenTalkModal: () -> Unit,
    onOpenTextChat: () -> Unit,
    onOpenAssistant: () -> Unit,
    onDismissSpeechBubble: () -> Unit,
    onPetStroked: () -> Unit,
    onPetPoked: () -> Unit,
    onFlyStarted: () -> Unit,
    onSlideTapped: () -> Unit,
    onPoolTapped: () -> Unit,
    onBallFlingToPet: () -> Unit,
    onPetBoredPassBall: () -> Unit,
    onHeartTapped: () -> Unit,
    onPlayToyReward: () -> Unit,
    onToggleAudio: (String) -> Unit,
    onRenameClick: () -> Unit,
    onToggleMute: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isNightMode = pet.sleeping && (currentRoom == PetRoom.BEDROOM || currentRoom == PetRoom.LIVING)
    val imageLoader = rememberPouchiImageLoader()
    var dismissedMediaKey by remember { mutableStateOf<String?>(null) }
    var zoomedMainImageUrl by remember { mutableStateOf<String?>(null) }

    val latestMediaMsg = remember(messages) {
        messages.lastOrNull {
            it.sender == "pet" && (
                !it.imageUrl.isNullOrBlank() ||
                    !it.audioUrl.isNullOrBlank() ||
                    (it.sourceUrls.isNotEmpty() && it.sourceTitles.isNotEmpty())
                )
        }
    }
    val latestMediaKey = latestMediaMsg?.let { "${it.id}_${it.imageUrl}_${it.audioUrl}" }
    val showInlineMedia = currentRoom == PetRoom.LIVING &&
        latestMediaMsg != null &&
        latestMediaKey != dismissedMediaKey

    Box(modifier = Modifier.fillMaxSize()) {
        RoomBackdrop(
            room = currentRoom,
            isSleeping = pet.sleeping,
            modifier = Modifier.fillMaxSize(),
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                PouchiUnifiedBottomBar(
                    currentRoom = currentRoom,
                    isNightMode = isNightMode,
                    isStandbyRunning = isStandbyRunning,
                    messageCount = messages.size,
                    onSelectRoom = onSelectRoom,
                    onOpenCurrentRoomTools = { onOpenRoomTools(currentRoom) },
                    onOpenTalkModal = onOpenTalkModal,
                    onOpenTextChat = onOpenTextChat,
                    onOpenAssistant = onOpenAssistant,
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopPetHud(
                    pet = pet,
                    isMuted = isMuted,
                    isNightMode = isNightMode,
                    onRenameClick = onRenameClick,
                    onToggleMute = onToggleMute,
                    onSignOutClick = onSignOut,
                )

                Spacer(modifier = Modifier.height(2.dp))

                PetSpeechBubble(
                    text = speechBubble,
                    isThinking = isAiResponding,
                    isNightMode = isNightMode,
                    onDismiss = onDismissSpeechBubble,
                )

                if (showInlineMedia && latestMediaMsg != null) {
                    PouchiMainMediaCard(
                        msg = latestMediaMsg,
                        playbackState = audioPlaybackState,
                        imageLoader = imageLoader,
                        onToggleAudio = { url -> onToggleAudio(url) },
                        onZoomImage = { url -> zoomedMainImageUrl = url },
                        onOpenTextChat = onOpenTextChat,
                        onDismiss = { dismissedMediaKey = latestMediaKey },
                    )
                }

                // Full-screen room stage for Pouchi to walk, jump, and play
                PetCharacterStage(
                    pet = pet,
                    currentRoom = currentRoom,
                    reaction = reaction,
                    onPetStroked = onPetStroked,
                    onPetPoked = onPetPoked,
                    onFlyStarted = onFlyStarted,
                    onSlideTapped = onSlideTapped,
                    onPoolTapped = onPoolTapped,
                    onBallFlingToPet = onBallFlingToPet,
                    onPetBoredPassBall = onPetBoredPassBall,
                    onHeartTapped = onHeartTapped,
                    onPlayToyReward = onPlayToyReward,
                    onRoomPropTapped = onOpenRoomTools,
                    bathFoamLevel = bathFoamLevel,
                    isShowering = isShowering,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }

        // Full-screen photo preview when tapping photo on Pouchi's main screen
        zoomedMainImageUrl?.let { imgUrl ->
            Dialog(
                onDismissRequest = { zoomedMainImageUrl = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.92f))
                        .clickable { zoomedMainImageUrl = null },
                    contentAlignment = Alignment.Center,
                ) {
                    PouchiWebImage(
                        imageUrl = imgUrl,
                        contentDescription = "نمایش کامل تصویر",
                        imageLoader = imageLoader,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 560.dp)
                            .padding(16.dp),
                    )
                    IconButton(
                        onClick = { zoomedMainImageUrl = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "بستن عکس",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenamePetDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var nameInput by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_pet)) },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 30) nameInput = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(nameInput) },
                enabled = nameInput.trim().isNotEmpty(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
