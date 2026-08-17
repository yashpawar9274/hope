package com.example.service

import android.app.Activity
import android.content.*
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DeviceStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isTorchOn: Boolean = false,
    val isMuted: Boolean = false,
    val activeTaskDescription: String = "Admin access active"
)

class DeviceControlManager(private val context: Context) {

    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val clipboardManager by lazy {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    private val _deviceStatus = MutableStateFlow(DeviceStatus())
    val deviceStatus: StateFlow<DeviceStatus> = _deviceStatus

    private var cameraIdWithFlash: String? = null

    init {
        findCameraWithFlash()
        refreshBatteryStatus()
    }

    private fun findCameraWithFlash() {
        try {
            cameraManager?.cameraIdList?.forEach { id ->
                val characteristics = cameraManager?.getCameraCharacteristics(id)
                val hasFlash = characteristics?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = characteristics?.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    cameraIdWithFlash = id
                    return
                }
            }
            // Fallback to first camera if back camera flash not found
            if (cameraIdWithFlash == null && (cameraManager?.cameraIdList?.isNotEmpty() == true)) {
                cameraIdWithFlash = cameraManager?.cameraIdList?.firstOrNull()
            }
        } catch (e: Exception) {
            Log.e("DeviceControlManager", "Flash error: ${e.message}")
        }
    }

    fun setTorchMode(enable: Boolean): String {
        return try {
            val camId = cameraIdWithFlash ?: cameraManager?.cameraIdList?.firstOrNull()
            if (camId != null) {
                cameraManager?.setTorchMode(camId, enable)
                _deviceStatus.value = _deviceStatus.value.copy(isTorchOn = enable)
                if (enable) "Torch / Flashlight ON ho gayi hai! 💡" else "Torch / Flashlight OFF kar di gayi hai."
            } else {
                "Flashlight hardware is not available on this device."
            }
        } catch (e: Exception) {
            "Flashlight control note: ${e.message ?: "Permission or hardware limitation"}"
        }
    }

    fun toggleTorch(): String {
        val next = !_deviceStatus.value.isTorchOn
        return setTorchMode(next)
    }

