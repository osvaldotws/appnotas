package com.example.notetakingapp.util

import android.util.Log
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Helper class for encrypting and decrypting data using AES-256-GCM
 * Provides secure encryption for exported notes
 */
object EncryptionHelper {

    private const val TAG = "EncryptionHelper"
    private const val AES_ALGORITHM = "AES"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE = 256 // AES-256
    private const val GCM_IV_LENGTH = 12 // 96 bits
    private const val GCM_TAG_LENGTH = 128 // Authentication tag length in bits
    private const val SALT_LENGTH = 16
    // OWASP recommends minimum 600,000 iterations for PBKDF2-SHA256 (as of 2024)
    private const val ITERATION_COUNT = 600000

    /**
     * Encrypts plaintext data using AES-256-GCM with a password-derived key
     *
     * @param plaintext The data to encrypt
     * @param password The password to derive the encryption key from
     * @return Encrypted data as byte array (salt + iv + ciphertext)
     */
    fun encrypt(plaintext: String, password: String): ByteArray? {
        return try {
            Log.d(TAG, "Starting encryption of ${plaintext.length} bytes")

            // Generate random salt
            val salt = ByteArray(SALT_LENGTH)
            SecureRandom().nextBytes(salt)

            // Derive key from password
            val secretKey = deriveKeyFromPassword(password, salt)

            // Initialize cipher for encryption
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)

            // Get IV (Initialization Vector)
            val iv = cipher.iv

            // Encrypt the data
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

            // Combine salt + iv + ciphertext
            val encryptedData = ByteArray(salt.size + iv.size + ciphertext.size)
            System.arraycopy(salt, 0, encryptedData, 0, salt.size)
            System.arraycopy(iv, 0, encryptedData, salt.size, iv.size)
            System.arraycopy(ciphertext, 0, encryptedData, salt.size + iv.size, ciphertext.size)

            Log.d(TAG, "Encryption successful: ${encryptedData.size} bytes")
            encryptedData
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed: ${e.message}", e)
            null
        }
    }

    /**
     * Decrypts encrypted data using AES-256-GCM with a password-derived key
     *
     * @param encryptedData The encrypted data (salt + iv + ciphertext)
     * @param password The password to derive the decryption key from
     * @return Decrypted plaintext string, or null if decryption fails
     */
    fun decrypt(encryptedData: ByteArray, password: String): String? {
        return try {
            Log.d(TAG, "Starting decryption of ${encryptedData.size} bytes")

            if (encryptedData.size < SALT_LENGTH + GCM_IV_LENGTH) {
                Log.e(TAG, "Encrypted data too short")
                return null
            }

            // Extract salt, iv, and ciphertext
            val salt = ByteArray(SALT_LENGTH)
            val iv = ByteArray(GCM_IV_LENGTH)
            val ciphertext = ByteArray(encryptedData.size - SALT_LENGTH - GCM_IV_LENGTH)

            System.arraycopy(encryptedData, 0, salt, 0, SALT_LENGTH)
            System.arraycopy(encryptedData, SALT_LENGTH, iv, 0, GCM_IV_LENGTH)
            System.arraycopy(
                encryptedData,
                SALT_LENGTH + GCM_IV_LENGTH,
                ciphertext,
                0,
                ciphertext.size
            )

            // Derive key from password
            val secretKey = deriveKeyFromPassword(password, salt)

            // Initialize cipher for decryption
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val parameterSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)

            // Decrypt the data
            val plaintext = cipher.doFinal(ciphertext)

            Log.d(TAG, "Decryption successful: ${plaintext.size} bytes")
            String(plaintext, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Decryption failed: ${e.message}", e)
            null
        }
    }

    /**
     * Encrypts plaintext and returns as Base64 encoded string for easier storage/transmission
     */
    fun encryptToBase64(plaintext: String, password: String): String? {
        val encryptedBytes = encrypt(plaintext, password)
        return encryptedBytes?.let { android.util.Base64.encodeToString(it, android.util.Base64.DEFAULT) }
    }

    /**
     * Decrypts Base64 encoded encrypted data
     */
    fun decryptFromBase64(base64Data: String, password: String): String? {
        val encryptedBytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
        return decrypt(encryptedBytes, password)
    }

    /**
     * Derives a 256-bit AES key from a password using PBKDF2
     */
    private fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATION_COUNT,
            KEY_SIZE
        )

        val keyFactory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = keyFactory.generateSecret(spec).encoded

        return SecretKeySpec(keyBytes, AES_ALGORITHM)
    }

    /**
     * Generates a random encryption key (for testing or when no password is provided)
     */
    fun generateRandomKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(AES_ALGORITHM)
        keyGenerator.init(KEY_SIZE)
        return keyGenerator.generateKey()
    }

    /**
     * Validates if a password can decrypt the given data (for password verification)
     */
    fun validatePassword(encryptedData: ByteArray, password: String): Boolean {
        return decrypt(encryptedData, password) != null
    }

    /**
     * Checks if data appears to be encrypted (improved heuristic)
     * Encrypted data should have at least salt + iv length and reasonable structure
     */
    fun isEncrypted(data: ByteArray): Boolean {
        // Basic size check
        if (data.size < (SALT_LENGTH + GCM_IV_LENGTH)) {
            return false
        }

        // Check if data looks like valid encrypted content (not plain text)
        // Encrypted data should have high entropy (random-looking bytes)
        val uniqueBytes = data.distinct().size
        val entropyRatio = uniqueBytes.toDouble() / data.size

        // Plain text typically has low entropy (< 0.3)
        // Encrypted data has high entropy (> 0.5)
        return entropyRatio > 0.4
    }

    /**
     * Checks if a string appears to be Base64 encoded encrypted data
     */
    fun isBase64Encrypted(base64String: String): Boolean {
        return try {
            val decoded = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT)
            isEncrypted(decoded)
        } catch (e: Exception) {
            false
        }
    }
}
