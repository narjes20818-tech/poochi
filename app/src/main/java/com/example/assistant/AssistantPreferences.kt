package com.example.assistant

import android.content.Context
import android.content.SharedPreferences
import com.example.model.VoiceStyle

private const val PREFS_NAME = "pouchi_assistant_prefs"
private const val KEY_WAKE_WORD = "wake_word"
private const val KEY_VOICE_STYLE = "voice_style"
private const val KEY_STANDBY_ENABLED = "standby_enabled"

class AssistantPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getWakeWord(): String =
        prefs.getString(KEY_WAKE_WORD, "پوچی")?.trim()?.ifEmpty { "پوچی" } ?: "پوچی"

    fun setWakeWord(phrase: String) {
        val clean = phrase.trim().take(32).ifEmpty { "پوچی" }
        prefs.edit().putString(KEY_WAKE_WORD, clean).apply()
    }

    fun getVoiceStyle(): VoiceStyle =
        VoiceStyle.fromId(prefs.getString(KEY_VOICE_STYLE, VoiceStyle.PLAYFUL.id))

    fun setVoiceStyle(style: VoiceStyle) {
        prefs.edit().putString(KEY_VOICE_STYLE, style.id).apply()
    }

    fun isStandbyEnabled(): Boolean = prefs.getBoolean(KEY_STANDBY_ENABLED, false)

    fun setStandbyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STANDBY_ENABLED, enabled).apply()
    }
}
