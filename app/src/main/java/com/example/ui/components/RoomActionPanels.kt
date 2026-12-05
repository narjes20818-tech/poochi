package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.FoodItem
import com.example.model.PetAccessory
import com.example.model.PetCatalog
import com.example.model.PetChatMessage
import com.example.model.PetOutfit
import com.example.model.PetProfile
import com.example.model.PetSkin
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EnergyColor
import com.example.ui.theme.HygieneColor
import com.example.ui.theme.NightAccent

@Composable
fun LivingAndTalkPanel(
    messageCount: Int,
    wakeWord: String,
    isStandbyRunning: Boolean,
    isAiResponding: Boolean,
    aiError: String?,
    onSendVoiceOrQuickMessage: (String) -> Unit,
    onOpenTextChat: () -> Unit,
    onOpenAssistant: () -> Unit,
    onVoiceListeningChanged: (Boolean) -> Unit,
    onDismissAiError: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            onVoiceListeningChanged(false)
            speechRecognizer?.destroy()
        }
    }

    fun startVoiceRecognition() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            onNotice(context.getString(R.string.speech_not_available))
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                onVoiceListeningChanged(true)
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                onVoiceListeningChanged(false)
            }
            override fun onError(error: Int) {
                isListening = false
                onVoiceListeningChanged(false)
                onNotice(context.getString(R.string.speech_not_available))
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                onVoiceListeningChanged(false)
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    onSendVoiceOrQuickMessage(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "به فارسی با پوچی حرف بزن!")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListening = false
            onNotice(context.getString(R.string.speech_not_available))
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecognition()
        } else {
            onNotice(context.getString(R.string.mic_permission_needed))
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🐉 دستیار هوشمند پوچی • 🌐 آنلاین",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isStandbyRunning) {
                            "استندبای فعال • بگو «$wakeWord»"
                        } else {
                            "جستجوی زنده اینترنت، ارسال عکس و موزیک و نوازش پوچی"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isStandbyRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onOpenAssistant,
                    shape = RoundedCornerShape(18.dp),
                    color = if (isStandbyRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("open_assistant_studio_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assistant,
                            contentDescription = "تنظیمات دستیار و استندبای",
                            tint = if (isStandbyRunning) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isStandbyRunning) "استندبای فعال" else "دستیار",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isStandbyRunning) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onOpenTextChat,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("open_text_chat_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = "چت متنی جداگانه",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (messageCount > 0) "چت ($messageCount)" else "چت",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (aiError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = aiError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissAiError) {
                            Text("بستن")
                        }
                    }
                }
            }

            // Voice-friendly quick conversation & phone assistant prompts
            val quickPrompts = listOf(
                "چراغ قوه رو روشن کن 🔦",
                "یه فایل از گوشی بهت میدم 📄",
                "ساعت ۷ صبح بیدارم کن ⏰",
                "امروز چه خبرهای جدیدی هست؟",
                "یه آهنگ شاد پخش کن 🎵",
                "هوای امروز چطوره؟",
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { onSendVoiceOrQuickMessage(prompt) },
                        enabled = !isAiResponding,
                        label = {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }

            // Voice Mic + Quick Speak input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledIconButton(
                    onClick = {
                        if (isListening) {
                            speechRecognizer?.stopListening()
                            isListening = false
                            onVoiceListeningChanged(false)
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                startVoiceRecognition()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        contentColor = if (isListening) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("mic_button"),
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.mic_listen),
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (isListening) stringResource(R.string.mic_listen) else "میکروفون بزن یا سریع بپرس…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isAiResponding) {
                                val text = inputText
                                inputText = ""
                                onSendVoiceOrQuickMessage(text)
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("talk_input_field"),
                )

                FilledIconButton(
                    onClick = {
                        val text = inputText
                        inputText = ""
                        onSendVoiceOrQuickMessage(text)
                    },
                    enabled = inputText.isNotBlank() && !isAiResponding,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_talk_button"),
                ) {
                    if (isAiResponding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.send_message),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KitchenPanel(
    pet: PetProfile,
    onFeedTap: (FoodItem) -> Unit,
    onDragFoodStart: (FoodItem, Offset) -> Unit,
    onDragFoodMove: (Offset) -> Unit,
    onDragFoodEnd: (FoodItem) -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pet_hint_feed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenShop) {
                    Text("خرید غذا")
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(PetCatalog.foods, key = { it.id }) { food ->
                    val qty = pet.foodInventory[food.id] ?: 0L
                    var itemOrigin by remember { mutableStateOf(Offset.Zero) }
                    var latestPos by remember { mutableStateOf(Offset.Zero) }

                    Surface(
                        onClick = { onFeedTap(food) },
                        enabled = qty > 0L,
                        shape = RoundedCornerShape(22.dp),
                        color = if (qty > 0L) food.accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .width(92.dp)
                            .onGloballyPositioned { coords ->
                                itemOrigin = coords.positionInRoot()
                            }
                            .pointerInput(food.id, qty) {
                                if (qty <= 0L) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        latestPos = itemOrigin + startOffset
                                        onDragFoodStart(food, latestPos)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        latestPos += dragAmount
                                        onDragFoodMove(latestPos)
                                    },
                                    onDragEnd = { onDragFoodEnd(food) },
                                    onDragCancel = { onDragFoodEnd(food) },
                                )
                            }
                            .testTag("food_card_${food.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text = food.emoji, fontSize = 30.sp)
                            Text(
                                text = food.nameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (qty > 0L) food.accentColor else MaterialTheme.colorScheme.outline,
                            ) {
                                Text(
                                    text = "×$qty",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BathroomPanel(
    pet: PetProfile,
    bathFoamLevel: Float,
    isShowering: Boolean,
    onSoapTap: () -> Unit,
    onShowerTap: () -> Unit,
    onQuickBath: () -> Unit,
    onDragBathToolStart: (String, Offset) -> Unit,
    onDragBathToolMove: (String, Offset) -> Unit,
    onDragBathToolEnd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pet_hint_bath),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "تمیزی: ${pet.hygiene}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = HygieneColor,
                    fontWeight = FontWeight.Bold,
                )
            }

            LinearProgressIndicator(
                progress = { (pet.hygiene / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = HygieneColor,
                trackColor = HygieneColor.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                var soapOrigin by remember { mutableStateOf(Offset.Zero) }
                var soapPos by remember { mutableStateOf(Offset.Zero) }
                Surface(
                    onClick = onSoapTap,
                    enabled = !isShowering,
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFCE4EC),
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { soapOrigin = it.positionInRoot() }
                        .pointerInput(isShowering) {
                            if (isShowering) return@pointerInput
                            detectDragGestures(
                                onDragStart = { start ->
                                    soapPos = soapOrigin + start
                                    onDragBathToolStart("🧼", soapPos)
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    soapPos += drag
                                    onDragBathToolMove("🧼", soapPos)
                                },
                                onDragEnd = { onDragBathToolEnd("🧼") },
                                onDragCancel = { onDragBathToolEnd("🧼") },
                            )
                        }
                        .testTag("bath_soap_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Soap,
                            contentDescription = "صابون",
                            tint = Color(0xFFE91E63),
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (bathFoamLevel > 0.1f) "کف بیشتر 🧼" else "صابون بزن",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF880E4F),
                            maxLines = 1,
                        )
                    }
                }

                var showerOrigin by remember { mutableStateOf(Offset.Zero) }
                var showerPos by remember { mutableStateOf(Offset.Zero) }
                Surface(
                    onClick = onShowerTap,
                    enabled = !isShowering,
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFE0F7FA),
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { showerOrigin = it.positionInRoot() }
                        .pointerInput(isShowering) {
                            if (isShowering) return@pointerInput
                            detectDragGestures(
                                onDragStart = { start ->
                                    showerPos = showerOrigin + start
                                    onDragBathToolStart("🚿", showerPos)
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    showerPos += drag
                                    onDragBathToolMove("🚿", showerPos)
                                },
                                onDragEnd = { onDragBathToolEnd("🚿") },
                                onDragCancel = { onDragBathToolEnd("🚿") },
                            )
                        }
                        .testTag("bath_shower_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shower,
                            contentDescription = "دوش آب",
                            tint = HygieneColor,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (isShowering) "در حال شستشو…" else "دوش آب 🚿",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF006064),
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    onClick = onQuickBath,
                    enabled = !isShowering,
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bath_quick_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bathtub,
                            contentDescription = "وان حباب",
                            tint = Color(0xFF26A69A),
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "حمام کامل 🛁",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004D40),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BedroomPanel(
    pet: PetProfile,
    onToggleSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSleeping = pet.sleeping
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = if (isSleeping) Color(0xFF1F264A) else MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isSleeping) stringResource(R.string.pet_hint_sleep) else "وقتی انرژی پوچی کم شد، چراغ اتاق خواب را خاموش کن تا بخوابد.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSleeping) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onToggleSleep,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSleeping) NightAccent else EnergyColor,
                    contentColor = if (isSleeping) Color(0xFF1F1B00) else Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sleep_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isSleeping) Icons.Rounded.Lightbulb else Icons.Rounded.Bedtime,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSleeping) {
                        "${stringResource(R.string.lamp_on)} • ${stringResource(R.string.wake_up)}"
                    } else {
                        "${stringResource(R.string.lamp_off)} • ${stringResource(R.string.go_to_sleep)}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun ShopPanel(
    pet: PetProfile,
    onBuyFood: (FoodItem) -> Unit,
    onSelectOutfit: (PetOutfit) -> Unit,
    onSelectSkin: (PetSkin) -> Unit,
    onSelectAccessory: (PetAccessory) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("خوراک", "پوشاک", "اکسسوری", "رنگ")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { idx, title ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when (selectedTab) {
                0 -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PetCatalog.foods, key = { it.id }) { food ->
                        val qty = pet.foodInventory[food.id] ?: 0L
                        Surface(
                            onClick = { onBuyFood(food) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.width(104.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(food.emoji, fontSize = 28.sp)
                                Text(food.nameFa, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text("موجودی: $qty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                PriceTag(price = food.priceCoins, owned = false, equipped = false)
                            }
                        }
                    }
                }
                1 -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PetCatalog.outfits, key = { it.id }) { outfit ->
                        val owned = pet.unlockedOutfits.contains(outfit.id)
                        val equipped = pet.outfitId == outfit.id
                        Surface(
                            onClick = { onSelectOutfit(outfit) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (equipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.width(110.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(outfit.emoji, fontSize = 26.sp)
                                Text(outfit.nameFa, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                PriceTag(price = outfit.priceCoins, owned = owned, equipped = equipped)
                            }
                        }
                    }
                }
                2 -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PetCatalog.accessories, key = { it.id }) { acc ->
                        val owned = pet.unlockedAccessories.contains(acc.id)
                        val equipped = pet.accessoryId == acc.id
                        Surface(
                            onClick = { onSelectAccessory(acc) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (equipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.width(110.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(acc.emoji, fontSize = 26.sp)
                                Text(acc.nameFa, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                PriceTag(price = acc.priceCoins, owned = owned, equipped = equipped)
                            }
                        }
                    }
                }
                else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PetCatalog.skins, key = { it.id }) { skin ->
                        val owned = pet.unlockedSkins.contains(skin.id)
                        val equipped = pet.skinId == skin.id
                        Surface(
                            onClick = { onSelectSkin(skin) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (equipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.width(106.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = skin.bodyColor,
                                    modifier = Modifier.size(34.dp),
                                ) {}
                                Text(skin.nameFa, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                PriceTag(price = skin.priceCoins, owned = owned, equipped = equipped)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceTag(price: Long, owned: Boolean, equipped: Boolean) {
    when {
        equipped -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Text("فعال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        owned -> Text("دارایی شما", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(14.dp))
            Text("$price", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}
