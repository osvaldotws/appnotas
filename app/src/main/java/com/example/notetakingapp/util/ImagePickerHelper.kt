package com.example.notetakingapp.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for picking and handling images from gallery or camera
 */
class ImagePickerHelper(private val context: Context) {

    private var currentPhotoPath: String? = null

    /**
     * Create intent to pick image from gallery
     */
    fun createGalleryIntent(): Intent {
        return Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/*"
        }
    }

    /**
     * Create intent to capture photo from camera
     */
    fun createCameraIntent(activity: Activity): Intent {
        val photoFile = createImageFile()
        return Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, Uri.fromFile(photoFile))
        }
    }

    /**
     * Create a temporary image file for camera capture
     */
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            currentPhotoPath = absolutePath
        }
    }

    /**
     * Get the current photo path (for camera captures)
     */
    fun getCurrentPhotoPath(): String? = currentPhotoPath

    /**
     * Save image URI to app's internal storage and return the local URI
     */
    fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "IMG_${timeStamp}.jpg"
            val file = File(context.filesDir, "attachments/$fileName")

            // Create parent directory if it doesn't exist
            file.parentFile?.mkdirs()

            val outputStream = FileOutputStream(file)
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generate thumbnail for an image
     */
    fun generateThumbnail(imagePath: String, maxWidth: Int = 200, maxHeight: Int = 200): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(imagePath, options)

            // Calculate sample size
            val (height, width) = options.outHeight to options.outWidth
            var inSampleSize = 1

            if (height > maxHeight || width > maxWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2

                while ((halfHeight / inSampleSize) >= maxHeight &&
                    (halfWidth / inSampleSize) >= maxWidth) {
                    inSampleSize *= 2
                }
            }

            // Decode bitmap with sample size
            options.inJustDecodeBounds = false
            options.inSampleSize = inSampleSize

            BitmapFactory.decodeFile(imagePath, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Get file size in bytes
     */
    fun getFileSize(filePath: String): Long {
        return try {
            File(filePath).length()
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Get MIME type from file path
     */
    fun getMimeType(filePath: String): String {
        return when {
            filePath.endsWith(".jpg", ignoreCase = true) || filePath.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            filePath.endsWith(".png", ignoreCase = true) -> "image/png"
            filePath.endsWith(".gif", ignoreCase = true) -> "image/gif"
            filePath.endsWith(".webp", ignoreCase = true) -> "image/webp"
            else -> "image/*"
        }
    }

    /**
     * Delete an attachment file
     */
    fun deleteAttachment(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Contract for picking image from gallery
     */
    val galleryLauncher = ActivityResultContracts.StartActivityForResult()

    /**
     * Contract for capturing image from camera
     */
    val cameraLauncher = ActivityResultContracts.StartActivityForResult()
}
