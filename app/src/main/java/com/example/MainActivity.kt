package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.PetAiService
import com.example.assistant.AssistantBridge
import com.example.assistant.AssistantPickerRequest
import com.example.assistant.AssistantPreferences
import com.example.assistant.EXTRA_ASSISTANT_MIME
import com.example.assistant.EXTRA_ASSISTANT_PICKER
import com.example.assistant.PhoneActionExecutor
import com.example.assistant.WakeWordAssistantService
import com.example.audio.PetMusicPlayer
import com.example.audio.PetSoundEngine
import com.example.audio.PetVoiceSpeaker
import com.example.data.PetRepository
import com.example.firebase.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.PouchiGameScreen
import com.example.ui.theme.PouchiTheme
import com.example.viewmodel.PetViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        handleIncomingAssistantIntent(intent)

        // Resume standby wake-word service if user enabled it previously and permission is granted
        val prefs = AssistantPreferences(this)
        if (prefs.isStandbyEnabled() &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            WakeWordAssistantService.start(this)
        }

        enableEdgeToEdge()
        setContent {
            PouchiTheme {
                AppContent()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAssistantIntent(intent)
    }

    private fun handleIncomingAssistantIntent(incoming: Intent?) {
        if (incoming == null) return
        val action = incoming.action
        if (action == Intent.ACTION_ASSIST || action == Intent.ACTION_VOICE_COMMAND) {
            AssistantBridge.notifyAssistLaunched()
        }
        when (incoming.getStringExtra(EXTRA_ASSISTANT_PICKER)) {
            "document" -> {
                val mime = incoming.getStringExtra(EXTRA_ASSISTANT_MIME).orEmpty().ifBlank { "*/*" }
                AssistantBridge.requestPicker(AssistantPickerRequest.OpenDocument(mime))
            }
            "photo" -> {
                AssistantBridge.requestPicker(AssistantPickerRequest.OpenPhotoPicker)
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: PetViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PetViewModel(
                            repository = PetRepository(db),
                            aiService = PetAiService(),
                            soundEngine = PetSoundEngine(),
                            currentUserId = uid,
                            voiceSpeaker = PetVoiceSpeaker(app),
                            musicPlayer = PetMusicPlayer(app),
                            assistantPrefs = AssistantPreferences(app),
                            actionExecutor = PhoneActionExecutor(app),
                        )
                    }
                }
            )
            PouchiGameScreen(viewModel = viewModel)
        }
    }
}
