package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ChatMessageEntity
import com.example.service.CharacterState
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ConversationHUD(
    messages: List<ChatMessageEntity>,
    characterState: CharacterState,
    isListening: Boolean,
    voiceRms: Float,
    isContinuousMode: Boolean = true,
    onSendMessage: (String) -> Unit,
    onToggleMic: () -> Unit,
    onStopSpeech: () -> Unit,
    onOpenMemorySheet: () -> Unit,
    onOpenWhatsAppSheet: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var isChatHistoryExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Continuous Live Voice Status Indicator
        if (isListening || characterState == CharacterState.TALKING || characterState == CharacterState.THINKING) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SleekSurfaceVariant.copy(alpha = 0.9f),
                border = androidx.compose.foundation.BorderStroke(1.dp, SleekEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (characterState == CharacterState.TALKING) SleekPrimary else SleekEmerald)
                        )
                        Text(
                            text = when (characterState) {
                                CharacterState.TALKING -> "HOPE is speaking (Bol rahi hai)..."
                                CharacterState.THINKING -> "HOPE is thinking..."
                                CharacterState.LISTENING -> "HOPE is listening to your audio..."
                                else -> "Continuous Live Audio Active"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SleekTextPrimary
                        )
                    }

                    FilledTonalButton(
                        onClick = onStopSpeech,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFEF4444).copy(alpha = 0.2f),
                            contentColor = Color(0xFFEF4444)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Stop Audio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1. Expandable Live Chat History Bubbles
        AnimatedVisibility(
            visible = isChatHistoryExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .testTag("chat_history_container"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SleekSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubbleItem(msg)
                    }
                }
            }
        }

        // 2. Quick Admin Action Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionQuickChip(
                icon = Icons.Default.ChatBubbleOutline,
                label = if (isChatHistoryExpanded) "Hide Chat" else "Chat Log (${messages.size})",
                accentColor = SleekPrimary
            ) {
                isChatHistoryExpanded = !isChatHistoryExpanded
            }

            ActionQuickChip(
                icon = Icons.Default.Chat,
                label = "WhatsApp Auto-Reply",
                accentColor = Color(0xFF25D366),
                onClick = onOpenWhatsAppSheet
            )

            ActionQuickChip(
                icon = Icons.Default.FlashlightOn,
                label = "Torch On/Off",
                accentColor = Color(0xFFFBBF24)
            ) {
                onSendMessage("Torch toggle karo")
            }

            ActionQuickChip(
                icon = Icons.Default.BatteryChargingFull,
                label = "Battery Info",
                accentColor = SleekEmerald
            ) {
                onSendMessage("Battery kitni hai")
            }

            ActionQuickChip(
                icon = Icons.Default.Chat,
                label = "WhatsApp",
                accentColor = Color(0xFF25D366)
            ) {
                onSendMessage("WhatsApp open karo")
            }

            ActionQuickChip(
                icon = Icons.Default.PlayCircle,
                label = "YouTube",
                accentColor = Color(0xFFEF4444)
            ) {
                onSendMessage("YouTube open karo")
            }

            ActionQuickChip(
                icon = Icons.Default.PhotoCamera,
                label = "Camera",
                accentColor = SleekSecondary
            ) {
                onSendMessage("Camera open karo")
            }

            ActionQuickChip(
                icon = Icons.Default.Settings,
                label = "Settings",
                accentColor = SleekPrimary
            ) {
                onSendMessage("Phone settings open karo")
            }

            ActionQuickChip(
                icon = Icons.Default.Language,
                label = "Open Browser",
                accentColor = SleekEmerald,
                onClick = onOpenBrowser
            )

            ActionQuickChip(
                icon = Icons.Default.ScreenShare,
                label = "Share Screen",
                accentColor = SleekSecondary,
                onClick = onToggleScreenShare
            )

            ActionQuickChip(
                icon = Icons.Default.Psychology,
                label = "Memory Core",
                accentColor = SleekPrimary,
                onClick = onOpenMemorySheet
            )
        }

        // 3. Main Input Bar & Voice Mic Trigger
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SleekSurface,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        if (isListening) SleekEmerald else SleekBorder,
                        if (isListening) SleekPrimary else SleekBorderSubtle
                    )
                )
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Text Input
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (isListening) "Listening (Aapki aawaz sun rahi hoon)..." else "HOPE se baat karein ya phone task batayein...",
                            color = SleekTextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("conversation_text_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedTextColor = SleekTextPrimary,
                        unfocusedTextColor = SleekTextPrimary,
                        cursorColor = SleekPrimary,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                    )
                )

                // Send Button (if text entered)
                if (inputText.isNotBlank()) {
                    IconButton(
                        onClick = {
                            onSendMessage(inputText)
                            inputText = ""
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SleekPrimary)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = SleekOnPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    // Voice Mic Button
                    IconButton(
                        onClick = onToggleMic,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isListening) Brush.linearGradient(listOf(SleekEmerald, SleekPrimary))
                                else Brush.linearGradient(listOf(SleekPrimary, Color(0xFF9A82DB)))
                            )
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicNone,
                            contentDescription = "Voice Input",
                            tint = if (isListening) Color(0xFF003822) else SleekOnPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Stop TTS Button (if speaking)
                if (characterState == CharacterState.TALKING) {
                    IconButton(
                        onClick = onStopSpeech,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x33EF4444))
                            .testTag("stop_speaking_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeOff,
                            contentDescription = "Stop Voice",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(message: ChatMessageEntity) {
    val isUser = message.role == "user"
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val timeStr = remember(message.timestamp) { timeFormat.format(Date(message.timestamp)) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                ),
                color = if (isUser) SleekSurfaceHover else SleekSurfaceVariant,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (isUser) SleekPrimary.copy(alpha = 0.4f) else SleekBorder
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (!isUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = "Myraa",
                                color = SleekPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (message.actionTag != null) {
                                Text(
                                    text = "• ${message.actionTag}",
                                    color = SleekEmerald,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = message.text,
                        color = SleekTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Text(
                text = timeStr,
                color = SleekTextSecondary,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ActionQuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SleekSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = SleekTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

