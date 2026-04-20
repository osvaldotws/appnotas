package com.example.notetakingapp.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.notetakingapp.R
import java.util.Locale

/**
 * Enhanced Helper class for Voice-to-Text conversion with advanced features
 */
class VoiceToTextHelper private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: VoiceToTextHelper? = null

        fun getInstance(context: Context): VoiceToTextHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: VoiceToTextHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        private const val TAG = "VoiceToTextHelper"
        const val REQUEST_CODE_SPEECH_INPUT = 1001
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var onResultCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null
    private var onPartialResultCallback: ((String) -> Unit)? = null
    private var confidenceThreshold = 0.5f // Minimum confidence to accept result
    private var recognitionResults = mutableListOf<String>()

    /**
     * Initialize speech recognizer with enhanced settings
     */
    fun initialize() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.w(TAG, "Speech recognition not available on this device")
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    Log.d(TAG, "Ready for speech")
                    isListening = true
                }

                override fun onBeginningOfSpeech() {
                    Log.d(TAG, "Speech started")
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Audio level changed - can be used for visual feedback
                }

                override fun onBufferReceived(buffer: ByteArray?) {
                    // Partial audio data received
                }

                override fun onEndOfSpeech() {
                    Log.d(TAG, "Speech ended")
                    isListening = false
                }

                override fun onError(error: Int) {
                    val errorMessage = getErrorMessage(error)
                    Log.e(TAG, "Speech recognition error: $errorMessage")
                    isListening = false
                    onErrorCallback?.invoke(errorMessage)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val confidenceScores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)

                    if (!matches.isNullOrEmpty()) {
                        // Filter by confidence if scores are available
                        val bestResult = if (confidenceScores != null && confidenceScores.isNotEmpty()) {
                            val bestIndex = confidenceScores.indices.maxByOrNull { confidenceScores[it] } ?: 0
                            if (confidenceScores[bestIndex] >= confidenceThreshold) {
                                matches[bestIndex]
                            } else {
                                Log.w(TAG, "Confidence too low: ${confidenceScores[bestIndex]}")
                                null
                            }
                        } else {
                            matches[0] // No confidence scores, use first result
                        }

                        if (bestResult != null) {
                            recognitionResults.add(bestResult)
                            Log.d(TAG, "Recognized: $bestResult")
                            onResultCallback?.invoke(bestResult)
                        } else {
                            onErrorCallback?.invoke("Low confidence in recognition result")
                        }
                    }
                    isListening = false
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val partialText = matches[0]
                        Log.d(TAG, "Partial result: $partialText")
                        onPartialResultCallback?.invoke(partialText)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {
                    // Reserved for future events
                }
            })
        }
    }

    /**
     * Start listening for speech input with enhanced options
     */
    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onPartialResult: ((String) -> Unit)? = null,
        language: String = Locale.getDefault().language,
        preferOffline: Boolean = false
    ) {
        if (speechRecognizer == null) {
            initialize()
        }

        if (speechRecognizer == null) {
            onError(context.getString(R.string.speech_recognition_not_available))
            return
        }

        if (isListening) {
            stopListening()
        }

        onResultCallback = onResult
        onErrorCallback = onError
        onPartialResultCallback = onPartialResult

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5) // Get multiple candidates

            // Prefer offline recognition if available (faster, more private)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }

            // Enable punctuation (on supported devices)
            putExtra("android.speech.extra.GET_AUDIO_FORMAT", "audio/pcm")
        }

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting speech recognition", e)
            onError(e.message ?: "Unknown error")
        }
    }

    /**
     * Start continuous listening mode (automatically restarts after each result)
     */
    fun startContinuousListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        language: String = Locale.getDefault().language
    ) {
        val wrappedOnResult: (String) -> Unit = { text ->
            onResult(text)
            // Automatically restart listening after a short delay
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (isCurrentlyListening()) {
                    startContinuousListening(onResult, onError, language)
                }
            }, 500)
        }

        startListening(wrappedOnResult, onError, language = language)
    }

    /**
     * Stop listening
     */
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
            Log.d(TAG, "Stopped listening")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping speech recognition", e)
        }
    }

    /**
     * Cancel speech recognition
     */
    fun cancel() {
        try {
            speechRecognizer?.cancel()
            isListening = false
            Log.d(TAG, "Cancelled speech recognition")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling speech recognition", e)
        }
    }

    /**
     * Check if currently listening
     */
    fun isCurrentlyListening(): Boolean {
        return isListening
    }

    /**
     * Create intent for activity-based speech recognition
     */
    fun createSpeechInputIntent(language: String = Locale.getDefault().language): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
    }

    /**
     * Process result from activity-based speech recognition
     */
    fun processActivityResult(requestCode: Int, resultCode: Int, data: Intent?): String? {
        if (requestCode == REQUEST_CODE_SPEECH_INPUT && resultCode == Activity.RESULT_OK) {
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val result = matches[0]
                recognitionResults.add(result)
                return result
            }
        }
        return null
    }

    /**
     * Get all recognized results from current session
     */
    fun getSessionResults(): List<String> {
        return recognitionResults.toList()
    }

    /**
     * Clear session results
     */
    fun clearSessionResults() {
        recognitionResults.clear()
    }

    /**
     * Set minimum confidence threshold (0.0 to 1.0)
     */
    fun setConfidenceThreshold(threshold: Float) {
        confidenceThreshold = threshold.coerceIn(0.0f, 1.0f)
    }

    /**
     * Check if speech recognition is available
     */
    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    /**
     * Get list of supported languages
     */
    fun getSupportedLanguages(): List<LanguageInfo> {
        return listOf(
            LanguageInfo("en-US", "English (US)"),
            LanguageInfo("en-GB", "English (UK)"),
            LanguageInfo("es-ES", "Spanish"),
            LanguageInfo("fr-FR", "French"),
            LanguageInfo("de-DE", "German"),
            LanguageInfo("it-IT", "Italian"),
            LanguageInfo("pt-BR", "Portuguese (Brazil)"),
            LanguageInfo("zh-CN", "Chinese (Simplified)"),
            LanguageInfo("ja-JP", "Japanese"),
            LanguageInfo("ko-KR", "Korean"),
            LanguageInfo("ru-RU", "Russian"),
            LanguageInfo("ar-SA", "Arabic"),
            LanguageInfo("hi-IN", "Hindi"),
            LanguageInfo("nl-NL", "Dutch"),
            LanguageInfo("pl-PL", "Polish"),
            LanguageInfo("tr-TR", "Turkish")
        )
    }

    /**
     * Get human-readable error message
     */
    private fun getErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> context.getString(R.string.audio_recording_error)
            SpeechRecognizer.ERROR_CLIENT -> context.getString(R.string.client_error)
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions. Please grant microphone permission."
            SpeechRecognizer.ERROR_NETWORK -> context.getString(R.string.network_error_toast)
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match. Try speaking more clearly."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input. Please try again."
            else -> "Unknown error (code: $error)"
        }
    }

    /**
     * Release resources
     */
    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            isListening = false
            onResultCallback = null
            onErrorCallback = null
            onPartialResultCallback = null
            recognitionResults.clear()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing resources", e)
        }
    }

    data class LanguageInfo(
        val code: String,
        val name: String
    )
}
