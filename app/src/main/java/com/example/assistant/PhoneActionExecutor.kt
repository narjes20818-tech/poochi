package com.example.assistant

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.MainActivity
import com.example.model.AssistantCommand

private const val TAG = "PhoneActionExecutor"
const val EXTRA_ASSISTANT_PICKER = "extra_assistant_picker"
const val EXTRA_ASSISTANT_MIME = "extra_assistant_mime"

data class ActionExecutionResult(
    val executed: Boolean,
    val feedbackFa: String,
    val launchedUiPicker: Boolean = false,
)

class PhoneActionExecutor(private val context: Context) {
    private val appContext = context.applicationContext

    fun execute(command: AssistantCommand, fromBackgroundService: Boolean = false): ActionExecutionResult {
        return when (command) {
            is AssistantCommand.SetAlarm -> setAlarm(command)
            is AssistantCommand.SetTimer -> setTimer(command)
            is AssistantCommand.DialNumber -> dialNumber(command)
            is AssistantCommand.ComposeSms -> composeSms(command)
            is AssistantCommand.ToggleFlashlight -> toggleFlashlight(command.turnOn)
            is AssistantCommand.OpenDocumentPicker -> triggerDocumentPicker(command.mimeType, fromBackgroundService)
            is AssistantCommand.OpenPhotoPicker -> triggerPhotoPicker(fromBackgroundService)
            is AssistantCommand.OpenSettings -> openSettings(command.section)
            is AssistantCommand.OpenMaps -> openMaps(command.query)
            is AssistantCommand.CreateCalendarEvent -> createCalendarEvent(command.title)
            is AssistantCommand.OpenCamera -> openCamera()
            is AssistantCommand.OpenUrl -> openUrl(command.url)
        }
    }

    private fun setAlarm(cmd: AssistantCommand.SetAlarm): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, cmd.hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, cmd.minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, cmd.label.ifBlank { "زنگ پوچی" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val formattedTime = "%02d:%02d".format(cmd.hour.coerceIn(0, 23), cmd.minute.coerceIn(0, 59))
        return launchIntent(intent, "ساعت زنگ‌دار روی $formattedTime تنظیم شد ⏰", "اپلیکیشن ساعت روی این دستگاه پیدا نشد.")
    }

    private fun setTimer(cmd: AssistantCommand.SetTimer): ActionExecutionResult {
        val secs = cmd.seconds.coerceIn(5, 86_400)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, secs)
            putExtra(AlarmClock.EXTRA_MESSAGE, cmd.label.ifBlank { "تایمر پوچی" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent, "تایمر $secs ثانیه‌ای آماده شد ⏱️", "اپلیکیشن تایمر روی دستگاه پیدا نشد.")
    }