    fun refreshBatteryStatus(): String {
        return try {
            val ifilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, ifilter)
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            val batteryPct = if (level >= 0 && scale > 0) ((level / scale.toFloat()) * 100).toInt() else 85
            _deviceStatus.value = _deviceStatus.value.copy(
                batteryPercent = batteryPct,
                isCharging = isCharging
            )

            val chargeMsg = if (isCharging) "charging ho rahi hai ⚡" else "battery mode par hai"
            "Aapke phone ki battery currently $batteryPct% hai aur $chargeMsg."
        } catch (e: Exception) {
            "Battery status check nahi ho paya: ${e.message}"
        }
    }

    fun openApp(appName: String): String {
        val lower = appName.lowercase().trim()
        try {
            when {
                lower.contains("youtube") -> {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    return "Opening YouTube for you!"
                }

                lower.contains("whatsapp") -> {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        return "Opening WhatsApp!"
                    } else {
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com"))
                        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(webIntent)
                        return "Opening WhatsApp Web in browser!"
                    }
                }

                lower.contains("camera") || lower.contains("photo") -> {
                    val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Camera right now!"
                }

                lower.contains("settings") || lower.contains("setting") -> {
                    val intent = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Phone Settings!"
                }

                lower.contains("wifi") || lower.contains("wi-fi") -> {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Wi-Fi Settings!"
                }

                lower.contains("bluetooth") -> {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Bluetooth Settings!"
                }

                lower.contains("calculator") || lower.contains("hisab") -> {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_CALCULATOR)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val fallback = context.packageManager.getLaunchIntentForPackage("com.google.android.calculator")
                        if (fallback != null) {
                            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(fallback)
                        } else {
                            val calcWeb = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=calculator")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(calcWeb)
                        }
                    }
                    return "Opening Calculator!"
                }

                lower.contains("maps") || lower.contains("map") || lower.contains("location") || lower.contains("navigation") -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=maps")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Google Maps!"
                }

                lower.contains("chrome") || lower.contains("browser") -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Browser!"
                }

                lower.contains("clock") || lower.contains("alarm") || lower.contains("timer") -> {
                    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Clock & Alarms!"
                }

                lower.contains("contact") || lower.contains("contacts") -> {
                    val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Contacts!"
                }

                lower.contains("dialer") || lower.contains("phone") || lower.contains("call") -> {
                    val intent = Intent(Intent.ACTION_DIAL).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Phone Dialer!"
                }

                lower.contains("gallery") || lower.contains("photos") -> {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        type = "image/*"
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "Opening Gallery Photos!"
                }

                else -> {
                    // Try to find matching package
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(appName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        return "Opening $appName!"
                    }
                    return "Command processed: Attempted to open $appName."
                }
            }
        } catch (e: Exception) {
            return "Could not open $appName: ${e.message}"
        }
    }

    fun dialPhoneNumber(phoneNumber: String): String {
        return try {
            val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Dialing $cleanNumber on phone..."
        } catch (e: Exception) {
            "Dialer error: ${e.message}"
        }
    }

    fun setAlarm(hour: Int, minute: Int, message: String = "Alarm"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Alarm set for %02d:%02d (%s)! ⏰".format(hour, minute, message)
        } catch (e: Exception) {
            "Alarm set error: ${e.message}"
        }
    }

    fun setTimer(seconds: Int, message: String = "Timer"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Timer set for $seconds seconds! ⏱️"
        } catch (e: Exception) {
            "Timer set error: ${e.message}"
        }
    }

    fun openSettingsScreen(type: String): String {
        return try {
            val intent = when (type.lowercase().trim()) {
                "wifi", "wi-fi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                "display", "brightness" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                "sound", "volume" -> Intent(Settings.ACTION_SOUND_SETTINGS)
                "apps", "application" -> Intent(Settings.ACTION_APPLICATION_SETTINGS)
                "date", "time" -> Intent(Settings.ACTION_DATE_SETTINGS)
                "battery" -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                else -> Intent(Settings.ACTION_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opening $type settings panel."
        } catch (e: Exception) {
            "Settings navigation error: ${e.message}"
        }
    }

    fun copyToClipboard(text: String, label: String = "Myraa Clip"): String {
        return try {
            val clip = ClipData.newPlainText(label, text)
            clipboardManager?.setPrimaryClip(clip)
            "Copied text to clipboard! 📋"
        } catch (e: Exception) {
            "Clipboard copy error: ${e.message}"
        }
    }

    fun adjustVolume(direction: Int): String {
        return try {
            audioManager?.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction, // AudioManager.ADJUST_RAISE, AudioManager.ADJUST_LOWER
                AudioManager.FLAG_SHOW_UI
            )
            val currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
            "Volume adjusted: $currentVol / $maxVol 🔊"
        } catch (e: Exception) {
            "Volume adjustment error: ${e.message}"
        }
    }

    /**
     * Executes recognized owner system tasks in Hindi and English with full admin authority
     */
    fun tryExecuteDeviceCommand(text: String): DeviceExecutionResult? {
        val lower = text.lowercase().trim()

        // 1. Torch / Flashlight (Hindi & English)
        if (lower.contains("torch on") || lower.contains("flashlight on") ||
            lower.contains("torch chalu") || lower.contains("torch jalao") ||
            lower.contains("flashlight chalu") || lower.contains("light on karo") ||
            lower.contains("flash on") || lower.contains("torch start")
        ) {
            val msg = setTorchMode(true)
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Haanji! Maine aapke phone ki flashlight/torch on kar di hai! 💡",
                actionTag = "device_torch_on"
            )
        }

        if (lower.contains("torch off") || lower.contains("flashlight off") ||
            lower.contains("torch band") || lower.contains("flashlight band") ||
            lower.contains("light band karo") || lower.contains("flash off") ||
            lower.contains("torch stop")
        ) {
            val msg = setTorchMode(false)
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Flashlight/torch off kar di hai! 👍",
                actionTag = "device_torch_off"
            )
        }

        // 2. Battery status (Hindi & English)
        if (lower.contains("battery") || lower.contains("battery kitni") ||
            lower.contains("battery percent") || lower.contains("battery status") ||
            lower.contains("charge kitna") || lower.contains("battery level")
        ) {
            val statusMsg = refreshBatteryStatus()
            return DeviceExecutionResult(
                executed = true,
                speechReply = statusMsg,
                actionTag = "device_battery"
            )
        }

        // 3. Open WhatsApp
        if (lower.contains("open whatsapp") || lower.contains("whatsapp kholo") ||
            lower.contains("whatsapp open") || lower.contains("whatsapp chalao")
        ) {
            val msg = openApp("whatsapp")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Haanji, main abhi WhatsApp open kar rahi hoon!",
                actionTag = "device_app_whatsapp"
            )
        }

        // 4. Open YouTube
        if (lower.contains("open youtube") || lower.contains("youtube kholo") ||
            lower.contains("youtube chalao") || lower.contains("youtube open")
        ) {
            val msg = openApp("youtube")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "YouTube open kar diya hai! Aap bataiye kya dekhna chahte hain?",
                actionTag = "device_app_youtube"
            )
        }

        // 5. Open Camera
        if (lower.contains("open camera") || lower.contains("camera kholo") ||
            lower.contains("camera chalao") || lower.contains("photo khincho") ||
            lower.contains("take photo") || lower.contains("camera open")
        ) {
            val msg = openApp("camera")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Camera open kar diya hai! 📸",
                actionTag = "device_app_camera"
            )
        }

        // 6. Open Phone Settings / Wi-Fi / Bluetooth
        if (lower.contains("open settings") || lower.contains("setting kholo") ||
            lower.contains("settings open") || lower.contains("phone setting")
        ) {
            openSettingsScreen("settings")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Phone Settings open kar di hain!",
                actionTag = "device_settings"
            )
        }

        if (lower.contains("wifi setting") || lower.contains("wi-fi setting") ||
            lower.contains("wifi kholo") || lower.contains("wifi open")
        ) {
            openSettingsScreen("wifi")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Wi-Fi settings open kar di hain.",
                actionTag = "device_settings_wifi"
            )
        }

        if (lower.contains("bluetooth setting") || lower.contains("bluetooth kholo") ||
            lower.contains("bluetooth open")
        ) {
            openSettingsScreen("bluetooth")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Bluetooth settings open kar di hain.",
                actionTag = "device_settings_bt"
            )
        }

        // 7. Open Calculator
        if (lower.contains("open calculator") || lower.contains("calculator kholo") ||
            lower.contains("calculator open") || lower.contains("hisab karo")
        ) {
            openApp("calculator")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Calculator open kar diya hai!",
                actionTag = "device_calculator"
            )
        }

        // 8. Open Maps / Location
        if (lower.contains("open maps") || lower.contains("maps kholo") ||
            lower.contains("map open") || lower.contains("rasta dikhao") ||
            lower.contains("location open")
        ) {
            openApp("maps")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Google Maps open kar diya hai! 🗺️",
                actionTag = "device_maps"
            )
        }

        // 9. Open Clock / Alarm
        if (lower.contains("open clock") || lower.contains("alarm kholo") ||
            lower.contains("alarm dikhao") || lower.contains("clock open")
        ) {
            openApp("clock")
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Clock and Alarms open kar diye hain! ⏰",
                actionTag = "device_clock"
            )
        }

        // 10. Call / Dialer
        if (lower.startsWith("call ") || lower.startsWith("dial ") || lower.contains("ko phone lagao") || lower.contains("ko call karo")) {
            val num = Regex("\\d+").find(lower)?.value
            if (num != null) {
                dialPhoneNumber(num)
                return DeviceExecutionResult(
                    executed = true,
                    speechReply = "$num par call connect kar rahi hoon...",
                    actionTag = "device_call"
                )
            } else {
                openApp("dialer")
                return DeviceExecutionResult(
                    executed = true,
                    speechReply = "Phone Dialer open kar diya hai. Kisko call lagana hai?",
                    actionTag = "device_dialer"
                )
            }
        }

        // 11. Volume controls (Hindi & English)
        if (lower.contains("volume badhao") || lower.contains("volume up") ||
            lower.contains("awaz badhao") || lower.contains("increase volume")
        ) {
            val msg = adjustVolume(AudioManager.ADJUST_RAISE)
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Volume badha diya hai! 🔊",
                actionTag = "device_volume_up"
            )
        }

        if (lower.contains("volume kam karo") || lower.contains("volume down") ||
            lower.contains("awaz kam karo") || lower.contains("decrease volume")
        ) {
            val msg = adjustVolume(AudioManager.ADJUST_LOWER)
            return DeviceExecutionResult(
                executed = true,
                speechReply = "Volume kam kar diya hai! 🔉",
                actionTag = "device_volume_down"
            )
        }

        return null
    }
}

data class DeviceExecutionResult(
    val executed: Boolean,
    val speechReply: String,
    val actionTag: String? = null
)
