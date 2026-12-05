package com.example.assistant

import com.example.model.AssistantCommand
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AssistantPickerRequest {
    data class OpenDocument(val mimeType: String) : AssistantPickerRequest
    data object OpenPhotoPicker : AssistantPickerRequest
}

data class WakeAssistantEvent(
    val userCommand: String,
    val replyText: String,
    val executedFeedback: String? = null,
    val command: AssistantCommand? = null,
)

object AssistantBridge {
    private val _isStandbyRunning = MutableStateFlow(false)
    val isStandbyRunning: StateFlow<Boolean> = _isStandbyRunning.asStateFlow()

    private val _isCommandListening = MutableStateFlow(false)
    val isCommandListening: StateFlow<Boolean> = _isCommandListening.asStateFlow()

    private val _lastHeardPhrase = MutableStateFlow<String?>(null)
    val lastHeardPhrase: StateFlow<String?> = _lastHeardPhrase.asStateFlow()

    private val _lastStandbyReply = MutableStateFlow<String?>(null)
    val lastStandbyReply: StateFlow<String?> = _lastStandbyReply.asStateFlow()

    private val _assistLaunchCounter = MutableStateFlow(0)
    val assistLaunchCounter: StateFlow<Int> = _assistLaunchCounter.asStateFlow()

    private val _pickerRequests = MutableSharedFlow<AssistantPickerRequest>(extraBufferCapacity = 4)
    val pickerRequests: SharedFlow<AssistantPickerRequest> = _pickerRequests.asSharedFlow()

    private val _wakeEvents = MutableSharedFlow<WakeAssistantEvent>(extraBufferCapacity = 8)
    val wakeEvents: SharedFlow<WakeAssistantEvent> = _wakeEvents.asSharedFlow()

    fun setStandbyRunning(running: Boolean) {
        _isStandbyRunning.value = running
        if (!running) {
            _isCommandListening.value = false
        }
    }

    fun setCommandListening(listening: Boolean) {
        _isCommandListening.value = listening
    }

    fun setLastHeardPhrase(phrase: String?) {
        _lastHeardPhrase.value = phrase
    }

    fun setLastStandbyReply(reply: String?) {
        _lastStandbyReply.value = reply
    }

    fun notifyAssistLaunched() {
        _assistLaunchCounter.value += 1
    }

    fun requestPicker(request: AssistantPickerRequest) {
        _pickerRequests.tryEmit(request)
    }

    fun emitWakeEvent(event: WakeAssistantEvent) {
        _wakeEvents.tryEmit(event)
    }
}
