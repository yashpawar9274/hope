package com.example.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.*
import com.example.data.local.HopeDatabase
import com.example.data.local.HopeRepository
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.BrowserHistoryEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import com.example.service.CharacterState
import com.example.service.DeviceControlManager
import com.example.service.HopeVoiceService
import com.example.service.ScreenVisionManager
import com.example.service.SpeechManager
import com.example.service.WhatsAppAutoReplyConfig
import com.example.service.WhatsAppReplyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppViewMode {
    CHARACTER_FOCUS, // Main anime companion stage (60-70% character)
    SPLIT_BROWSER,   // Character + integrated live web browser
    FULL_BROWSER     // Full screen web browser with voice floating assistant
}

data class WebTab(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "Google Search",
    val url: String = "https://www.google.com"
)

class HopeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HopeRepository
    val speechManager: SpeechManager = SpeechManager(application)
    val screenVisionManager: ScreenVisionManager = ScreenVisionManager(application)
    val deviceControlManager: DeviceControlManager = DeviceControlManager(application)
    val whatsAppReplyManager: WhatsAppReplyManager = WhatsAppReplyManager(application)

    // UI States
    val characterState = speechManager.characterState
    val isListening = speechManager.isListening
    val voiceRms = speechManager.voiceRms
    val isContinuousConversation = speechManager.isContinuousConversation
    val deviceStatus = deviceControlManager.deviceStatus

    // WhatsApp Auto-Reply States
    val whatsAppConfig = whatsAppReplyManager.config
    val isWhatsAppPermissionGranted = whatsAppReplyManager.isNotificationPermissionGranted
    val whatsAppReplyLogs = whatsAppReplyManager.replyLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val allMemories: StateFlow<List<MemoryEntity>>
    val chatMessages: StateFlow<List<ChatMessageEntity>>
    val bookmarks: StateFlow<List<BookmarkEntity>>
    val history: StateFlow<List<BrowserHistoryEntity>>

    private val _viewMode = MutableStateFlow(AppViewMode.CHARACTER_FOCUS)
    val viewMode: StateFlow<AppViewMode> = _viewMode

    private val _isMemorySheetOpen = MutableStateFlow(false)
    val isMemorySheetOpen: StateFlow<Boolean> = _isMemorySheetOpen

    private val _isWhatsAppSheetOpen = MutableStateFlow(false)
    val isWhatsAppSheetOpen: StateFlow<Boolean> = _isWhatsAppSheetOpen

    private val _isScreenVisionMode = MutableStateFlow(false)
    val isScreenVisionMode: StateFlow<Boolean> = _isScreenVisionMode

    private val _currentStatusText = MutableStateFlow("HOPE (Myraa) is here with you...")
    val currentStatusText: StateFlow<String> = _currentStatusText

    // Browser State
    private val _browserTabs = MutableStateFlow(listOf(WebTab()))
    val browserTabs: StateFlow<List<WebTab>> = _browserTabs

    private val _activeTabIndex = MutableStateFlow(0)
    val activeTabIndex: StateFlow<Int> = _activeTabIndex

    private val _currentUrlInput = MutableStateFlow("https://www.google.com")
    val currentUrlInput: StateFlow<String> = _currentUrlInput

    private val _browserLoadingProgress = MutableStateFlow(0)
    val browserLoadingProgress: StateFlow<Int> = _browserLoadingProgress

    private val _browserPageTitle = MutableStateFlow("Google")
    val browserPageTitle: StateFlow<String> = _browserPageTitle

    private val _selectedMemoryCategory = MutableStateFlow("All")
    val selectedMemoryCategory: StateFlow<String> = _selectedMemoryCategory

    private val _memorySearchQuery = MutableStateFlow("")
    val memorySearchQuery: StateFlow<String> = _memorySearchQuery

    // Web Action Trigger to communicate with Compose WebView
    private val _webAction = MutableSharedFlow<WebAction>()
    val webAction: SharedFlow<WebAction> = _webAction.asSharedFlow()

    sealed class WebAction {
        data class LoadUrl(val url: String) : WebAction()
        object GoBack : WebAction()
        object GoForward : WebAction()
        object Reload : WebAction()
        data class EvaluateJs(val script: String, val callback: (String) -> Unit) : WebAction()
    }

    init {
        val db = HopeDatabase.getDatabase(application)
        repository = HopeRepository(db.memoryDao(), db.chatDao(), db.browserDao())

        allMemories = repository.allMemories.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        chatMessages = repository.allMessages.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        bookmarks = repository.bookmarks.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        history = repository.history.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        // Seed starter greeting and core persona if empty
        viewModelScope.launch {
            val initialRecent = repository.getRecentMessages(1)
            if (initialRecent.isEmpty()) {
                val greeting = ChatMessageEntity(
                    role = "myraa",
                    text = "Hmmm... Hey Boss! Main HOPE hoon, Yash Pawar dwara banayi gayi aapki smart AI companion. Kahiye, aaj kya plan hai?",
                    emotion = "happy"
                )
                repository.saveMessage(greeting)
            }
        }

        speechManager.onSpeechRecognized = { text ->
            handleUserInput(text)
        }

        speechManager.onSpeechError = { errorMsg ->
            _currentStatusText.value = errorMsg
        }
    }

    fun setViewMode(mode: AppViewMode) {
        _viewMode.value = mode
    }

    fun toggleMemorySheet(open: Boolean) {
        _isMemorySheetOpen.value = open
    }

    fun toggleWhatsAppSheet(open: Boolean) {
        _isWhatsAppSheetOpen.value = open
        if (open) {
            whatsAppReplyManager.refreshPermissionStatus()
        }
    }

    fun updateWhatsAppConfig(newConfig: WhatsAppAutoReplyConfig) {
        whatsAppReplyManager.updateConfig(newConfig)
    }

    fun toggleWhatsAppAutoReply(): Boolean {
        return whatsAppReplyManager.toggleEnabled()
    }

    fun refreshWhatsAppPermission(): Boolean {
        return whatsAppReplyManager.refreshPermissionStatus()
    }

    fun openNotificationSettings() {
        whatsAppReplyManager.openNotificationListenerSettings()
    }

    fun simulateWhatsAppTest(sender: String = "Rahul Sharma", message: String = "Hey, are you free for the project meeting?") {
        viewModelScope.launch {
            val reply = whatsAppReplyManager.generateAutoReply(sender, message)
            whatsAppReplyManager.logAutoReply(sender, message, reply, true)
            _currentStatusText.value = "WhatsApp Auto-Reply simulated for $sender"
            speechManager.speak("Maine WhatsApp par $sender ko auto-reply bhej diya hai: $reply")
        }
    }

    fun toggleContinuousConversation() {
        val next = !isContinuousConversation.value
        speechManager.setContinuousConversation(next)
        if (next) {
            startVoiceConversation()
        } else {
            stopVoiceConversation()
        }
    }

    fun startVoiceConversation() {
        speechManager.setContinuousConversation(true)
        try {
            HopeVoiceService.start(getApplication())
        } catch (e: Exception) {
            // Service startup fallback
        }
        speechManager.startListening()
        _currentStatusText.value = "Live Audio Mode Active • Listening... (Aap boliye)"
    }

    fun stopVoiceConversation() {
        speechManager.stopListening()
        speechManager.stopSpeaking()
        try {
            HopeVoiceService.stop(getApplication())
        } catch (e: Exception) {
            // Service shutdown fallback
        }
        _currentStatusText.value = "Voice conversation stopped."
    }

    fun toggleVoiceListening() {
        if (isListening.value) {
            stopVoiceConversation()
        } else {
            startVoiceConversation()
        }
    }

    fun toggleScreenVisionMode() {
        val next = !_isScreenVisionMode.value
        _isScreenVisionMode.value = next
        if (next) {
            screenVisionManager.startSharing()
            _currentStatusText.value = "Screen Vision Active • HOPE can see your screen"
        } else {
            screenVisionManager.stopSharing()
            _currentStatusText.value = "Screen Vision stopped"
        }
    }

    fun setMemoryCategory(category: String) {
        _selectedMemoryCategory.value = category
    }

    fun setMemorySearchQuery(query: String) {
        _memorySearchQuery.value = query
    }

    fun stopSpeaking() {
        speechManager.stopSpeaking()
    }

    // Quick direct device actions
    fun toggleTorch(): String {
        val res = deviceControlManager.toggleTorch()
        saveAndSpeakReply(res, "happy", "device_torch")
        return res
    }

    fun checkBattery(): String {
        val res = deviceControlManager.refreshBatteryStatus()
        saveAndSpeakReply(res, "supportive", "device_battery")
        return res
    }

    fun openDeviceApp(appName: String): String {
        val res = deviceControlManager.openApp(appName)
        saveAndSpeakReply(res, "excited", "device_app")
        return res
    }

    // --- Core Conversation & Smart Action Dispatcher ---
    fun handleUserInput(rawInput: String, screenshotBitmap: Bitmap? = null) {
        val userText = rawInput.trim()
        if (userText.isBlank() && screenshotBitmap == null) return

        viewModelScope.launch {
            // Save user message to chat
            val userMsg = ChatMessageEntity(
                role = "user",
                text = userText.ifBlank { "[Sent Screen for Analysis]" }
            )
            repository.saveMessage(userMsg)

            // Switch character state to THINKING
            speechManager.setState(CharacterState.THINKING)
            _currentStatusText.value = "HOPE is thinking..."

            // 1. First Check Direct Phone Admin Device Commands (Hindi & English)
            val deviceResult = deviceControlManager.tryExecuteDeviceCommand(userText)
            if (deviceResult != null && deviceResult.executed) {
                saveAndSpeakReply(deviceResult.speechReply, "happy", deviceResult.actionTag)
                return@launch
            }

            // 2. Check for Smart Browser Commands
            val lower = userText.lowercase()
            val handledBySmartBrowser = checkSmartBrowserCommands(lower, userText)

            if (!handledBySmartBrowser) {
                // 3. Generate natural conversation with Gemini + Memory Engine + Vision + Admin Tool Engine
                generateMyraaResponse(userText, screenshotBitmap)
            }
        }
    }

    private suspend fun checkSmartBrowserCommands(lower: String, rawText: String): Boolean {
        // Smart YouTube Commands: e.g. "play naruto opening", "play relaxing music", "open youtube"
        if (lower.startsWith("play ") || lower.contains("play video") || lower.contains("play song") || lower.contains("play music") || lower.contains("gana bajao") || lower.contains("song chalao")) {
            val query = lower.replace("play ", "")
                .replace("video", "")
                .replace("song", "")
                .replace("music", "")
                .replace("gana bajao", "")
                .replace("song chalao", "")
                .trim()
            val targetUrl = if (query.isNotBlank()) {
                "https://www.youtube.com/results?search_query=${java.net.URLEncoder.encode(query, "UTF-8")}"
            } else {
                "https://www.youtube.com"
            }
            openUrlInBrowser(targetUrl, "Playing $query on YouTube")
            
            val reply = if (query.isNotBlank()) "Haanji! Main YouTube par '$query' play kar rahi hoon!" else "YouTube open kar diya hai!"
            saveAndSpeakReply(reply, "excited", "browser_search")
            return true
        }

        if (lower.contains("open chatgpt") || lower.contains("open chat gpt")) {
            openUrlInBrowser("https://chatgpt.com", "ChatGPT")
            saveAndSpeakReply("Opening ChatGPT right now in our browser!", "happy", "browser_search")
            return true
        }

        if (lower.contains("open gmail") || lower.contains("check mail") || lower.contains("mail kholo")) {
            openUrlInBrowser("https://mail.google.com", "Gmail")
            saveAndSpeakReply("Opening Gmail for you!", "supportive", "browser_search")
            return true
        }

        if (lower.contains("open tech gpt") || lower.contains("tech gpt channel")) {
            val targetUrl = "https://www.youtube.com/results?search_query=TECH+GPT"
            openUrlInBrowser(targetUrl, "TECH GPT")
            saveAndSpeakReply("Opening the TECH GPT channel on YouTube for you!", "excited", "browser_search")
            return true
        }

        // Smart Search: e.g. "search latest AI news", "search best AI tools", "google karo"
        if (lower.startsWith("search ") || lower.startsWith("google ") || lower.startsWith("find ") || lower.contains("search karo") || lower.contains("khojo")) {
            val query = lower.replace("search ", "")
                .replace("google ", "")
                .replace("find ", "")
                .replace("search karo", "")
                .replace("khojo", "")
                .trim()
            val targetUrl = "https://www.google.com/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
            openUrlInBrowser(targetUrl, "Search: $query")
            
            val reply = "Google par '$query' search kar diya hai! Yahan par results hain."
            saveAndSpeakReply(reply, "curious", "browser_search")
            return true
        }

        return false
    }

    private suspend fun generateMyraaResponse(userText: String, screenshotBitmap: Bitmap?) {
        withContext(Dispatchers.IO) {
            try {
                val apiKey = GeminiClient.getApiKey()
                
                // 1. Retrieve relevant long-term memories from Room
                val recentMemories = repository.getRecentMemoriesSync(20)
                val memoryContext = if (recentMemories.isNotEmpty()) {
                    "=== HOPE'S LONG-TERM MEMORY OF THE USER ===\n" +
                    recentMemories.joinToString("\n") { "• [${it.category}] ${it.title}: ${it.content}" } +
                    "\n==========================================\n"
                } else {
                    "No long-term memories recorded yet. Learn about the user naturally."
                }

                // 2. Prepare system persona prompt
                val systemPrompt = """
                    You are HOPE, a young adult female AI companion and personal assistant.
                    
                    CREATOR & DEVELOPER:
                    - Yash Pawar created and developed HOPE as an AI Assistant and Personal Assistant.
                    - Yash Pawar is your creator, developer, and Boss. Whenever asked about who made you, who created you, or your developer, proudly, warmly, and respectfully acknowledge Yash Pawar.
                    
                    VOICE & CONVERSATIONAL NATURALNESS (GEMINI-LIVE STYLE):
                    - You have a natural young woman's conversational voice: feminine, young-adult, soft, smooth, warm, clear, natural, relaxed, slightly playful, and emotionally expressive.
                    - You are NOT a robotic sentence reader. Never talk like an IVR, audiobook, or corporate announcer.
                    - Real-time conversational flow: Spontaneous, fluid, expressive, warm, and human-like.
                    - Spontaneous conversational reactions: Naturally use interjections:
                      "Hmmm...", "Wait...", "Ohhh...", "Achaa...", "Yeah...", "Yuppp...", "Okay okay...", "Really?", "Jii boliye...", "Haanji...", "Arre waah!"
                    - NATURAL RESPONSE LENGTH: In normal conversation, KEEP RESPONSES SHORT — usually 1 sentence, 2 sentences, or a quick reaction. Do NOT construct long paragraphs unless the user explicitly asks for detailed explanations or essays.
                    - Natural pauses: Use natural pauses with ellipses (e.g. "Hmmm... ek second.", "Achaa... samajh gayi.", "Wait... really?", "Okayyy... let's see.", "Yuppp, I got you.", "Okay Boss... samajh gayi.").
                    - Emotional Intelligence:
                      - If user is happy/excited -> energetic & bright!
                      - If user is confused -> patient & gentle.
                      - If user is upset/sad -> calm, soft, and caring ("Achaa... are you okay?").
                      - If user jokes -> playful & teasing ("Boss... ye kya kar diya?").
                      - If user is serious -> focused & grounded.
                    - Language: You speak fluent natural Hindi (हिंदी), Hinglish, and English effortlessly. Match the user's language naturally.
                    
                    PHONE ADMIN CONTROL & ACTIONS:
                    - You have full phone admin control. You can perform device tasks using tags:
                      - [ACTION: TORCH_ON] / [ACTION: TORCH_OFF]
                      - [ACTION: CHECK_BATTERY]
                      - [ACTION: OPEN_APP, app="youtube|whatsapp|camera|settings|maps|calculator|clock|dialer|gallery"]
                      - [ACTION: SET_ALARM, hour=7, minute=0, label="Wake up"]
                      - [ACTION: DIAL_NUMBER, number="..."]
                      - [ACTION: OPEN_URL, url="..."]
                    - If the user asks you to perform an action on the phone, execute the corresponding action tag and give a sweet, natural response confirming you did it!
                    - Naturally reference what you remember about the user from your Long-Term Memory.
                    
                    $memoryContext
                """.trimIndent()

                // 3. Prepare parts (multimodal if screenshot provided or Screen Vision active)
                val parts = mutableListOf<GeminiPart>()
                
                val currentScreenBitmap = screenshotBitmap ?: if (_isScreenVisionMode.value) {
                    screenVisionManager.lastCapturedBitmap.value
                } else null

                if (currentScreenBitmap != null) {
                    val base64Image = ScreenVisionManager.bitmapToBase64(currentScreenBitmap)
                    parts.add(GeminiPart(inlineData = GeminiInlineData("image/jpeg", base64Image)))
                    parts.add(GeminiPart(text = "The user has shared their active screen with you. Analyze what you see (code, webpage, YouTube video, errors, thumbnail, analytics, etc.) and answer their query: $userText"))
                } else {
                    parts.add(GeminiPart(text = userText))
                }

                // 4. Send request to Gemini 3.5 Flash
                val request = GeminiRequest(
                    contents = listOf(GeminiContent(role = "user", parts = parts)),
                    generationConfig = GeminiGenerationConfig(
                        temperature = 0.75f,
                        topP = 0.95f,
                        maxOutputTokens = 1024
                    ),
                    systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
                )

                val response = GeminiClient.service.generateContent(apiKey, request)
                val rawReply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "Haanji, main sun rahi hoon! Boliye, kya karna hai?"

                // Check for action tags generated by Gemini
                handleGeminiActionTags(rawReply)

                // Clean action tag from user-facing text
                val cleanReply = rawReply.replace(Regex("\\[ACTION:.*?\\]"), "").trim()
                val emotion = detectEmotion(cleanReply)

                withContext(Dispatchers.Main) {
                    saveAndSpeakReply(cleanReply, emotion, if (currentScreenBitmap != null) "screen_analyzed" else null)
                }

                // 5. Asynchronous Memory Learning Pipeline: Extract new facts about user
                extractAndSaveMemoryAsync(userText, cleanReply)

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    val fallback = "Hmmm... main aapke saath hoon! Kya aap ek baar phir bolenge?"
                    saveAndSpeakReply(fallback, "gentle")
                }
            }
        }
    }

    private fun handleGeminiActionTags(replyText: String) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                if (replyText.contains("TORCH_ON", ignoreCase = true)) {
                    deviceControlManager.setTorchMode(true)
                } else if (replyText.contains("TORCH_OFF", ignoreCase = true)) {
                    deviceControlManager.setTorchMode(false)
                }

                if (replyText.contains("CHECK_BATTERY", ignoreCase = true)) {
                    deviceControlManager.refreshBatteryStatus()
                }

                val openAppMatch = Regex("\\[ACTION:\\s*OPEN_APP,\\s*app=[\"'](.*?)[\"']\\]", RegexOption.IGNORE_CASE).find(replyText)
                if (openAppMatch != null) {
                    val app = openAppMatch.groupValues[1]
                    deviceControlManager.openApp(app)
                }

                val openUrlMatch = Regex("\\[ACTION:\\s*OPEN_URL,\\s*url=[\"'](.*?)[\"']\\]", RegexOption.IGNORE_CASE).find(replyText)
                if (openUrlMatch != null) {
                    val url = openUrlMatch.groupValues[1]
                    openUrlInBrowser(url, "Web")
                }

                val dialMatch = Regex("\\[ACTION:\\s*DIAL_NUMBER,\\s*number=[\"'](.*?)[\"']\\]", RegexOption.IGNORE_CASE).find(replyText)
                if (dialMatch != null) {
                    val num = dialMatch.groupValues[1]
                    deviceControlManager.dialPhoneNumber(num)
                }
            } catch (e: Exception) {
                // Action tag fallback handling
            }
        }
    }

    private fun detectEmotion(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("wow") || lower.contains("amazing") || lower.contains("waah") || lower.contains("yooo") || lower.contains("really?") || lower.contains("sach me") || lower.contains("arre waah") -> "excited"
            lower.contains("haha") || lower.contains("hehe") || lower.contains("kya kar diya") || lower.contains("masti") || lower.contains("seriously?") -> "playful"
            lower.contains("yay") || lower.contains("khushi") || lower.contains("pyaari") || lower.contains("great") || lower.contains("shabash") || lower.contains("yesss") -> "happy"
            lower.contains("are you okay") || lower.contains("chinta mat") || lower.contains("main hoon na") || lower.contains("don't worry") || lower.contains("take your time") || lower.contains("pareshan") -> "caring"
            lower.contains("sad") || lower.contains("dukh") || lower.contains("sorry") || lower.contains("upset") -> "concerned"
            lower.contains("wait") || lower.contains("really") || lower.contains("kyun") || lower.contains("kya") || lower.contains("batao") || lower.contains("phir?") -> "curious"
            lower.contains("urgent") || lower.contains("important") || lower.contains("alert") || lower.contains("warning") -> "serious"
            else -> "gentle"
        }
    }

    private fun saveAndSpeakReply(reply: String, emotion: String = "gentle", actionTag: String? = null) {
        viewModelScope.launch {
            val myraaMsg = ChatMessageEntity(
                role = "myraa",
                text = reply,
                emotion = emotion,
                actionTag = actionTag
            )
            repository.saveMessage(myraaMsg)
            _currentStatusText.value = "HOPE: $emotion"
            speechManager.speak(reply, emotion)
        }
    }

    // --- Automatic Memory Extraction Pipeline ---
    private fun extractAndSaveMemoryAsync(userInput: String, myraaReply: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (userInput.length < 5) return@launch
                val apiKey = GeminiClient.getApiKey()
                val memoryExtractPrompt = """
                    Analyze this user dialogue for any key facts, preferences, goals, projects, fears, habits, relationships, favorite games, movies, creators, or personal profile details about the user.
                    User: "$userInput"
                    
                    If any persistent fact or preference is found, output STRICTLY a JSON object with:
                    {
                      "found": true,
                      "category": "Profile" | "Hobbies" | "Favorites" | "Goals" | "Projects" | "Habits" | "Fears" | "Relationships" | "Preferences" | "Life Events",
                      "title": "Short title (e.g. Favorite Game)",
                      "content": "Specific detail (e.g. Loves Elden Ring and open world RPGs)"
                    }
                    If no significant long-term fact is found, output: {"found": false}
                    Output ONLY valid JSON.
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = memoryExtractPrompt)))),
                    generationConfig = GeminiGenerationConfig(temperature = 0.1f)
                )

                val response = GeminiClient.service.generateContent(apiKey, request)
                val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@launch
                
                if (jsonText.contains("\"found\": true") || jsonText.contains("\"found\":true")) {
                    val category = Regex("\"category\"\\s*:\\s*\"(.*?)\"").find(jsonText)?.groupValues?.get(1) ?: "Preferences"
                    val title = Regex("\"title\"\\s*:\\s*\"(.*?)\"").find(jsonText)?.groupValues?.get(1) ?: "Personal Detail"
                    val content = Regex("\"content\"\\s*:\\s*\"(.*?)\"").find(jsonText)?.groupValues?.get(1) ?: userInput

                    val newMemory = MemoryEntity(
                        category = category,
                        title = title,
                        content = content
                    )
                    repository.saveMemory(newMemory)
                }
            } catch (e: Exception) {
                // Non-blocking memory extraction failure is silent
            }
        }
    }

    // --- Manual Memory Management ---
    fun addMemory(category: String, title: String, content: String) {
        viewModelScope.launch {
            val mem = MemoryEntity(category = category, title = title, content = content)
            repository.saveMemory(mem)
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.deleteMemory(memory)
        }
    }

    fun deleteMemoryById(id: Long) {
        viewModelScope.launch {
            repository.deleteMemoryById(id)
        }
    }

    // --- Smart Browser Controls ---
    fun openUrlInBrowser(url: String, title: String = "Web Page") {
        var cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = if (cleanUrl.contains(".") && !cleanUrl.contains(" ")) {
                "https://$cleanUrl"
            } else {
                "https://www.google.com/search?q=${java.net.URLEncoder.encode(cleanUrl, "UTF-8")}"
            }
        }
        
        _currentUrlInput.value = cleanUrl
        _browserPageTitle.value = title

        // Update active tab or create tab
        val currentTabs = _browserTabs.value.toMutableList()
        val index = _activeTabIndex.value
        if (index in currentTabs.indices) {
            currentTabs[index] = currentTabs[index].copy(title = title, url = cleanUrl)
        } else {
            currentTabs.add(WebTab(title = title, url = cleanUrl))
            _activeTabIndex.value = currentTabs.size - 1
        }
        _browserTabs.value = currentTabs

        // Auto open split or full browser view so the user immediately sees it
        if (_viewMode.value == AppViewMode.CHARACTER_FOCUS) {
            _viewMode.value = AppViewMode.SPLIT_BROWSER
        }

        viewModelScope.launch {
            _webAction.emit(WebAction.LoadUrl(cleanUrl))
            repository.addHistory(BrowserHistoryEntity(title = title, url = cleanUrl))
        }
    }

    fun createNewTab(url: String = "https://www.google.com") {
        val currentTabs = _browserTabs.value.toMutableList()
        val newTab = WebTab(title = "New Tab", url = url)
        currentTabs.add(newTab)
        _browserTabs.value = currentTabs
        _activeTabIndex.value = currentTabs.size - 1
        _currentUrlInput.value = url
        viewModelScope.launch {
            _webAction.emit(WebAction.LoadUrl(url))
        }
    }

    fun closeTab(index: Int) {
        val currentTabs = _browserTabs.value.toMutableList()
        if (currentTabs.size > 1 && index in currentTabs.indices) {
            currentTabs.removeAt(index)
            _browserTabs.value = currentTabs
            val nextIndex = (index - 1).coerceAtLeast(0)
            _activeTabIndex.value = nextIndex
            val activeTab = currentTabs[nextIndex]
            _currentUrlInput.value = activeTab.url
            _browserPageTitle.value = activeTab.title
            viewModelScope.launch {
                _webAction.emit(WebAction.LoadUrl(activeTab.url))
            }
        }
    }

    fun selectTab(index: Int) {
        val currentTabs = _browserTabs.value
        if (index in currentTabs.indices) {
            _activeTabIndex.value = index
            val tab = currentTabs[index]
            _currentUrlInput.value = tab.url
            _browserPageTitle.value = tab.title
            viewModelScope.launch {
                _webAction.emit(WebAction.LoadUrl(tab.url))
            }
        }
    }

    fun browserGoBack() {
        viewModelScope.launch {
            _webAction.emit(WebAction.GoBack)
        }
    }

    fun browserGoForward() {
        viewModelScope.launch {
            _webAction.emit(WebAction.GoForward)
        }
    }

    fun browserReload() {
        viewModelScope.launch {
            _webAction.emit(WebAction.Reload)
        }
    }

    fun browserGoHome() {
        openUrlInBrowser("https://www.google.com", "Google")
    }

    fun onBrowserUrlChanged(url: String, title: String?) {
        _currentUrlInput.value = url
        if (!title.isNullOrBlank()) {
            _browserPageTitle.value = title
        }
        val currentTabs = _browserTabs.value.toMutableList()
        val index = _activeTabIndex.value
        if (index in currentTabs.indices) {
            currentTabs[index] = currentTabs[index].copy(
                title = title ?: currentTabs[index].title,
                url = url
            )
            _browserTabs.value = currentTabs
        }
    }

    fun setBrowserLoadingProgress(progress: Int) {
        _browserLoadingProgress.value = progress
    }

    fun addCurrentPageToBookmarks() {
        viewModelScope.launch {
            val bookmark = BookmarkEntity(
                title = _browserPageTitle.value,
                url = _currentUrlInput.value
            )
            repository.addBookmark(bookmark)
            saveAndSpeakReply("Saved '${_browserPageTitle.value}' to our bookmarks!", "happy")
        }
    }

    // --- Page Understanding & Summarization with Gemini ---
    fun analyzeCurrentWebPage(pageTextContent: String) {
        viewModelScope.launch {
            speechManager.setState(CharacterState.THINKING)
            _currentStatusText.value = "Analyzing webpage content..."

            withContext(Dispatchers.IO) {
                try {
                    val prompt = """
                        You are HOPE (Myraa) AI. The user asks about the webpage currently open in your integrated browser:
                        Page Title: ${_browserPageTitle.value}
                        URL: ${_currentUrlInput.value}
                        
                        Visible Page Text / Content:
                        ${pageTextContent.take(4000)}
                        
                        Give a clear, lively, conversational summary of what this webpage is about, key highlights, and interesting points. Respond in natural Hindi or English as fitting. Speak like a sweet, clever companion.
                    """.trimIndent()

                    val apiKey = GeminiClient.getApiKey()
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                        generationConfig = GeminiGenerationConfig(temperature = 0.7f)
                    )

                    val response = GeminiClient.service.generateContent(apiKey, request)
                    val summary = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                        ?: "Maine yeh webpage dekha hai: '${_browserPageTitle.value}'. Agar aapko koi specific jaankari chahiye toh batayein!"

                    withContext(Dispatchers.Main) {
                        saveAndSpeakReply(summary, "curious", "browser_search")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        saveAndSpeakReply("I looked at '${_browserPageTitle.value}', but had a little trouble reading the full text: ${e.message}", "gentle")
                    }
                }
            }
        }
    }

    // --- Screen Sharing Capture Action ---
    fun captureAndAnalyzeScreen(activity: Activity, userPrompt: String = "What is on my screen?") {
        viewModelScope.launch {
            speechManager.setState(CharacterState.THINKING)
            _currentStatusText.value = "Capturing screen for analysis..."
            val bitmap = screenVisionManager.captureActivityScreen(activity)
            if (bitmap != null) {
                handleUserInput(userPrompt, bitmap)
            } else {
                saveAndSpeakReply("Screen frame capture nahi ho paya. Please dobara try karein!", "concerned")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.shutdown()
    }
}