    private fun dialNumber(cmd: AssistantCommand.DialNumber): ActionExecutionResult {
        val sanitized = cmd.phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$sanitized")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(
            intent,
            if (sanitized.isNotEmpty()) "شماره‌گیر برای $sanitized باز شد 📞" else "صفحه شماره‌گیر گوشی باز شد 📞",
            "شماره‌گیر گوشی در دسترس نیست."
        )
    }

    private fun composeSms(cmd: AssistantCommand.ComposeSms): ActionExecutionResult {
        val sanitized = cmd.phoneNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$sanitized")
            if (cmd.body.isNotBlank()) {
                putExtra("sms_body", cmd.body)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent, "صفحه پیامک آماده ارسال شد 💬", "اپلیکیشن پیامک پیدا نشد.")
    }

    private fun toggleFlashlight(turnOn: Boolean): ActionExecutionResult {
        return try {
            val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return ActionExecutionResult(false, "سخت‌افزار چراغ قوه در دسترس نیست.")
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lens = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (torchCameraId == null) {
                ActionExecutionResult(false, "این دستگاه چراغ قوه ندارد.")
            } else {
                cameraManager.setTorchMode(torchCameraId, turnOn)
                ActionExecutionResult(
                    executed = true,
                    feedbackFa = if (turnOn) "چراغ قوه روشن شد 🔦" else "چراغ قوه خاموش شد 🌙"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to toggle flashlight", e)
            ActionExecutionResult(false, "امکان کنترل چراغ قوه روی این دستگاه وجود نداشت.")
        }
    }

    private fun triggerDocumentPicker(mimeType: String, fromBackgroundService: Boolean): ActionExecutionResult {
        val safeMime = mimeType.ifBlank { "*/*" }
        AssistantBridge.requestPicker(AssistantPickerRequest.OpenDocument(safeMime))
        if (fromBackgroundService) {
            val activityIntent = Intent(appContext, MainActivity::class.java).apply {
                putExtra(EXTRA_ASSISTANT_PICKER, "document")
                putExtra(EXTRA_ASSISTANT_MIME, safeMime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            appContext.startActivity(activityIntent)
        }
        return ActionExecutionResult(
            executed = true,
            feedbackFa = "انتخاب‌گر فایل گوشی باز شد تا فایل رو به پوچی بدی 📄",
            launchedUiPicker = true,
        )
    }

    private fun triggerPhotoPicker(fromBackgroundService: Boolean): ActionExecutionResult {
        AssistantBridge.requestPicker(AssistantPickerRequest.OpenPhotoPicker)
        if (fromBackgroundService) {
            val activityIntent = Intent(appContext, MainActivity::class.java).apply {
                putExtra(EXTRA_ASSISTANT_PICKER, "photo")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            appContext.startActivity(activityIntent)
        }
        return ActionExecutionResult(
            executed = true,
            feedbackFa = "گالری عکس‌ها باز شد تا تصویر رو انتخاب کنی 🖼️",
            launchedUiPicker = true,
        )
    }

    private fun openSettings(section: String): ActionExecutionResult {
        val action = when (section.lowercase().trim()) {
            "wifi", "وایفای", "وای‌فای", "internet" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "بلوتوث" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound", "صدا", "volume" -> Settings.ACTION_SOUND_SETTINGS
            "display", "نمایشگر", "نور" -> Settings.ACTION_DISPLAY_SETTINGS
            "battery", "باتری" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "assistant", "دستیار", "voice" -> Settings.ACTION_VOICE_INPUT_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val result = launchIntent(intent, "بخش تنظیمات گوشی باز شد ⚙️", "امکان باز کردن تنظیمات وجود نداشت.")
        if (!result.executed && action != Settings.ACTION_SETTINGS) {
            val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return launchIntent(fallbackIntent, "تنظیمات اصلی گوشی باز شد ⚙️", "تنظیمات در دسترس نیست.")
        }
        return result
    }

    private fun openMaps(query: String): ActionExecutionResult {
        val clean = query.trim().ifBlank { "مراکز نزدیک من" }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("geo:0,0?q=${Uri.encode(clean)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val res = launchIntent(intent, "نقشه برای «$clean» باز شد 🗺️", "اپلیکیشن نقشه نصب نیست.")
        if (!res.executed) {
            return openUrl("https://www.google.com/maps/search/?api=1&query=${Uri.encode(clean)}")
        }
        return res
    }

    private fun createCalendarEvent(title: String): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "یادآوری پوچی" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent, "فرم ثبت رویداد در تقویم باز شد 📅", "اپلیکیشن تقویم پیدا نشد.")
    }

    private fun openCamera(): ActionExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent, "دوربین گوشی باز شد 📷", "دوربین در دسترس نیست.")
    }

    private fun openUrl(rawUrl: String): ActionExecutionResult {
        val safeUrl = if (rawUrl.startsWith("https://") || rawUrl.startsWith("http://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent(intent, "مرورگر برای مشاهده صفحه باز شد 🌐", "مرورگر وب روی دستگاه پیدا نشد.")
    }

    private fun launchIntent(intent: Intent, successMessage: String, failureMessage: String): ActionExecutionResult {
        return try {
            appContext.startActivity(intent)
            ActionExecutionResult(true, successMessage)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity found for intent: ${intent.action}", e)
            ActionExecutionResult(false, failureMessage)
        } catch (e: Exception) {
            Log.w(TAG, "Failed launching intent: ${intent.action}", e)
            ActionExecutionResult(false, failureMessage)
        }
    }
}
