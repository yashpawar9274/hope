package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.service.CharacterState
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopeMainScreen(
    viewModel: HopeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val viewMode by viewModel.viewMode.collectAsState()
    val characterState by viewModel.characterState.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val voiceRms by viewModel.voiceRms.collectAsState()
    val isContinuousMode by viewModel.isContinuousConversation.collectAsState()
    val currentStatus by viewModel.currentStatusText.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val memories by viewModel.allMemories.collectAsState()
    val isMemorySheetOpen by viewModel.isMemorySheetOpen.collectAsState()
    val isWhatsAppSheetOpen by viewModel.isWhatsAppSheetOpen.collectAsState()
    val whatsAppConfig by viewModel.whatsAppConfig.collectAsState()
    val selectedMemoryCategory by viewModel.selectedMemoryCategory.collectAsState()
    val memorySearchQuery by viewModel.memorySearchQuery.collectAsState()

    val isScreenVisionActive by viewModel.isScreenVisionMode.collectAsState()
    val isScreenVisionPaused by viewModel.screenVisionManager.isPaused.collectAsState()
    val lastScreenBitmap by viewModel.screenVisionManager.lastCapturedBitmap.collectAsState()

    // Permission launcher for voice recognition
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startVoiceConversation()
        }
    }

    Scaffold(
        containerColor = SleekBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(SleekPrimary, Color(0xFF9A82DB))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = SleekOnPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "HOPE",
                                color = SleekTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = if (isListening) "Live Voice Active (Hindi/Eng)" else "20yo AI Companion",
                                color = if (isListening) SleekEmerald else SleekPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                actions = {
                    // View Mode Switcher: Character Focus vs Split Browser vs Full Browser
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SleekSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SleekBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.setViewMode(AppViewMode.CHARACTER_FOCUS) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        if (viewMode == AppViewMode.CHARACTER_FOCUS) SleekPrimary.copy(alpha = 0.2f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .testTag("view_mode_character")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = "Character View",
                                    tint = if (viewMode == AppViewMode.CHARACTER_FOCUS) SleekPrimary else SleekTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.setViewMode(AppViewMode.SPLIT_BROWSER) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        if (viewMode == AppViewMode.SPLIT_BROWSER) SleekEmerald.copy(alpha = 0.2f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .testTag("view_mode_split")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerticalSplit,
                                    contentDescription = "Split View",
                                    tint = if (viewMode == AppViewMode.SPLIT_BROWSER) SleekEmerald else SleekTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.setViewMode(AppViewMode.FULL_BROWSER) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        if (viewMode == AppViewMode.FULL_BROWSER) SleekPrimary.copy(alpha = 0.2f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .testTag("view_mode_full_browser")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = "Full Browser",
                                    tint = if (viewMode == AppViewMode.FULL_BROWSER) SleekPrimary else SleekTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // WhatsApp Auto-Reply Trigger
                    IconButton(
                        onClick = { viewModel.toggleWhatsAppSheet(true) },
                        modifier = Modifier.testTag("whatsapp_autoreply_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (whatsAppConfig.isEnabled) {
                                    Badge(
                                        containerColor = Color(0xFF25D366),
                                        contentColor = Color.White
                                    ) {
                                        Text("ON", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "WhatsApp Auto-Reply",
                                tint = if (whatsAppConfig.isEnabled) Color(0xFF25D366) else SleekTextSecondary
                            )
                        }
                    }

                    // Screen Vision Mode Toggle
                    IconButton(
                        onClick = { viewModel.toggleScreenVisionMode() },
                        modifier = Modifier.testTag("screen_vision_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenShare,
                            contentDescription = "Screen Vision",
                            tint = if (isScreenVisionActive) SleekEmerald else SleekTextSecondary
                        )
                    }

                    // Memory Core Sheet Trigger
                    IconButton(
                        onClick = { viewModel.toggleMemorySheet(true) },
                        modifier = Modifier.testTag("memory_core_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (memories.isNotEmpty()) {
                                    Badge(
                                        containerColor = SleekPrimary,
                                        contentColor = SleekOnPrimary
                                    ) {
                                        Text("${memories.size}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Long-Term Memory",
                                tint = SleekSecondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SleekBackground,
                    titleContentColor = SleekTextPrimary
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            SleekBackground,
                            SleekSurfaceVariant,
                            SleekBackground
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Screen Vision Active Floating Banner / HUD
                ScreenVisionHUD(
                    isActive = isScreenVisionActive,
                    isPaused = isScreenVisionPaused,
                    lastBitmap = lastScreenBitmap,
                    onCaptureFrame = {
                        activity?.let { viewModel.captureAndAnalyzeScreen(it) }
                    },
                    onPauseToggle = {
                        if (isScreenVisionPaused) viewModel.screenVisionManager.resumeSharing()
                        else viewModel.screenVisionManager.pauseSharing()
                    },
                    onStopSharing = {
                        viewModel.toggleScreenVisionMode()
                    },
                    onAskQuickPrompt = { prompt ->
                        activity?.let { viewModel.captureAndAnalyzeScreen(it, prompt) }
                    }
                )

                // Dynamic Workspace based on ViewMode
                when (viewMode) {
                    AppViewMode.CHARACTER_FOCUS -> {
                        // AI Girl occupies visual center
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedCharacterView(
                                characterState = characterState,
                                voiceRms = voiceRms,
                                statusMessage = currentStatus,
                                modifier = Modifier.fillMaxSize(),
                                onAvatarClick = {
                                    if (characterState == CharacterState.TALKING) {
                                        viewModel.stopSpeaking()
                                    } else {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                            viewModel.startVoiceConversation()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    AppViewMode.SPLIT_BROWSER -> {
                        // Split Mode: Character compact hero banner + Integrated Browser
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            // Compact Character Header
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .padding(vertical = 4.dp)
                            ) {
                                AnimatedCharacterView(
                                    characterState = characterState,
                                    voiceRms = voiceRms,
                                    statusMessage = currentStatus,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Full Integrated Web Browser
                            IntegratedBrowserView(
                                viewModel = viewModel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                onCloseBrowser = {
                                    viewModel.setViewMode(AppViewMode.CHARACTER_FOCUS)
                                }
                            )
                        }
                    }

                    AppViewMode.FULL_BROWSER -> {
                        // Fullscreen Web Browser
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        ) {
                            IntegratedBrowserView(
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize(),
                                onCloseBrowser = {
                                    viewModel.setViewMode(AppViewMode.CHARACTER_FOCUS)
                                }
                            )
                        }
                    }
                }

                // Natural Conversation HUD at the bottom
                ConversationHUD(
                    messages = chatMessages,
                    characterState = characterState,
                    isListening = isListening,
                    voiceRms = voiceRms,
                    isContinuousMode = isContinuousMode,
                    onSendMessage = { text ->
                        viewModel.handleUserInput(text)
                    },
                    onToggleMic = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            viewModel.toggleVoiceListening()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onStopSpeech = {
                        viewModel.stopVoiceConversation()
                    },
                    onOpenMemorySheet = {
                        viewModel.toggleMemorySheet(true)
                    },
                    onOpenWhatsAppSheet = {
                        viewModel.toggleWhatsAppSheet(true)
                    },
                    onToggleScreenShare = {
                        viewModel.toggleScreenVisionMode()
                    },
                    onOpenBrowser = {
                        viewModel.setViewMode(
                            if (viewMode == AppViewMode.CHARACTER_FOCUS) AppViewMode.SPLIT_BROWSER else AppViewMode.CHARACTER_FOCUS
                        )
                    }
                )
            }
        }

        // Long-Term Memory Core Bottom Sheet
        if (isMemorySheetOpen) {
            MemoryCoreSheet(
                memories = memories,
                selectedCategory = selectedMemoryCategory,
                searchQuery = memorySearchQuery,
                onCategorySelected = { viewModel.setMemoryCategory(it) },
                onSearchQueryChanged = { viewModel.setMemorySearchQuery(it) },
                onAddMemory = { cat, title, content ->
                    viewModel.addMemory(cat, title, content)
                },
                onDeleteMemory = { memory ->
                    viewModel.deleteMemory(memory)
                },
                onDismiss = {
                    viewModel.toggleMemorySheet(false)
                }
            )
        }

        // WhatsApp Auto-Reply Bottom Sheet
        if (isWhatsAppSheetOpen) {
            WhatsAppAutoReplySheet(
                viewModel = viewModel,
                onDismiss = {
                    viewModel.toggleWhatsAppSheet(false)
                }
            )
        }
    }
}
