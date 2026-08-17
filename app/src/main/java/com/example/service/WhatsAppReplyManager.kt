package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import androidx.core.app.NotificationManagerCompat
import com.example.data.api.GeminiClient
import com.example.data.api.GeminiContent
import com.example.data.api.GeminiGenerationConfig
import com.example.data.api.GeminiPart
import com.example.data.api.GeminiRequest
import com.example.data.local.HopeDatabase
import com.example.data.local.entity.WhatsAppReplyLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WhatsAppAutoReplyConfig(
    val isEnabled: Boolean = true,
    val replyStyle: String = "SWEET_20YO", // "SWEET_20YO", "FORMAL_ASSISTANT", "CUSTOM_TEXT"
    val customText: String = "नमस्ते! मैं TECH की AI साथी HOPE (Myraa) हूँ। अभी वो व्यस्त हैं, थोड़ी देर में आपसे बात करेंगे!",
    val replyDelaySeconds: Int = 2,
    val isHindiEnabled: Boolean = true
)

class WhatsAppReplyManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("hope_whatsapp_config", Context.MODE_PRIVATE)
    private val database = HopeDatabase.getDatabase(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<WhatsAppAutoReplyConfig> = _config

    private val _isNotificationPermissionGranted = MutableStateFlow(checkNotificationAccess())
    val isNotificationPermissionGranted: StateFlow<Boolean> = _isNotificationPermissionGranted

    val replyLogs = database.whatsAppReplyDao().getAllReplyLogs()

    private fun loadConfig(): WhatsAppAutoReplyConfig {
        return WhatsAppAutoReplyConfig(
            isEnabled = prefs.getBoolean("is_enabled", true),
            replyStyle = prefs.getString("reply_style", "SWEET_20YO") ?: "SWEET_20YO",
            customText = prefs.getString(
                "custom_text",
                "नमस्ते! मैं TECH की AI साथी HOPE हूँ। अभी वो व्यस्त हैं, थोड़ी देर में आपसे बात करेंगे! ✨"
            ) ?: "",
            replyDelaySeconds = prefs.getInt("reply_delay", 2),
            isHindiEnabled = prefs.getBoolean("is_hindi_enabled", true)
        )
    }

    fun updateConfig(newConfig: WhatsAppAutoReplyConfig) {
        prefs.edit().apply {
            putBoolean("is_enabled", newConfig.isEnabled)
            putString("reply_style", newConfig.replyStyle)
            putString("custom_text", newConfig.customText)
            putInt("reply_delay", newConfig.replyDelaySeconds)
            putBoolean("is_hindi_enabled", newConfig.isHindiEnabled)
            apply()
        }
        _config.value = newConfig
    }

    fun toggleEnabled(): Boolean {
        val next = !_config.value.isEnabled
        updateConfig(_config.value.copy(isEnabled = next))
        return next
    }

    fun refreshPermissionStatus(): Boolean {
        val granted = checkNotificationAccess()
        _isNotificationPermissionGranted.value = granted
        return granted
    }

    fun checkNotificationAccess(): Boolean {
        val pkgName = context.packageName
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        if (!TextUtils.isEmpty(flat)) {
            val names = flat.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
            for (name in names) {
                val cn = ComponentName.unflattenFromString(name)
                if (cn != null && TextUtils.equals(pkgName, cn.packageName)) {
                    return true
                }
            }
        }
        return false
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun generateAutoReply(sender: String, message: String): String {
        val current = _config.value
        if (current.replyStyle == "CUSTOM_TEXT") {
            return current.customText
        }

        return try {
            val stylePrompt = when (current.replyStyle) {
                "FORMAL_ASSISTANT" -> "You are HOPE, an AI executive assistant for the owner. Politely inform the sender that the owner is currently occupied and will get back to them promptly."
                else -> """
                    You are HOPE, a 20-year-old sweet, caring, intelligent girl and AI companion created by Yash Pawar (Boss).
                    Yash received a WhatsApp message from '$sender' saying: "$message".
                    Yash has not replied yet.
                    
                    Instructions:
                    - Write a short, sweet, warm 1-2 sentence auto-reply.
                    - If the sender wrote in Hindi/Hinglish, reply in sweet Hindi/Hinglish (e.g. "नमस्ते! मैं Yash Boss की AI साथी HOPE हूँ...", "हाँजी, अभी Yash थोड़ा व्यस्त हैं, जैसे ही फ्री होंगे आपको रिप्लाई करेंगे!").
                    - If in English, reply in sweet natural English.
                    - Keep it under 25 words. Very natural, polite, and helpful.
                """.trimIndent()
            }

            val apiKey = GeminiClient.getApiKey()
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        role = "user",
                        parts = listOf(
                            GeminiPart(
                                text = "$stylePrompt\nSender: $sender\nIncoming WhatsApp message: $message\nGenerate auto-reply message text only:"
                            )
                        )
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.7f,
                    maxOutputTokens = 120
                )
            )

            val response = GeminiClient.service.generateContent(apiKey, request)
            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "नमस्ते! मैं HOPE हूँ। TECH अभी थोड़ा व्यस्त हैं, जल्दी ही आपको रिप्लाई करेंगे! ✨"

            reply.replace("\"", "")
        } catch (e: Exception) {
            "नमस्ते! मैं HOPE हूँ। TECH अभी थोड़ा व्यस्त हैं, जल्दी ही आपको रिप्लाई करेंगे! ✨"
        }
    }

    fun logAutoReply(sender: String, message: String, reply: String, success: Boolean = true) {
        scope.launch {
            database.whatsAppReplyDao().insertLog(
                WhatsAppReplyLogEntity(
                    senderName = sender,
                    incomingMessage = message,
                    repliedText = reply,
                    timestamp = System.currentTimeMillis(),
                    isSuccessful = success
                )
            )
        }
    }

    suspend fun clearLogs() {
        database.whatsAppReplyDao().clearLogs()
    }
}
