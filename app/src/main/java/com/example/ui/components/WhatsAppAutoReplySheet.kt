package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.WhatsAppReplyLogEntity
import com.example.service.WhatsAppAutoReplyConfig
import com.example.ui.HopeViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppAutoReplySheet(
    viewModel: HopeViewModel,
    onDismiss: () -> Unit
) {
    val config by viewModel.whatsAppConfig.collectAsState()
    val isPermissionGranted by viewModel.isWhatsAppPermissionGranted.collectAsState()
    val replyLogs by viewModel.whatsAppReplyLogs.collectAsState()

    var testSender by remember { mutableStateOf("Rahul Sharma") }
    var testMessage by remember { mutableStateOf("Hey, are you free to chat right now?") }
    var showTestDialog by remember { mutableStateOf(false) }
    var customReplyText by remember { mutableStateOf(config.customText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SleekSurface,
        scrimColor = Color.Black.copy(alpha = 0.75f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SleekTextSecondary.copy(alpha = 0.4f))
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF25D366).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFF25D366).copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "WhatsApp Auto-Reply",
                            tint = Color(0xFF25D366),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "WhatsApp Auto-Reply",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekTextPrimary
                        )
                        Text(
                            text = "Smart 20yo AI Assistant Replies",
                            fontSize = 12.sp,
                            color = SleekTextSecondary
                        )
                    }
                }

                Switch(
                    checked = config.isEnabled,
                    onCheckedChange = { viewModel.toggleWhatsAppAutoReply() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF25D366),
                        uncheckedThumbColor = SleekTextSecondary,
                        uncheckedTrackColor = SleekBackground
                    ),
                    modifier = Modifier.testTag("whatsapp_auto_reply_toggle")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Notification Access Warning Card if not granted
            if (!isPermissionGranted) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Permission Needed",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Notification Access Required",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF59E0B)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Android needs permission to detect new incoming WhatsApp messages when you are away and send automated replies.",
                            fontSize = 12.sp,
                            color = SleekTextSecondary,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                viewModel.openNotificationSettings()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enable_notification_access_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable in Android Settings", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Persona & Tone Selector
            Text(
                text = "Auto-Reply Tone & Persona",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SleekTextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToneChip(
                    title = "Sweet 20yo Girl",
                    subtitle = "Hindi / English",
                    selected = config.replyStyle == "SWEET_20YO",
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.updateWhatsAppConfig(config.copy(replyStyle = "SWEET_20YO"))
                }

                ToneChip(
                    title = "Personal Assistant",
                    subtitle = "Polite & Brief",
                    selected = config.replyStyle == "FORMAL_ASSISTANT",
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.updateWhatsAppConfig(config.copy(replyStyle = "FORMAL_ASSISTANT"))
                }

                ToneChip(
                    title = "Custom Text",
                    subtitle = "Fixed Message",
                    selected = config.replyStyle == "CUSTOM_TEXT",
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.updateWhatsAppConfig(config.copy(replyStyle = "CUSTOM_TEXT"))
                }
            }

            if (config.replyStyle == "CUSTOM_TEXT") {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = customReplyText,
                    onValueChange = {
                        customReplyText = it
                        viewModel.updateWhatsAppConfig(config.copy(customText = it))
                    },
                    label = { Text("Custom Auto-Reply Message", fontSize = 12.sp, color = SleekTextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF25D366),
                        unfocusedBorderColor = SleekBorder,
                        focusedTextColor = SleekTextPrimary,
                        unfocusedTextColor = SleekTextPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Row: Test Simulation & Clear Logs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Auto-Replies (${replyLogs.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SleekTextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { showTestDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF25D366).copy(alpha = 0.2f),
                            contentColor = Color(0xFF25D366)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("simulate_whatsapp_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Simulator", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Reply Logs List
            if (replyLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SleekBackground.copy(alpha = 0.5f))
                        .border(1.dp, SleekBorder.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            tint = SleekTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No auto-replies yet",
                            fontSize = 13.sp,
                            color = SleekTextSecondary
                        )
                        Text(
                            text = "When new WhatsApp messages arrive, HOPE will auto-reply and log them here!",
                            fontSize = 11.sp,
                            color = SleekTextSecondary.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(replyLogs) { log ->
                        ReplyLogItem(log)
                    }
                }
            }
        }
    }

    if (showTestDialog) {
        AlertDialog(
            onDismissRequest = { showTestDialog = false },
            containerColor = SleekSurface,
            title = {
                Text(
                    text = "Simulate WhatsApp Incoming Message",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SleekTextPrimary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Enter a sender name and message to test HOPE's auto-reply generation:",
                        fontSize = 12.sp,
                        color = SleekTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = testSender,
                        onValueChange = { testSender = it },
                        label = { Text("Sender Name", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = testMessage,
                        onValueChange = { testMessage = it },
                        label = { Text("Received Message", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.simulateWhatsAppTest(testSender, testMessage)
                        showTestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                ) {
                    Text("Send Test & Auto-Reply", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTestDialog = false }) {
                    Text("Cancel", color = SleekTextSecondary)
                }
            }
        )
    }
}

@Composable
fun ToneChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = if (selected) Color(0xFF25D366) else SleekBorder
    val bgColor = if (selected) Color(0xFF25D366).copy(alpha = 0.15f) else SleekBackground.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color(0xFF25D366) else SleekTextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = SleekTextSecondary
            )
        }
    }
}

@Composable
fun ReplyLogItem(log: WhatsAppReplyLogEntity) {
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val formattedTime = timeFormat.format(Date(log.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, SleekBorder.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = SleekBackground.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF25D366))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = log.senderName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                }
                Text(
                    text = formattedTime,
                    fontSize = 10.sp,
                    color = SleekTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "📩 \"${log.incomingMessage}\"",
                fontSize = 12.sp,
                color = SleekTextSecondary,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "🤖 HOPE: ${log.repliedText}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF25D366)
            )
        }
    }
}
