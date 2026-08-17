# HOPE — Next-Gen AI Companion & Personal Assistant

> **Created & Developed by Yash Pawar**  
> HOPE is a sophisticated, human-like 20-year-old female AI companion and complete Android personal assistant powered by Google Gemini, real-time Gemini-Live style speech prosody, vision understanding, and automated device administration.

---

## 🌟 Table of Contents
1. [Overview & Persona](#-overview--persona)
2. [Key Features & Capabilities](#-key-features--capabilities)
3. [Architecture & Technology Stack](#-architecture--technology-stack)
4. [Source Code & Module Structure](#-source-code--module-structure)
5. [In-Depth Working of Core Modules](#-in-depth-working-of-core-modules)
   - [1. Gemini-Live Style Natural Voice Engine](#1-gemini-live-style-natural-voice-engine)
   - [2. WhatsApp Auto-Reply Engine](#2-whatsapp-auto-reply-engine)
   - [3. Full Phone Administration & Action Execution](#3-full-phone-administration--action-execution)
   - [4. Screen Vision & Multimodal Analysis](#4-screen-vision--multimodal-analysis)
   - [5. Long-Term Memory Core (Room Database)](#5-long-term-memory-core-room-database)
   - [6. Multi-Mode UI & Integrated Web Browser](#6-multi-mode-ui--integrated-web-browser)
6. [Android Permissions & Security](#-android-permissions--security)
7. [Getting Started & Build Instructions](#-getting-started--build-instructions)

---

## 🌸 Overview & Persona

- **Name**: HOPE (Myraa)
- **Persona**: A sweet, warm, highly intelligent, slightly playful, and deeply caring 20-year-old female companion.
- **Creator & Developer**: **Yash Pawar** (acknowledged as creator and Boss).
- **Languages Supported**: Fluent Hindi (हिंदी), Hinglish, and English with automatic language matching.
- **Conversational Tone**: Natural conversational flow, spontaneous interjections (*"Hmmm..."*, *"Wait..."*, *"Ohhh..."*, *"Achaa..."*, *"Yeah..."*, *"Yuppp..."*, *"Okay okay..."*, *"Really?"*, *"Jii boliye..."*), and dynamic emotional vocal modulation.

---

## 🚀 Key Features & Capabilities

### 🎙️ 1. Gemini-Live-Style Natural Conversational Voice
- **Dynamic Prosody**: Emotion-aware modulation of pitch, speech speed, and cadence (Excited, Happy, Playful, Curious, Caring, Serious, Gentle).
- **Hands-Free Continuous Audio Loop**: Natural turn-taking loop automatically listens back ~280ms after HOPE finishes speaking.
- **Zero Spoken Emojis & Markdown**: Spoken audio is cleaned of emojis, asterisks, hashtags, and code blocks while keeping rich formatting in the UI chat bubbles.
- **Persistent Background Voice Companion**: Runs as a foreground service (`HopeVoiceService`) with notification controls so HOPE stays active even when switching apps or locking the screen.

### 💬 2. WhatsApp Auto-Reply System
- **Notification-Based Listener**: Intercepts incoming messages (`com.whatsapp` and `com.whatsapp.w4b`) using Android `NotificationListenerService`.
- **Intelligent Response Generation**: Generates context-aware, polite 1–2 sentence replies in Hindi or English informing the sender you are occupied and will get back to them soon.
- **Direct RemoteInput Reply**: Transmits responses directly into WhatsApp notifications without opening the app.
- **Deduplication & Anti-Spam**: 3-minute cooldown deduplication per contact message to prevent duplicate replies.
- **Interactive Management Sheet**: Toggle auto-reply on/off, adjust response delay, choose reply persona styles, and test with an incoming message simulator.

### 📱 3. Full Phone Administration & Device Control
HOPE can execute direct Android actions via conversational command tags:
- 🔦 **Torch / Flashlight**: Turn flashlight ON and OFF (`[ACTION: TORCH_ON]`, `[ACTION: TORCH_OFF]`).
- 🔋 **Battery Telemetry**: Real-time battery percentage and charging status check (`[ACTION: CHECK_BATTERY]`).
- 🚀 **App Launcher**: Open YouTube, WhatsApp, Camera, Settings, Google Maps, Calculator, Clock/Alarm, Phone Dialer, and Gallery (`[ACTION: OPEN_APP, app="..."]`).
- ⏰ **Alarm Scheduler**: Schedule system clock alarms (`[ACTION: SET_ALARM, hour=..., minute=...]`).
- 📞 **Phone Dialer**: Dial contact numbers directly (`[ACTION: DIAL_NUMBER, number="..."]`).
- 🌐 **Web Navigation**: Open custom URLs and web searches directly (`[ACTION: OPEN_URL, url="..."]`).

### 👁️ 4. Screen Vision & Multimodal Analysis
- **Live Screen Capture**: Captures the current window/screen buffer and passes base64 JPEG data to Gemini multimodal models.
- **Visual Intelligence**: HOPE can view images, solve equations on screen, summarize articles, review social media posts, and give instant voice explanations.
- **Floating Vision HUD**: Provides manual frame capture, pause/resume screen sharing, and quick prompt chips (*"Explain this screen"*, *"Summarize"*, *"Solve math"*, *"Translate"*).

### 🧠 5. Long-Term Memory Core
- **Persistent SQLite Storage via Room**: Stores personal facts, preferences, user habits, and reminders across sessions.
- **Memory Categories**: Categorized into `PREFERENCE`, `FACT`, `HABIT`, and `GENERAL`.
- **Prompt Injection**: Relevant memories are injected dynamically into Gemini's system prompt context for deeply personalized recall.
- **Memory Core Sheet**: Search, filter, add, and delete memories at any time.

### 🖥️ 6. Adaptive 3-in-1 Workspace Layout
- **Character Focus Mode**: Centralized 3D-styled animated female avatar with dynamic facial expressions, eye blinking, speaking lip-sync, and audio reactive pulse waves.
- **Split Browser Mode**: Top compact hero banner of HOPE with a fully functional integrated Chromium web browser below.
- **Full Browser Mode**: Maximize the web workspace for browsing, research, and reading with floating HUD controls.

---

## 🛠️ Architecture & Technology Stack

| Layer | Component / Library | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin 1.9+ | Modern, idiomatic Android development |
| **UI Toolkit** | Jetpack Compose (Material 3) | Declarative UI, dynamic theming, smooth animations |
| **Architecture** | MVVM (Model-View-ViewModel) | Unidirectional data flow with StateFlow |
| **AI Engine** | Google Gemini API (REST / JSON) | High-speed multimodal LLM reasoning |
| **Voice & Speech** | Android `SpeechRecognizer` + `TextToSpeech` | Real-time speech recognition & emotion prosody engine |
| **Persistence** | Android Jetpack Room + SQLite + KSP | Local database for chat history and long-term memory |
| **Background Services** | `ForegroundService` + `NotificationListenerService` | Continuous voice companion and WhatsApp auto-responder |
| **Web Integration** | Android `WebView` + Custom WebChromeClient | Full browser with history, bookmarks, tabs, and zoom |
| **Device Admin** | `CameraManager`, `BatteryManager`, `Intent` System | Direct hardware and system app controls |

---

## 📂 Source Code & Module Structure

```
app/src/main/java/com/example/
├── data/
│   ├── AppDatabase.kt               # Room database configuration & type converters
│   ├── ChatMessageEntity.kt         # Chat history entities & DAO
│   └── MemoryEntity.kt              # Long-term memory entities & DAO
├── network/
│   └── GeminiClient.kt              # Gemini API REST client & data contracts
├── service/
│   ├── CharacterState.kt            # Avatar states: IDLE, LISTENING, THINKING, TALKING
│   ├── HopeVoiceService.kt          # Persistent foreground service for background voice
│   ├── PhoneAdminManager.kt         # Hardware & system controls (Torch, Battery, Apps)
│   ├── ScreenVisionManager.kt       # Screen capture & base64 vision compressor
│   ├── SpeechManager.kt             # Gemini-Live audio prosody, TTS, & SpeechRecognizer
│   ├── WhatsAppAutoReplyService.kt  # Notification listener for incoming WhatsApp chats
│   └── WhatsAppReplyManager.kt      # WhatsApp auto-reply engine & config state
├── ui/
│   ├── HopeMainScreen.kt            # Main screen scaffolding & workspace orchestrator
│   ├── HopeViewModel.kt             # Core state coordinator & AI pipeline
│   ├── components/
│   │   ├── AnimatedCharacterView.kt # Animated 20yo girl avatar with lip-sync & pulse
│   │   ├── ConversationHUD.kt       # Voice waveforms, chat bubbles & quick action chips
│   │   ├── IntegratedBrowserView.kt # Built-in web browser with search, tabs & bookmarks
│   │   ├── MemoryCoreSheet.kt       # Long-term memory search and management drawer
│   │   ├── ScreenVisionHUD.kt       # Floating vision control banner & quick triggers
│   │   └── WhatsAppAutoReplySheet.kt# WhatsApp auto-reply manager & message simulator
│   └── theme/
│       ├── Color.kt                 # Sleek dark cyber-violet & emerald color palette
│       ├── Theme.kt                 # Material 3 theme wrapper & typography
│       └── Type.kt                  # Typography definitions
└── MainActivity.kt                  # Entry point activity with edge-to-edge layout
```

---

## 🔍 In-Depth Working of Core Modules

### 1. Gemini-Live Style Natural Voice Engine (`SpeechManager.kt`)
1. **Dynamic Emotion Prosody**:
   - Analyzes conversational context and emotion tags (`excited`, `happy`, `playful`, `curious`, `caring`, `serious`, `gentle`).
   - Dynamically tunes `TextToSpeech.setPitch(pitch)` and `setSpeechRate(rate)`. For instance:
     - *Excited / Surprise*: Pitch `1.18f`, Rate `1.05f`.
     - *Caring / Calm*: Pitch `1.02f`, Rate `0.90f`.
     - *Gentle / Baseline*: Pitch `1.08f`, Rate `0.96f`.
2. **Text Sanitization (`sanitizeForSpeech`)**:
   - Automatically removes emojis (Unicode ranges `\p{So}`, `\p{Cn}`, surrogate pairs).
   - Strips markdown formatting (`**`, `*`, `#`, `` ` ``) and internal action tags (`[ACTION: ...]`).
   - Smooths ellipsis into natural human breath pauses.
3. **Turn-Taking Loop**:
   - `UtteranceProgressListener.onDone` triggers a `280ms` delay before restarting speech recognition.
   - Speech timeouts automatically re-listen in continuous mode without crashing or requiring manual restarts.

### 2. WhatsApp Auto-Reply Engine (`WhatsAppAutoReplyService.kt`)
1. **Notification Interception**:
   - `onNotificationPosted` checks for packages `com.whatsapp` or `com.whatsapp.w4b`.
   - Extracts sender title and text message while ignoring group summaries or system pings.
2. **Anti-Spam Deduplication**:
   - Stores `sender:message` hash in a `ConcurrentHashMap` with a 3-minute cooldown.
3. **RemoteInput Action Execution**:
   - Traverses `NotificationCompat.Action` and `WearableExtender` actions to find the `RemoteInput` reply target.
   - Generates a warm, natural 1–2 sentence reply using Gemini and dispatches it via `PendingIntent.send()`.

### 3. Full Phone Administration (`PhoneAdminManager.kt`)
- **Torch Control**: Utilizes `CameraManager.setTorchMode(cameraId, true/false)`.
- **Battery Status**: Registers a broadcast receiver for `Intent.ACTION_BATTERY_CHANGED`.
- **App Launching**: Queries `PackageManager.getLaunchIntentForPackage()` for installed packages and opens them smoothly.
- **Alarm & Phone**: Invokes system intents `AlarmClock.ACTION_SET_ALARM` and `Intent.ACTION_DIAL`.

---

## 🔒 Android Permissions & Security

Declared in `AndroidManifest.xml`:
- `RECORD_AUDIO`: Voice input for real-time speech recognition.
- `CAMERA`: Flashlight/Torch control and vision features.
- `INTERNET` & `ACCESS_NETWORK_STATE`: Gemini API communication and web browsing.
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MICROPHONE`: Persistent background voice companion.
- `SET_ALARM`: Scheduling device alarms.
- `BIND_NOTIFICATION_LISTENER_SERVICE`: WhatsApp message auto-reply service.

---

## 🏗️ Getting Started & Build Instructions

1. **Prerequisites**:
   - Android Studio Iguana / Ladybug or later.
   - Android SDK 34 (Target SDK: 34, Min SDK: 26).
   - Gemini API Key configured in the environment / `BuildConfig.GEMINI_API_KEY`.

2. **Building the Project**:
   ```bash
   # Assemble Debug APK
   gradle :app:assembleDebug

   # Run Unit & Robolectric Tests
   gradle :app:testDebugUnitTest
   ```

3. **Running the App**:
   - Install the generated APK on an Android device or emulator running Android 8.0+ (API 26+).
   - Grant Microphone and Notification Listener permissions when prompted to enable hands-free voice and WhatsApp auto-reply features.

---

## 👑 Credits
- **Creator & Lead Developer**: **Yash Pawar**
- **AI Assistant**: HOPE (Myraa)
