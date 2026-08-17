package com.example.service

import android.app.Notification
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class WhatsAppAutoReplyService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val replyManager by lazy { WhatsAppReplyManager(applicationContext) }

    // Deduplication cache: Key = "$sender:$message", Value = Timestamp of reply
    private val recentlyRepliedMap = ConcurrentHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") {
            return
        }

        val config = replyManager.config.value
        if (!config.isEnabled) {
            return
        }

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getString(Notification.EXTRA_TITLE)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: return

        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: return

        // Filter out system or group summary notifications (e.g., "3 new messages", "WhatsApp Web active")
        if (title.contains("WhatsApp", ignoreCase = true) ||
            message.contains("messages from", ignoreCase = true) ||
            message.contains("new messages", ignoreCase = true) ||
            message.isBlank()
        ) {
            return
        }

        // Deduplication check: ignore if replied within last 3 minutes for identical sender & message
        val dedupKey = "$title:$message"
        val lastRepliedTime = recentlyRepliedMap[dedupKey] ?: 0L
        val now = System.currentTimeMillis()
        if (now - lastRepliedTime < 180_000L) {
            return
        }

        // Search for Reply Action with RemoteInput
        val replyAction = findReplyAction(notification) ?: return

        scope.launch {
            try {
                // Natural typing delay
                val delayMs = (config.replyDelaySeconds * 1000L).coerceIn(1000L, 5000L)
                delay(delayMs)

                // Generate smart sweet AI reply
                val generatedReply = replyManager.generateAutoReply(title, message)

                // Send reply via RemoteInput
                val success = sendReply(replyAction, generatedReply)

                if (success) {
                    recentlyRepliedMap[dedupKey] = System.currentTimeMillis()
                    replyManager.logAutoReply(title, message, generatedReply, true)
                    Log.i("WhatsAppAutoReply", "Successfully auto-replied to $title: '$generatedReply'")
                }
            } catch (e: Exception) {
                Log.e("WhatsAppAutoReply", "Auto-reply failed: ${e.message}")
                replyManager.logAutoReply(title, message, "Failed: ${e.message}", false)
            }
        }
    }

    private fun findReplyAction(notification: Notification): NotificationCompat.Action? {
        val actions = NotificationCompat.getActionCount(notification)
        for (i in 0 until actions) {
            val action = NotificationCompat.getAction(notification, i)
            if (action != null && action.remoteInputs != null && action.remoteInputs!!.isNotEmpty()) {
                val title = action.title?.toString()?.lowercase() ?: ""
                if (title.contains("reply") || title.contains("jawab") || action.remoteInputs!!.isNotEmpty()) {
                    return action
                }
            }
        }

        // Check WearableExtender actions as fallback
        val wearableExtender = NotificationCompat.WearableExtender(notification)
        for (action in wearableExtender.actions) {
            if (action != null && action.remoteInputs != null && action.remoteInputs!!.isNotEmpty()) {
                return action
            }
        }

        // Native notification actions fallback
        notification.actions?.forEach { nativeAction ->
            if (nativeAction.remoteInputs != null && nativeAction.remoteInputs.isNotEmpty()) {
                val builder = NotificationCompat.Action.Builder(
                    nativeAction.icon,
                    nativeAction.title,
                    nativeAction.actionIntent
                )
                nativeAction.remoteInputs.forEach { ri ->
                    builder.addRemoteInput(
                        RemoteInput.Builder(ri.resultKey)
                            .setLabel(ri.label)
                            .setChoices(ri.choices)
                            .setAllowFreeFormInput(ri.allowFreeFormInput)
                            .addExtras(ri.extras)
                            .build()
                    )
                }
                return builder.build()
            }
        }

        return null
    }

    private fun sendReply(action: NotificationCompat.Action, replyText: String): Boolean {
        return try {
            val remoteInputs = action.remoteInputs ?: return false
            if (remoteInputs.isEmpty()) return false

            val intent = Intent()
            val bundle = Bundle()

            for (remoteInput in remoteInputs) {
                bundle.putCharSequence(remoteInput.resultKey, replyText)
            }

            RemoteInput.addResultsToIntent(
                remoteInputs,
                intent,
                bundle
            )

            action.actionIntent?.send(this, 0, intent)
            true
        } catch (e: Exception) {
            Log.e("WhatsAppAutoReply", "RemoteInput send error: ${e.message}")
            false
        }
    }
}
