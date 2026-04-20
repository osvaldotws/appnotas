package com.example.notetakingapp.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Helper class for AI service integrations (Gemini, OpenAI, Qwen, DeepSeek)
 */
class AIServiceHelper private constructor(private val context: Context) {

    companion object {
        private const val TAG = "AIServiceHelper"
        
        @Volatile
        private var INSTANCE: AIServiceHelper? = null

        fun getInstance(context: Context): AIServiceHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AIServiceHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        // API Endpoints
        const val GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent"
        const val OPENAI_API_URL = "https://api.openai.com/v1/chat/completions"
        const val QWEN_API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation"
        const val DEEPSEEK_API_URL = "https://api.deepseek.com/v1/chat/completions"

        // Content type
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val preferencesManager = PreferencesManager.getInstance(context)

    /**
     * Generate tags for a note using AI
     */
    suspend fun generateTags(noteTitle: String, noteContent: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()
            val prompt = "Generate 3-5 relevant tags for the following note. Return only comma-separated tags without any explanation.\n\nTitle: $noteTitle\nContent: $noteContent"

            val response = when (provider) {
                "gemini" -> callGeminiAPI(prompt)
                "openai" -> callOpenAIAPI(prompt)
                "qwen" -> callQwenAPI(prompt)
                "deepseek" -> callDeepSeekAPI(prompt)
                else -> callGeminiAPI(prompt)
            }

            response?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Suggest a category for a note using AI
     */
    suspend fun suggestCategory(noteTitle: String, noteContent: String): String? = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()
            val prompt = "Suggest one category for the following note. Return only the category name without any explanation.\n\nTitle: $noteTitle\nContent: $noteContent"

            when (provider) {
                "gemini" -> callGeminiAPI(prompt)
                "openai" -> callOpenAIAPI(prompt)
                "qwen" -> callQwenAPI(prompt)
                "deepseek" -> callDeepSeekAPI(prompt)
                else -> callGeminiAPI(prompt)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generate a summary of a note using AI
     */
    suspend fun generateSummary(noteTitle: String, noteContent: String): String? = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()
            val prompt = "Summarize the following note in 2-3 sentences:\n\nTitle: $noteTitle\nContent: $noteContent"

            when (provider) {
                "gemini" -> callGeminiAPI(prompt)
                "openai" -> callOpenAIAPI(prompt)
                "qwen" -> callQwenAPI(prompt)
                "deepseek" -> callDeepSeekAPI(prompt)
                else -> callGeminiAPI(prompt)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Convert speech to text using AI-powered transcription
     * Supports multiple languages and provides enhanced accuracy
     */
    suspend fun speechToText(audioData: ByteArray, language: String = "en-US"): String? = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()

            // For speech-to-text, we'll use OpenAI's Whisper API or similar
            // This is a simplified implementation - in production you'd upload the audio file
            when (provider) {
                "openai" -> transcribeWithOpenAI(audioData, language)
                "gemini" -> transcribeWithGemini(audioData, language)
                else -> {
                    // Default to basic implementation
                    Log.w(TAG, "Speech-to-text not fully supported for provider: $provider")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in speech-to-text", e)
            null
        }
    }

    /**
     * Extract text from image using OCR + AI enhancement for better accuracy
     */
    suspend fun extractTextFromImage(imageData: ByteArray): String? = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()

            // Use AI to enhance OCR results
            when (provider) {
                "gemini" -> enhanceOCRWithGemini(imageData)
                "openai" -> enhanceOCRWithOpenAI(imageData)
                else -> {
                    Log.w(TAG, "OCR enhancement not available for provider: $provider")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in OCR enhancement", e)
            null
        }
    }

    /**
     * Enhance and clean up OCR text using AI
     * @param ocrText Raw text from ML Kit OCR
     * @return Enhanced and formatted text
     */
    suspend fun enhanceOCRText(ocrText: String): String? = withContext(Dispatchers.IO) {
        try {
            val provider = preferencesManager.getAiProvider()
            val prompt = """
                Please clean up and format the following OCR-extracted text.
                Fix any recognition errors, improve formatting, and preserve the original meaning.
                Return only the cleaned text without explanations.

                OCR Text:
                $ocrText
            """.trimIndent()

            when (provider) {
                "gemini" -> callGeminiAPI(prompt)
                "openai" -> callOpenAIAPI(prompt)
                "qwen" -> callQwenAPI(prompt)
                "deepseek" -> callDeepSeekAPI(prompt)
                else -> callGeminiAPI(prompt)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error enhancing OCR text", e)
            null
        }
    }

    /**
     * Transcribe audio using OpenAI API (Whisper)
     * Implements full Whisper API integration with multipart form data upload
     */
    private suspend fun transcribeWithOpenAI(audioData: ByteArray, language: String): String? {
        val apiKey = preferencesManager.getOpenaiApiKey()
        if (apiKey.isEmpty()) {
            Log.w(TAG, "OpenAI API key not configured")
            return null
        }

        return try {
            // Create temporary audio file
            val tempFile = File.createTempFile("audio_", ".m4a", context.cacheDir)
            FileOutputStream(tempFile).use { it.write(audioData) }

            // Build multipart form data request for Whisper API
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", tempFile.name,
                    audioData.toRequestBody("audio/mpeg".toMediaType()))
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("language", language.split("-")[0]) // Extract language code (e.g., "en" from "en-US")
                .addFormDataPart("response_format", "text")
                .build()

            val request = Request.Builder()
                .url("https://api.openai.com/v1/audio/transcriptions")
                .addHeader("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()

            val result = executeRequest(request) { response ->
                // Whisper returns plain text when response_format is "text"
                response.trim()
            }

            // Clean up temp file
            tempFile.delete()

            Log.d(TAG, "OpenAI Whisper transcription successful: ${result?.length ?: 0} characters")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in OpenAI Whisper transcription", e)
            null
        }
    }

    /**
     * Transcribe audio using Google Gemini API
     * Implements Gemini 1.5 Pro audio transcription with base64 encoding
     */
    private suspend fun transcribeWithGemini(audioData: ByteArray, language: String): String? {
        val apiKey = preferencesManager.getGeminiApiKey()
        if (apiKey.isEmpty()) {
            Log.w(TAG, "Gemini API key not configured")
            return null
        }

        return try {
            // Encode audio as base64
            val base64Audio = Base64.getEncoder().encodeToString(audioData)

            // Detect mime type from audio data
            val mimeType = detectAudioMimeType(audioData)

            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-pro:generateContent?key=$apiKey"

            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            // Text instruction
                            put(JSONObject().apply {
                                put("text", "Transcribe the following audio to text. Language: $language. Return only the transcription without any additional text.")
                            })
                            // Audio data as inline data
                            put(JSONObject().apply {
                                put("inline_data", JSONObject().apply {
                                    put("mime_type", mimeType)
                                    put("data", base64Audio)
                                })
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 8192)
                })
            }

            val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val result = executeRequest(request) { response ->
                val jsonResponse = JSONObject(response)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val content = candidates.getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                    content.trim()
                } else {
                    null
                }
            }

            Log.d(TAG, "Gemini transcription successful: ${result?.length ?: 0} characters")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in Gemini transcription", e)
            null
        }
    }

    /**
     * Enhance OCR using Gemini's vision capabilities
     * Implements full Gemini Pro Vision for image text extraction
     */
    private suspend fun enhanceOCRWithGemini(imageData: ByteArray): String? {
        val apiKey = preferencesManager.getGeminiApiKey()
        if (apiKey.isEmpty()) return null

        return try {
            // Encode image as base64
            val base64Image = Base64.getEncoder().encodeToString(imageData)

            // Detect image mime type
            val mimeType = detectImageMimeType(imageData)

            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-pro:generateContent?key=$apiKey"

            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            // Text instruction
                            put(JSONObject().apply {
                                put("text", "Extract all text from this image. Preserve the original formatting, layout, and structure as much as possible. Return only the extracted text without any additional commentary or explanation.")
                            })
                            // Image data as inline data
                            put(JSONObject().apply {
                                put("inline_data", JSONObject().apply {
                                    put("mime_type", mimeType)
                                    put("data", base64Image)
                                })
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.1)
                    put("maxOutputTokens", 8192)
                })
            }

            val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val result = executeRequest(request) { response ->
                val jsonResponse = JSONObject(response)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val content = candidates.getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                    content.trim()
                } else {
                    null
                }
            }

            Log.d(TAG, "Gemini OCR successful: ${result?.length ?: 0} characters")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in Gemini OCR", e)
            null
        }
    }

    /**
     * Enhance OCR using OpenAI's GPT-4 Vision
     * Implements full GPT-4 Vision for image text extraction
     */
    private suspend fun enhanceOCRWithOpenAI(imageData: ByteArray): String? {
        val apiKey = preferencesManager.getOpenaiApiKey()
        if (apiKey.isEmpty()) return null

        return try {
            // Encode image as base64
            val base64Image = Base64.getEncoder().encodeToString(imageData)

            // Detect image mime type
            val mimeType = detectImageMimeType(imageData)

            val jsonBody = JSONObject().apply {
                put("model", "gpt-4o")
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", JSONArray().apply {
                            // Text instruction
                            put(JSONObject().apply {
                                put("type", "text")
                                put("text", "Extract all text from this image. Preserve the original formatting, layout, and structure as much as possible. Return only the extracted text without any additional commentary or explanation.")
                            })
                            // Image data
                            put(JSONObject().apply {
                                put("type", "image_url")
                                put("image_url", JSONObject().apply {
                                    put("url", "data:$mimeType;base64,$base64Image")
                                })
                            })
                        })
                    })
                })
                put("max_tokens", 4096)
            }

            val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(OPENAI_API_URL)
                .post(requestBody)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .build()

            val result = executeRequest(request) { response ->
                val jsonResponse = JSONObject(response)
                val choices = jsonResponse.getJSONArray("choices")
                if (choices.length() > 0) {
                    choices.getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim()
                } else {
                    null
                }
            }

            Log.d(TAG, "OpenAI Vision OCR successful: ${result?.length ?: 0} characters")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in OpenAI Vision OCR", e)
            null
        }
    }

    /**
     * Helper function to detect audio MIME type from byte array
     */
    private fun detectAudioMimeType(audioData: ByteArray): String {
        return when {
            audioData.size > 4 && audioData[0] == 0x49.toByte() && audioData[1] == 0x44.toByte() &&
            audioData[2] == 0x33.toByte() -> "audio/mp3" // ID3 tag (MP3)
            audioData.size > 4 && audioData[0] == 0xFF.toByte() && (audioData[1].toInt() and 0xE0) == 0xE0 -> "audio/mp3" // MP3 frame sync
            audioData.size > 8 && String(audioData.take(8).toByteArray()) == "\u0000\u0000\u0000 ftyp" -> "audio/mp4" // M4A/MP4
            audioData.size > 4 && String(audioData.take(4).toByteArray()) == "OggS" -> "audio/ogg" // OGG
            audioData.size > 4 && String(audioData.take(4).toByteArray()) == "fLaC" -> "audio/flac" // FLAC
            audioData.size > 16 && String(audioData.copyOfRange(8, 12)) == "WAVE" -> "audio/wav" // WAV
            else -> "audio/mpeg" // Default to MPEG audio
        }
    }

    /**
     * Helper function to detect image MIME type from byte array
     */
    private fun detectImageMimeType(imageData: ByteArray): String {
        return when {
            imageData.size > 2 && imageData[0] == 0xFF.toByte() && imageData[1] == 0xD8.toByte() -> "image/jpeg"
            imageData.size > 4 && imageData[0] == 0x89.toByte() && String(imageData.copyOfRange(1, 4)) == "PNG" -> "image/png"
            imageData.size > 4 && String(imageData.take(4).toByteArray()) == "GIF8" -> "image/gif"
            imageData.size > 4 && String(imageData.take(4).toByteArray()) == "RIFF" &&
            imageData.size > 12 && String(imageData.copyOfRange(8, 12)) == "WEBP" -> "image/webp"
            imageData.size > 2 && imageData[0] == 0x42.toByte() && imageData[1] == 0x4D.toByte() -> "image/bmp"
            else -> "image/jpeg" // Default to JPEG
        }
    }

    /**
     * Call Google Gemini API
     */
    private suspend fun callGeminiAPI(prompt: String): String? {
        val apiKey = preferencesManager.getGeminiApiKey()
        if (apiKey.isEmpty()) return null

        val url = "$GEMINI_API_URL?key=$apiKey"

        val jsonBody = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
        }

        val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        return executeRequest(request) { response ->
            val jsonResponse = JSONObject(response)
            val candidates = jsonResponse.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val content = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                content.trim()
            } else {
                null
            }
        }
    }

    /**
     * Call OpenAI ChatGPT API
     */
    private suspend fun callOpenAIAPI(prompt: String): String? {
        val apiKey = preferencesManager.getOpenaiApiKey()
        if (apiKey.isEmpty()) return null

        val jsonBody = JSONObject().apply {
            put("model", "gpt-3.5-turbo")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("max_tokens", 500)
            put("temperature", 0.7)
        }

        val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(OPENAI_API_URL)
            .post(requestBody)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .build()

        return executeRequest(request) { response ->
            val jsonResponse = JSONObject(response)
            val choices = jsonResponse.getJSONArray("choices")
            if (choices.length() > 0) {
                choices.getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            } else {
                null
            }
        }
    }

    /**
     * Call Alibaba Qwen API
     */
    private suspend fun callQwenAPI(prompt: String): String? {
        val apiKey = preferencesManager.getQwenApiKey()
        if (apiKey.isEmpty()) return null

        val jsonBody = JSONObject().apply {
            put("model", "qwen-turbo")
            put("input", JSONObject().apply {
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            })
            put("parameters", JSONObject().apply {
                put("result_format", "text")
            })
        }

        val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(QWEN_API_URL)
            .post(requestBody)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .build()

        return executeRequest(request) { response ->
            val jsonResponse = JSONObject(response)
            val output = jsonResponse.getJSONObject("output")
            output.getString("text").trim()
        }
    }

    /**
     * Call DeepSeek API
     */
    private suspend fun callDeepSeekAPI(prompt: String): String? {
        val apiKey = preferencesManager.getDeepseekApiKey()
        if (apiKey.isEmpty()) return null

        val jsonBody = JSONObject().apply {
            put("model", "deepseek-chat")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("max_tokens", 500)
            put("temperature", 0.7)
        }

        val requestBody = jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(DEEPSEEK_API_URL)
            .post(requestBody)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .build()

        return executeRequest(request) { response ->
            val jsonResponse = JSONObject(response)
            val choices = jsonResponse.getJSONArray("choices")
            if (choices.length() > 0) {
                choices.getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            } else {
                null
            }
        }
    }

    /**
     * Execute HTTP request and parse response
     */
    private suspend fun executeRequest(
        request: Request,
        parseResponse: (String) -> String?
    ): String? {
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    if (responseBody != null) {
                        parseResponse(responseBody)
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Test API connection
     */
    suspend fun testConnection(provider: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val result = when (provider) {
                "gemini" -> callGeminiAPI("Test")
                "openai" -> callOpenAIAPI("Test")
                "qwen" -> callQwenAPI("Test")
                "deepseek" -> callDeepSeekAPI("Test")
                else -> null
            }
            result != null
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Check if AI is configured
     */
    suspend fun isConfigured(): Boolean {
        val provider = preferencesManager.getAiProvider()
        return when (provider) {
            "gemini" -> preferencesManager.getGeminiApiKey().isNotEmpty()
            "openai" -> preferencesManager.getOpenaiApiKey().isNotEmpty()
            "qwen" -> preferencesManager.getQwenApiKey().isNotEmpty()
            "deepseek" -> preferencesManager.getDeepseekApiKey().isNotEmpty()
            else -> false
        }
    }
}
