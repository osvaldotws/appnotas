package com.example.notetakingapp.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.nio.charset.Charset

/**
 * Helper class for per-note encryption using Android Keystore
 */
class NoteEncryptionHelper private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: NoteEncryptionHelper? = null

        fun getInstance(context: Context): NoteEncryptionHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NoteEncryptionHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        private const val TAG = "NoteEncryptionHelper"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "note_encryption_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128
    }

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }
    }

    /**
     * Get or create the encryption key
     */
    private fun getOrCreateKey(): SecretKey {
        // Check if key already exists
        keyStore.getKey(KEY_ALIAS, null)?.let {
            return it as SecretKey
        }

        // Generate new key
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).apply {
            setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            setKeySize(256)
            setUserAuthenticationRequired(false) // Can be enabled for biometric auth
        }.build()

        keyGenerator.init(keyGenParameterSpec)
        return keyGenerator.generateKey()
    }

    /**
     * Encrypt note content
     * @param plaintext The plain text content to encrypt
     * @return Base64 encoded encrypted data (IV + ciphertext + tag)
     */
    fun encryptContent(plaintext: String): String? {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())

            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

            // Combine IV + ciphertext
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)

            // Encode to Base64 for storage
            Base64.encodeToString(combined, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e(TAG, "Error encrypting content", e)
            null
        }
    }

    /**
     * Decrypt note content
     * @param encryptedBase64 Base64 encoded encrypted data
     * @return Decrypted plain text, or null if decryption fails
     */
    fun decryptContent(encryptedBase64: String): String? {
        return try {
            // Decode from Base64
            val combined = Base64.decode(encryptedBase64, Base64.DEFAULT)

            // Extract IV and ciphertext
            val iv = ByteArray(GCM_IV_LENGTH)
            val ciphertext = ByteArray(combined.size - GCM_IV_LENGTH)
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH)
            System.arraycopy(combined, GCM_IV_LENGTH, ciphertext, 0, ciphertext.size)

            // Initialize cipher for decryption
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val gcmParameterSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), gcmParameterSpec)

            // Decrypt
            val plaintext = cipher.doFinal(ciphertext)
            String(plaintext, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Error decrypting content", e)
            null
        }
    }

    /**
     * Check if content is encrypted (simple heuristic)
     */
    fun isEncrypted(content: String): Boolean {
        // Encrypted content will be Base64 encoded and typically longer than original
        // This is a simple check - more robust validation could be added
        return try {
            val decoded = Base64.decode(content, Base64.DEFAULT)
            decoded.size > GCM_IV_LENGTH // Must have at least IV
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Encrypt note title and content together
     */
    fun encryptNote(title: String, content: String): EncryptedNoteData? {
        val encryptedTitle = encryptContent(title) ?: return null
        val encryptedContent = encryptContent(content) ?: return null

        return EncryptedNoteData(
            encryptedTitle = encryptedTitle,
            encryptedContent = encryptedContent
        )
    }

    /**
     * Decrypt note title and content
     */
    fun decryptNote(encryptedTitle: String, encryptedContent: String): DecryptedNoteData? {
        val decryptedTitle = decryptContent(encryptedTitle) ?: return null
        val decryptedContent = decryptContent(encryptedContent) ?: return null

        return DecryptedNoteData(
            title = decryptedTitle,
            content = decryptedContent
        )
    }

    /**
     * Delete the encryption key (WARNING: This will make all encrypted notes inaccessible!)
     */
    fun deleteKey() {
        try {
            keyStore.deleteEntry(KEY_ALIAS)
            Log.w(TAG, "Encryption key deleted! All encrypted data is now inaccessible!")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting key", e)
        }
    }

    /**
     * Check if encryption key exists
     */
    fun hasEncryptionKey(): Boolean {
        return try {
            keyStore.containsAlias(KEY_ALIAS)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Data class for encrypted note data
     */
    data class EncryptedNoteData(
        val encryptedTitle: String,
        val encryptedContent: String
    )

    /**
     * Data class for decrypted note data
     */
    data class DecryptedNoteData(
        val title: String,
        val content: String
    )
}
