package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.assistant.WakeWordAssistantService
import com.example.model.AssistantCommand
import com.example.model.VoiceStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistantSettingsSheet(
    wakeWord: String,
    voiceStyle: VoiceStyle,
    isStandbyRunning: Boolean,
    lastHeardPhrase: String?,
    onSaveWakeWord: (String) -> Unit,
    onSelectVoiceStyle: (VoiceStyle) -> Unit,
    onTestVoiceStyle: (VoiceStyle) -> Unit,
    onQuickCommand: (AssistantCommand) -> Unit,
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var wakeInput by remember(wakeWord) { mutableStateOf(wakeWord) }
    var isRecordingWakeWord by remember { mutableStateOf(false) }

    val wakeSpeechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(wakeSpeechRecognizer) {
        onDispose { wakeSpeechRecognizer?.destroy() }
    }

    fun startRecordWakeWord() {
        val recognizer = wakeSpeechRecognizer
        if (recognizer == null) {
            onNotice("تشخیص گفتار روی این دستگاه فعال نیست؛ عبارت بیدارباش را تایپ کنید.")
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isRecordingWakeWord = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isRecordingWakeWord = false }
            override fun onError(error: Int) {
                isRecordingWakeWord = false
                onNotice("صدایی دریافت نشد، دوباره امتحان کنید.")
            }
            override fun onResults(results: Bundle?) {
                isRecordingWakeWord = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (spoken.isNotEmpty()) {
                    wakeInput = spoken.take(32)
                    onSaveWakeWord(wakeInput)
                    onNotice("صدای بیدارباش روی «$wakeInput» تنظیم شد!")
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isRecordingWakeWord = false
        }
    }

    val standbyPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            WakeWordAssistantService.start(context)
            onNotice("شنود بیدارباش استندبای پوچی فعال شد! 🐾")
        } else {
            onNotice("برای گوش دادن پوچی در حالت استندبای، دسترسی میکروفون لازم است.")
        }
    }

    val recordWakeMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecordWakeWord() else onNotice("دسترسی میکروفون برای ثبت صدای بیدارباش لازم است.")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assistant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Column {
                        Text(
                            text = "دستیار هوشمند گوشی و استندبای",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "صدا بزن، دستور بده، فایل بفرست و پوچی جوابت رو بده!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_assistant_sheet_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن")
                }
            }

            // Standby Wake-Word Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isStandbyRunning) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎧 بیدارباش در حالت استندبای",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isStandbyRunning) {
                                    "فعال • حتی در پس‌زمینه تا صدا بزنی «$wakeWord» جواب میده"
                                } else {
                                    "خاموش • برای صدا زدن پوچی در پس‌زمینه و استندبای روشن کن"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = isStandbyRunning,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val needed = mutableListOf<String>()
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                        needed.add(Manifest.permission.RECORD_AUDIO)
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        needed.add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    if (needed.isEmpty()) {
                                        WakeWordAssistantService.start(context)
                                        onNotice("شنود بیدارباش استندبای فعال شد! 🐾")
                                    } else {
                                        standbyPermissionsLauncher.launch(needed.toTypedArray())
                                    }
                                } else {
                                    WakeWordAssistantService.stop(context)
                                    onNotice("شنود استندبای متوقف شد.")
                                }
                            },
                            modifier = Modifier.testTag("standby_wake_switch"),
                        )
                    }
                    if (!lastHeardPhrase.isNullOrBlank() && isStandbyRunning) {
                        Text(
                            text = "آخرین صدای شنیده‌شده: «$lastHeardPhrase»",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Custom Wake Word Phrase
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "🗣️ کلمه یا صدای بیدارباش اختصاصی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = wakeInput,
                            onValueChange = { if (it.length <= 32) wakeInput = it },
                            singleLine = true,
                            label = { Text("نام یا عبارت صدا زدن") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wake_word_input"),
                        )
                        FilledTonalButton(
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    startRecordWakeWord()
                                } else {
                                    recordWakeMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("record_wake_word_button"),
                        ) {
                            Icon(
                                imageVector = if (isRecordingWakeWord) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = "ضبط صدای بیدارباش",
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isRecordingWakeWord) "بگو…" else "بگو")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("پوچی", "های پوچی", "بیدار شو پوچی", "سلام رفیق").forEach { preset ->
                            AssistChip(
                                onClick = {
                                    wakeInput = preset
                                    onSaveWakeWord(preset)
                                },
                                label = { Text(preset) },
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveWakeWord(wakeInput)
                            onNotice("صدای بیدارباش روی «${wakeInput.trim().ifEmpty { "پوچی" }}» ذخیره شد!")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_wake_word_button"),
                    ) {
                        Text("ذخیره کلمه بیدارباش", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Voice Profile Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🔊 انتخاب صدای اختصاصی پوچی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                VoiceStyle.entries.forEach { style ->
                    val selected = style == voiceStyle
                    Surface(
                        onClick = { onSelectVoiceStyle(style) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_style_${style.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(style.emoji, fontSize = 22.sp)
                                Column {
                                    Text(
                                        text = style.labelFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (selected) "صدای فعال فعلی" else "برای انتخاب لمس کن",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    onSelectVoiceStyle(style)
                                    onTestVoiceStyle(style)
                                },
                                modifier = Modifier.testTag("test_voice_${style.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "تست صدا",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تست صدا")
                            }
                        }
                    }
                }
            }

            // System Default Assistant Button
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        try {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                            onNotice("امکان باز کردن تنظیمات دستیار روی این دستگاه وجود نداشت.")
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("set_default_assistant_button"),
            ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("تنظیم پوچی به عنوان دستیار پیش‌فرض گوشی", fontWeight = FontWeight.SemiBold)
            }

            // Quick Phone Commands & File Requests
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "⚡ دستورات سریع گوشی و درخواست فایل",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = {
                            onDismiss()
                            onQuickCommand(AssistantCommand.OpenDocumentPicker("*/*"))
                        },
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("ارسال فایل به پوچی") },
                        modifier = Modifier.testTag("quick_pick_file_chip"),
                    )
                    AssistChip(
                        onClick = {
                            onDismiss()
                            onQuickCommand(AssistantCommand.OpenPhotoPicker)
                        },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("عکس از گالری") },
                        modifier = Modifier.testTag("quick_pick_photo_chip"),
                    )
                    AssistChip(
                        onClick = { onQuickCommand(AssistantCommand.ToggleFlashlight(true)) },
                        leadingIcon = { Icon(Icons.Rounded.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("روشن کردن چراغ قوه") },
                        modifier = Modifier.testTag("quick_flashlight_chip"),
                    )
                    AssistChip(
                        onClick = { onQuickCommand(AssistantCommand.SetAlarm(7, 30, "بیدار شو با پوچی")) },
                        leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("تنظیم زنگ ۷:۳۰") },
                    )
                    AssistChip(
                        onClick = { onQuickCommand(AssistantCommand.OpenSettings("wifi")) },
                        leadingIcon = { Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("تنظیمات وای‌فای") },
                    )
                    AssistChip(
                        onClick = { onQuickCommand(AssistantCommand.OpenMaps("کافه نزدیک")) },
                        leadingIcon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("نقشه نزدیک") },
                    )
                    AssistChip(
                        onClick = { onQuickCommand(AssistantCommand.OpenSettings("general")) },
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("تنظیمات گوشی") },
                    )
                }
            }
        }
    }
}
