package com.example.notetakingapp.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Helper class for Optical Character Recognition (OCR) using ML Kit
 */
class OCRHelper private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: OCRHelper? = null

        fun getInstance(context: Context): OCRHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: OCRHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        private const val TAG = "OCRHelper"
    }

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Extract text from image URI
     */
    suspend fun extractTextFromUri(imageUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            // Load bitmap from URI
            val bitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, imageUri)
                ?: run {
                    Log.e(TAG, "Failed to load bitmap from URI")
                    return@withContext null
                }

            extractTextFromBitmap(bitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting text from URI", e)
            null
        }
    }

    /**
     * Extract text from Bitmap
     */
    suspend fun extractTextFromBitmap(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            // Create InputImage from bitmap
            val image = InputImage.fromBitmap(bitmap, 0)

            // Process the image
            val result = textRecognizer.process(image).await()

            // Extract text
            val text = result.text

            if (text.isNotEmpty()) {
                Log.d(TAG, "OCR successful, extracted ${text.length} characters")
                text
            } else {
                Log.w(TAG, "No text detected in image")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during text recognition", e)
            null
        }
    }

    /**
     * Extract text from image with AI enhancement for better accuracy
     * Combines ML Kit OCR with AI post-processing
     */
    suspend fun extractTextWithAIEnhancement(imageUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            // Step 1: Extract text using ML Kit OCR
            val rawText = extractTextFromUri(imageUri)
            if (rawText.isNullOrBlank()) {
                Log.w(TAG, "No text detected by ML Kit OCR")
                return@withContext null
            }

            Log.d(TAG, "Raw OCR text length: ${rawText.length} characters")

            // Step 2: Enhance with AI if available
            val aiHelper = AIServiceHelper.getInstance(context)
            val isAIConfigured = aiHelper.isConfigured()

            if (isAIConfigured) {
                Log.d(TAG, "Enhancing OCR text with AI")
                val enhancedText = aiHelper.enhanceOCRText(rawText)
                if (!enhancedText.isNullOrBlank()) {
                    Log.d(TAG, "AI enhancement successful")
                    return@withContext enhancedText
                } else {
                    Log.w(TAG, "AI enhancement failed, returning raw OCR text")
                }
            }

            // Fallback to raw OCR text
            rawText
        } catch (e: Exception) {
            Log.e(TAG, "Error in AI-enhanced OCR", e)
            null
        }
    }

    /**
     * Extract text from bitmap with AI enhancement
     */
    suspend fun extractTextFromBitmapWithAI(bitmap: android.graphics.Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            // Step 1: Extract text using ML Kit
            val rawText = extractTextFromBitmap(bitmap)
            if (rawText.isNullOrBlank()) {
                return@withContext null
            }

            // Step 2: Enhance with AI
            val aiHelper = AIServiceHelper.getInstance(context)
            if (aiHelper.isConfigured()) {
                aiHelper.enhanceOCRText(rawText) ?: rawText
            } else {
                rawText
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in bitmap OCR with AI", e)
            null
        }
    }

    /**
     * Extract and structure text from receipt or document
     * Returns structured data when possible
     */
    suspend fun extractStructuredData(imageUri: Uri): OCRResult? = withContext(Dispatchers.IO) {
        try {
            val text = extractTextWithAIEnhancement(imageUri) ?: return@withContext null

            // Try to detect document type and extract structured information
            val result = OCRResult(
                rawText = text,
                confidence = calculateConfidence(text),
                documentType = detectDocumentType(text),
                extractedFields = extractFields(text)
            )

            Log.d(TAG, "Structured extraction complete: ${result.documentType}")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error in structured extraction", e)
            null
        }
    }

    /**
     * Calculate confidence score for OCR result
     */
    private fun calculateConfidence(text: String): Float {
        var confidence = 0.8f // Base confidence

        // Reduce confidence for very short text
        if (text.length < 10) confidence -= 0.2f

        // Reduce confidence for text with many special characters
        val specialCharRatio = text.count { !it.isLetterOrDigit() && !it.isWhitespace() }.toFloat() / text.length
        if (specialCharRatio > 0.3) confidence -= 0.2f

        // Increase confidence for well-formatted text
        if (text.contains("\n")) confidence += 0.1f

        return confidence.coerceIn(0.0f, 1.0f)
    }

    /**
     * Detect the type of document
     */
    private fun detectDocumentType(text: String): DocumentType {
        val lowercaseText = text.lowercase()

        return when {
            lowercaseText.contains("receipt") || lowercaseText.contains("total") || lowercaseText.contains("amount") ->
                DocumentType.RECEIPT
            lowercaseText.contains("invoice") || lowercaseText.contains("bill") ->
                DocumentType.INVOICE
            lowercaseText.contains("address") || lowercaseText.contains("phone") ->
                DocumentType.CONTACT
            lowercaseText.contains("http://") || lowercaseText.contains("https://") ->
                DocumentType.URL
            text.lines().size > 5 ->
                DocumentType.DOCUMENT
            else ->
                DocumentType.GENERAL
        }
    }

    /**
     * Extract relevant fields based on document type
     */
    private fun extractFields(text: String): Map<String, String> {
        val fields = mutableMapOf<String, String>()

        // Extract email addresses
        val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        emailRegex.findAll(text).firstOrNull()?.let {
            fields["email"] = it.value
        }

        // Extract phone numbers
        val phoneRegex = Regex("\\b(?:\\+?\\d{1,3}[-.]?)?\\(?\\d{3}\\)?[-.]?\\d{3}[-.]?\\d{4}\\b")
        phoneRegex.findAll(text).firstOrNull()?.let {
            fields["phone"] = it.value
        }

        // Extract URLs
        val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")
        urlRegex.findAll(text).firstOrNull()?.let {
            fields["url"] = it.value
        }

        // Extract dates
        val dateRegex = Regex("\\b\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{2,4}\\b")
        dateRegex.findAll(text).firstOrNull()?.let {
            fields["date"] = it.value
        }

        return fields
    }

    /**
     * Result of OCR processing with metadata
     */
    data class OCRResult(
        val rawText: String,
        val confidence: Float,
        val documentType: DocumentType,
        val extractedFields: Map<String, String>
    )

    /**
     * Types of documents that can be detected
     */
    enum class DocumentType {
        RECEIPT, INVOICE, CONTACT, URL, DOCUMENT, GENERAL
    }

    /**
     * Check if OCR is available on this device
     */
    fun isOCRAvailable(): Boolean {
        return try {
            // Try to create a recognizer - if it fails, OCR is not available
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            true
        } catch (e: Exception) {
            Log.e(TAG, "OCR not available", e)
            false
        }
    }

    /**
     * Close the text recognizer to free resources
     */
    fun close() {
        try {
            textRecognizer.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing text recognizer", e)
        }
    }
}
