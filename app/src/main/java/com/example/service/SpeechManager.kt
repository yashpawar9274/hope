package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class CharacterState {
    IDLE,
    LISTENING,
    THINKING,
    TALKING
}

/**
 * SpeechManager provides real-time Gemini-Live style conversational voice interaction.
 * Features:
 * - Natural female young-adult voice with prosody & emotional modulation (pitch, speed, pauses).
 * - Conversational interjections and spontaneous cadence.
 * - Strict separation of Display Text vs Clean Spoken Audio (zero spoken emojis, markdown, symbols).
 * - Automatic continuous turn-taking loop.
 */
class SpeechManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsReady = false

    private val _characterState = MutableStateFlow(CharacterState.IDLE)
    val characterState: StateFlow<CharacterState> = _characterState

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _voiceRms = MutableStateFlow(0f)
    val voiceRms: StateFlow<Float> = _voiceRms

    // Continuous voice-to-voice conversation flag
    private val _isContinuousConversation = MutableStateFlow(true)
    val isContinuousConversation: StateFlow<Boolean> = _isContinuousConversation

    private var isManualStopped = false
    private var isCurrentlySpeaking = false

    var onSpeechRecognized: ((String) -> Unit)? = null
    var onSpeechError: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let { engine ->
                    applyNaturalFemaleVoice(engine, isHindi = false, emotion = "gentle")
                    isTtsReady = true
                }
            }
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isCurrentlySpeaking = true
                mainHandler.post {
                    _characterState.value = CharacterState.TALKING
                }
            }

            override fun onDone(utteranceId: String?) {
                isCurrentlySpeaking = false
                mainHandler.post {
                    _characterState.value = CharacterState.IDLE
                    // Automatic continuous voice turn-taking loop
                    if (_isContinuousConversation.value && !isManualStopped) {
                        mainHandler.postDelayed({
                            if (!isCurrentlySpeaking && !isManualStopped) {
                                startListeningInternal()
                            }
                        }, 280) // 280ms pause for natural conversational turn-taking
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isCurrentlySpeaking = false
                mainHandler.post {
                    _characterState.value = CharacterState.IDLE
                    if (_isContinuousConversation.value && !isManualStopped) {
                        mainHandler.postDelayed({ startListeningInternal() }, 400)
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                isCurrentlySpeaking = false
                mainHandler.post {
                    _characterState.value = CharacterState.IDLE
                    if (_isContinuousConversation.value && !isManualStopped) {
                        mainHandler.postDelayed({ startListeningInternal() }, 400)
                    }
                }
            }
        })
    }

    /**
     * Applies a natural, smooth, young-adult female voice with dynamic emotional prosody.
     * Modulates pitch and speech rate based on conversational emotion.
     */
    private fun applyNaturalFemaleVoice(engine: TextToSpeech, isHindi: Boolean, emotion: String) {
        try {
            val targetLocale = if (isHindi) Locale("hi", "IN") else Locale("en", "IN")
            val langResult = engine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }

            // Select best natural female neural voice from available engine voices
            val availableVoices = engine.voices
            if (!availableVoices.isNullOrEmpty()) {
                val preferredVoice: Voice? = if (isHindi) {
                    availableVoices.firstOrNull { v ->
                        (v.locale.language.equals("hi", ignoreCase = true) || v.name.contains("hi", ignoreCase = true)) &&
                        (v.name.contains("female", ignoreCase = true) || v.name.contains("hie", ignoreCase = true) || v.name.contains("network", ignoreCase = true))
                    } ?: availableVoices.firstOrNull { it.locale.language.equals("hi", ignoreCase = true) }
                } else {
                    availableVoices.firstOrNull { v ->
                        (v.locale.language.equals("en", ignoreCase = true)) &&
                        (v.name.contains("female", ignoreCase = true) || v.name.contains("ene", ignoreCase = true) || v.name.contains("sfg", ignoreCase = true) || v.name.contains("iol", ignoreCase = true))
                    } ?: availableVoices.firstOrNull { it.name.contains("female", ignoreCase = true) }
                }

                if (preferredVoice != null) {
                    engine.voice = preferredVoice
                }
            }

            // Dynamic Pitch & Speed Modulation based on Emotion & Conversational Context
            val (pitch, speed) = getProsodyForEmotion(emotion)
            engine.setPitch(pitch)
            engine.setSpeechRate(speed)

        } catch (e: Exception) {
            Log.w("SpeechManager", "Voice tuning fallback: ${e.message}")
        }
    }

    /**
     * Maps conversational emotion to natural pitch and speech rate parameters:
     * - EXCITED / HAPPY: Higher energy, slightly elevated pitch, lively pace
     * - PLAYFUL: Melodic variation, cheerful
     * - CURIOUS / QUESTION: Inquisitive upward pitch tilt
     * - CALM / CARING / CONCERNED: Softer, intimate, slower pacing
     * - SERIOUS / FOCUSED: Grounded, clear, steady
     * - GENTLE / NORMAL: Warm, smooth, relaxed young woman
     */
    private fun getProsodyForEmotion(emotion: String): Pair<Float, Float> {
        return when (emotion.lowercase()) {
            "excited", "surprise" -> Pair(1.18f, 1.05f)
            "happy" -> Pair(1.14f, 1.02f)
            "playful" -> Pair(1.12f, 1.01f)
            "curious", "question" -> Pair(1.15f, 0.98f)
            "caring", "concerned", "calm", "supportive" -> Pair(1.02f, 0.90f)
            "serious", "focused" -> Pair(1.04f, 0.95f)
            else -> Pair(1.08f, 0.96f) // Sweet, youthful, feminine baseline
        }
    }

    private fun isTextHindi(text: String): Boolean {
        // Check for Devanagari script characters (\u0900-\u097F)
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) return true

        // Common phonetic Hindi / Hinglish keywords
        val lower = text.lowercase()
        val hindiWords = listOf(
            "karo", "kijiye", "hai", "hain", "hoon", "nahi", "kya", "kaise", "kahan", "batao",
            "kholo", "chalu", "band", "lagao", "sunao", "mera", "meri", "aap", "tum", "shukriya",
            "namaste", "dhanyawad", "accha", "theek", "bilkul", "kaise ho", "kya chal raha", "chalo",
            "bataiye", "bolo", "haan", "haanji", "achaa", "sachi", "boliye", "tumse", "rahi"
        )
        return hindiWords.any { lower.contains(it) }
    }

    fun setState(state: CharacterState) {
        _characterState.value = state
    }

    fun setContinuousConversation(enabled: Boolean) {
        _isContinuousConversation.value = enabled
        if (!enabled) {
            stopListening()
        }
    }

    /**
     * Prepares clean audio speech text from raw or display text:
     * - Strips all emojis and pictographs (CRITICAL: Emojis are never spoken).
     * - Strips markdown symbols (**, *, #, `, ~, etc.).
     * - Strips internal action tags ([ACTION: ...]).
     * - Formats pauses naturally for smooth prosody without stuttering.
     */
    fun sanitizeForSpeech(rawText: String): String {
        return rawText
            // 1. Remove internal action tags
            .replace(Regex("\\[ACTION:.*?\\]", RegexOption.IGNORE_CASE), "")
            // 2. Remove markdown formatting
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("\\*(.*?)\\*"), "$1")
            .replace(Regex("`{1,3}.*?`{1,3}"), "")
            .replace(Regex("#+\\s*"), "")
            .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
            .replace(Regex("~~(.*?)~~"), "$1")
            .replace(Regex("^[\\s*•\\-]+\\s*", RegexOption.MULTILINE), "")
            // 3. Remove URLs
            .replace(Regex("https?://\\S+"), "link")
            .replace(Regex("www\\.\\S+"), "website")
            // 4. Remove ALL Emoji unicode ranges and symbols
            .replace(Regex("[\\p{So}\\p{Cn}\\p{Cs}\\p{Sk}]"), "")
            .replace(Regex("[\uD83C-\uDBFF\uDC00-\uDFFF]+"), "")
            .replace(Regex("[\u2600-\u27BF]"), "")
            .replace(Regex("[\uE000-\uF8FF]"), "")
            // 5. Clean quotation marks and brackets
            .replace(Regex("[\"“”'’]"), "")
            // 6. Natural pause tuning: ensure clean conversational rhythm
            .replace(Regex("\\.{2,}"), "...")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Speaks the given text with natural young woman delivery and emotional prosody.
     */
    fun speak(text: String, emotion: String = "gentle") {
        if (!isTtsReady || text.isBlank()) return
        stopListeningInternal()

        tts?.let { engine ->
            val isHindi = isTextHindi(text)
            applyNaturalFemaleVoice(engine, isHindi, emotion)

            val cleanSpeechText = sanitizeForSpeech(text)
            if (cleanSpeechText.isBlank()) return

            val utteranceId = "hope_utterance_${System.currentTimeMillis()}"
            val params = Bundle()
            engine.speak(cleanSpeechText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        isCurrentlySpeaking = false
        if (_characterState.value == CharacterState.TALKING) {
            _characterState.value = CharacterState.IDLE
        }
    }

    fun startListening() {
        isManualStopped = false
        startListeningInternal()
    }

    private fun startListeningInternal() {
        mainHandler.post {
            if (isCurrentlySpeaking) {
                return@post
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onSpeechError?.invoke("Speech recognition is not available on this device.")
                return@post
            }

            try {
                speechRecognizer?.destroy()
            } catch (e: Exception) {
                // Ignore cleanup error
            }

            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _characterState.value = CharacterState.LISTENING
                    }

                    override fun onBeginningOfSpeech() {
                        _characterState.value = CharacterState.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _voiceRms.value = (rmsdB.coerceIn(0f, 10f) / 10f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _characterState.value = CharacterState.THINKING
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _characterState.value = CharacterState.IDLE

                        val isRecoverableTimeout = (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                                error == SpeechRecognizer.ERROR_CLIENT)

                        // In continuous voice conversation mode, automatically re-listen seamlessly
                        if (_isContinuousConversation.value && !isManualStopped && !isCurrentlySpeaking && isRecoverableTimeout) {
                            mainHandler.postDelayed({
                                if (!isManualStopped && !isCurrentlySpeaking) {
                                    startListeningInternal()
                                }
                            }, 400)
                        } else {
                            val errorMessage = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "Listening for your voice... (Aapki aawaz sun rahi hoon)"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening paused."
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                                else -> "Speech recognition error ($error)"
                            }
                            onSpeechError?.invoke(errorMessage)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        if (text.isNotBlank()) {
                            _recognizedText.value = text
                            _characterState.value = CharacterState.THINKING
                            onSpeechRecognized?.invoke(text)
                        } else {
                            if (_isContinuousConversation.value && !isManualStopped && !isCurrentlySpeaking) {
                                mainHandler.postDelayed({ startListeningInternal() }, 400)
                            } else {
                                _characterState.value = CharacterState.IDLE
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        if (text.isNotBlank()) {
                            _recognizedText.value = text
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            // Multilingual Intent configured for Hindi & English recognition
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("hi-IN", "en-IN", "en-US"))
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            try {
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _isListening.value = false
                _characterState.value = CharacterState.IDLE
                onSpeechError?.invoke("Failed to start voice recognition: ${e.message}")
            }
        }
    }

    private fun stopListeningInternal() {
        mainHandler.post {
            _isListening.value = false
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                // Ignore
            }
            if (_characterState.value == CharacterState.LISTENING) {
                _characterState.value = CharacterState.IDLE
            }
        }
    }

    fun stopListening() {
        isManualStopped = true
        stopListeningInternal()
    }

    fun shutdown() {
        isManualStopped = true
        tts?.stop()
        tts?.shutdown()
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // Ignore
        }
    }
}
