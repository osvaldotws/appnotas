package com.example.notetakingapp.util

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import com.example.notetakingapp.data.model.Category
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.Tag
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "NoteExportImport"

data class NoteExportData(
    val notes: List<Note>,
    val categories: List<Category>,
    val tags: List<Tag>,
    val exportDate: String,
    val version: String = "1.0"
)

enum class ExportFormat {
    JSON, PDF, TXT, HTML, MARKDOWN
}

object NoteExportImportHelper {

    private val gson = Gson()

    /**
     * Export notes WITHOUT encryption (for backward compatibility)
     */
    fun exportNotes(context: Context, uri: Uri, notes: List<Note>, categories: List<Category>, tags: List<Tag>): Boolean {
        return exportNotesEncrypted(context, uri, notes, categories, tags, null)
    }

    /**
     * Export notes with optional encryption
     * @param password If provided, encrypts the export with this password
     */
    fun exportNotesEncrypted(
        context: Context,
        uri: Uri,
        notes: List<Note>,
        categories: List<Category>,
        tags: List<Tag>,
        password: String?
    ): Boolean {
        return try {
            Log.d(TAG, "Starting export: ${notes.size} notes, ${categories.size} categories, ${tags.size} tags")
            if (password != null) {
                Log.d(TAG, "Export will be encrypted with password protection")
            }

            val exportData = NoteExportData(
                notes = notes,
                categories = categories,
                tags = tags,
                exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
                version = "2.0" // Updated version to indicate encryption support
            )

            val json = gson.toJson(exportData)
            Log.d(TAG, "JSON generated, size: ${json.length} bytes")

            // Encrypt if password is provided
            val outputBytes = if (password != null && password.isNotEmpty()) {
                val encrypted = EncryptionHelper.encrypt(json, password)
                if (encrypted == null) {
                    Log.e(TAG, "Encryption failed")
                    return false
                }
                Log.d(TAG, "Encrypted data size: ${encrypted.size} bytes")
                encrypted
            } else {
                json.toByteArray(Charsets.UTF_8)
            }

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(outputBytes)
                outputStream.flush()
                Log.d(TAG, "Successfully wrote ${outputBytes.size} bytes to file")
            } ?: run {
                Log.e(TAG, "Failed to open output stream for URI: $uri")
                return false
            }

            true
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting notes: ${e.message}", e)
            false
        }
    }

    /**
     * Import notes with automatic encryption detection
     */
    fun importNotes(context: Context, uri: Uri): NoteExportData? {
        return importNotesEncrypted(context, uri, null)
    }

    /**
     * Import notes with optional decryption
     * @param password If provided, attempts to decrypt the import
     */
    fun importNotesEncrypted(context: Context, uri: Uri, password: String?): NoteExportData? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val rawData = inputStream?.readBytes()

            if (rawData == null || rawData.isEmpty()) {
                Log.e(TAG, "Empty or null import file")
                return null
            }

            Log.d(TAG, "Read ${rawData.size} bytes from import file")

            // Try to detect if file is encrypted
            val isEncrypted = EncryptionHelper.isEncrypted(rawData)
            Log.d(TAG, "File appears to be ${if (isEncrypted) "encrypted" else "unencrypted"}")

            val json = if (isEncrypted) {
                if (password == null || password.isEmpty()) {
                    Log.w(TAG, "File is encrypted but no password provided")
                    return null
                }
                // Decrypt the data
                val decrypted = EncryptionHelper.decrypt(rawData, password)
                if (decrypted == null) {
                    Log.e(TAG, "Decryption failed - wrong password or corrupted file")
                    return null
                }
                Log.d(TAG, "Decryption successful")
                decrypted
            } else {
                // Plain JSON
                String(rawData, Charsets.UTF_8)
            }

            if (json.isNotBlank()) {
                val type = object : TypeToken<NoteExportData>() {}.type
                val importData: NoteExportData = gson.fromJson(json, type)

                // Validate imported data structure
                val validationResult = validateImportData(importData)
                if (!validationResult.isValid) {
                    Log.e(TAG, "Import validation failed: ${validationResult.errorMessage}")
                    return null
                }

                Log.d(TAG, "Successfully parsed and validated import data: ${importData.notes.size} notes, ${importData.categories.size} categories, ${importData.tags.size} tags")
                importData
            } else {
                Log.e(TAG, "Decrypted content is empty")
                null
            }
        } catch (e: JsonSyntaxException) {
            Log.e(TAG, "Invalid JSON format in import file", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error importing notes", e)
            null
        }
    }

    /**
     * Export notes in various formats
     */
    fun exportNotesInFormat(
        context: Context,
        uri: Uri,
        notes: List<Note>,
        format: ExportFormat,
        password: String? = null
    ): Boolean {
        return when (format) {
            ExportFormat.JSON -> exportNotesEncrypted(context, uri, notes, emptyList(), emptyList(), password)
            ExportFormat.PDF -> exportToPDF(context, uri, notes)
            ExportFormat.TXT -> exportToTXT(context, uri, notes)
            ExportFormat.HTML -> exportToHTML(context, uri, notes)
            ExportFormat.MARKDOWN -> exportToMarkdown(context, uri, notes)
        }
    }

    /**
     * Export notes to PDF format with professional styling
     */
    private fun exportToPDF(context: Context, uri: Uri, notes: List<Note>): Boolean {
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // A4 width in points
            val pageHeight = 842 // A4 height in points
            val marginLeft = 50f
            val marginRight = 50f
            val marginTop = 60f
            val marginBottom = 60f
            val contentWidth = pageWidth - marginLeft - marginRight
            val lineHeight = 18f
            val paragraphSpacing = 12f

            var pageNumber = 1
            val totalPages = calculateTotalPages(notes, contentWidth, pageHeight, marginTop, marginBottom, lineHeight)

            var lastPage: PdfDocument.Page? = null
            var lastCanvas: android.graphics.Canvas? = null
            var lastMetaPaint: android.graphics.Paint? = null

            for ((noteIndex, note) in notes.withIndex()) {
                var currentPage = createPage(pdfDocument, pageWidth, pageHeight, pageNumber, totalPages, note.title, marginLeft, marginRight, marginTop)
                var canvas = currentPage.canvas
                var yPos = marginTop + 40f

                val titlePaint = android.graphics.Paint().apply {
                    textSize = 18f
                    isFakeBoldText = true
                    color = android.graphics.Color.parseColor("#2196F3")
                    textAlign = android.graphics.Paint.Align.LEFT
                }

                val headingPaint = android.graphics.Paint().apply {
                    textSize = 14f
                    isFakeBoldText = true
                    color = android.graphics.Color.parseColor("#424242")
                }

                val bodyPaint = android.graphics.Paint().apply {
                    textSize = 11f
                    color = android.graphics.Color.parseColor("#212121")
                }

                val metaPaint = android.graphics.Paint().apply {
                    textSize = 9f
                    color = android.graphics.Color.parseColor("#757575")
                }

                // Save references for final footer
                lastPage = currentPage
                lastCanvas = canvas
                lastMetaPaint = metaPaint

                val availableHeight = pageHeight - marginTop - marginBottom - 40

                // Draw title with background
                val titlePadding = 8f
                val titleBgRect = android.graphics.RectF(
                    marginLeft - 10f,
                    yPos - titlePadding,
                    pageWidth - marginRight + 10f,
                    yPos + lineHeight + titlePadding
                )
                val titleBgPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#E3F2FD")
                    style = android.graphics.Paint.Style.FILL
                }
                canvas.drawRect(titleBgRect, titleBgPaint)
                canvas.drawText(note.title, marginLeft, yPos + lineHeight, titlePaint)
                yPos += lineHeight + paragraphSpacing * 2

                // Draw metadata
                val metaSpacing = 14f
                canvas.drawText("Created: ${formatTimestamp(note.createdAt)}", marginLeft, yPos, metaPaint)
                yPos += metaSpacing
                canvas.drawText("Updated: ${formatTimestamp(note.updatedAt)}", marginLeft, yPos, metaPaint)
                yPos += metaSpacing

                if (note.categoryId != null) {
                    canvas.drawText("Category ID: ${note.categoryId}", marginLeft, yPos, metaPaint)
                    yPos += metaSpacing
                }

                if (note.wordCount > 0) {
                    canvas.drawText("Words: ${note.wordCount} | Characters: ${note.characterCount}", marginLeft, yPos, metaPaint)
                    yPos += metaSpacing
                }

                // Draw separator line
                yPos += 8f
                val separatorPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#BDBDBD")
                    strokeWidth = 1f
                }
                canvas.drawLine(marginLeft, yPos, pageWidth - marginRight, yPos, separatorPaint)
                yPos += paragraphSpacing * 2

                // Draw content with word wrapping
                val contentLines = wrapText(note.content, bodyPaint, contentWidth)
                for (line in contentLines) {
                    if (yPos > pageHeight - marginBottom - 40) {
                        // Add footer to current page
                        addFooter(canvas, pageWidth, pageHeight, marginBottom, pageNumber, totalPages, metaPaint)
                        pdfDocument.finishPage(currentPage)

                        // Start new page
                        pageNumber++
                        currentPage = createPage(pdfDocument, pageWidth, pageHeight, pageNumber, totalPages, note.title, marginLeft, marginRight, marginTop)
                        canvas = currentPage.canvas
                        yPos = marginTop + 40f
                    }

                    // Handle markdown-style formatting
                    when {
                        line.startsWith("# ") -> {
                            canvas.drawText(line.substring(2), marginLeft, yPos, titlePaint)
                            yPos += lineHeight + 4f
                        }
                        line.startsWith("## ") -> {
                            canvas.drawText(line.substring(3), marginLeft, yPos, headingPaint)
                            yPos += lineHeight + 2f
                        }
                        line.startsWith("- ") || line.startsWith("* ") -> {
                            canvas.drawText("•${line.substring(1)}", marginLeft + 10f, yPos, bodyPaint)
                            yPos += lineHeight
                        }
                        else -> {
                            canvas.drawText(line, marginLeft, yPos, bodyPaint)
                            yPos += lineHeight
                        }
                    }
                }

                yPos += paragraphSpacing * 2

                // Add page break between notes (except for the last one)
                if (noteIndex < notes.size - 1 && yPos > pageHeight - marginBottom - 150) {
                    addFooter(canvas, pageWidth, pageHeight, marginBottom, pageNumber, totalPages, metaPaint)
                    pdfDocument.finishPage(currentPage)
                    pageNumber++
                    currentPage = createPage(pdfDocument, pageWidth, pageHeight, pageNumber, totalPages, null, marginLeft, marginRight, marginTop)
                    canvas = currentPage.canvas
                    yPos = marginTop + 40f
                }
            }

            // Add footer to last page
            if (lastPage != null && lastCanvas != null && lastMetaPaint != null) {
                addFooter(lastCanvas!!, pageWidth, pageHeight, marginBottom, pageNumber, totalPages, lastMetaPaint!!)
                pdfDocument.finishPage(lastPage!!)
            }

            // Write PDF to output stream
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                pdfDocument.writeTo(outputStream)
                pdfDocument.close()
                Log.d(TAG, "PDF export successful: ${notes.size} notes, $pageNumber pages")
            } ?: run {
                pdfDocument.close()
                Log.e(TAG, "Failed to open output stream for PDF")
                return false
            }

            true
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting to PDF", e)
            false
        }
    }

    /**
     * Create a new PDF page with header
     */
    private fun createPage(
        pdfDocument: PdfDocument,
        pageWidth: Int,
        pageHeight: Int,
        pageNumber: Int,
        totalPages: Int,
        noteTitle: String?,
        marginLeft: Float,
        marginRight: Float,
        marginTop: Float
    ): PdfDocument.Page {
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // Draw header background
        val headerBgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#2196F3")
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), marginTop - 10f, headerBgPaint)

        // Draw app name in header
        val headerPaint = android.graphics.Paint().apply {
            textSize = 12f
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.LEFT
        }
        canvas.drawText("Note Taking App", marginLeft, marginTop - 25f, headerPaint)

        // Draw note title in header if provided
        if (!noteTitle.isNullOrBlank()) {
            val titlePaint = android.graphics.Paint().apply {
                textSize = 10f
                color = android.graphics.Color.WHITE
                textAlign = android.graphics.Paint.Align.RIGHT
                isFakeBoldText = true
            }
            val truncatedTitle = if (noteTitle.length > 40) noteTitle.take(37) + "..." else noteTitle
            canvas.drawText(truncatedTitle, pageWidth.toFloat() - marginRight, marginTop - 25f, titlePaint)
        }

        return page
    }

    /**
     * Add footer to PDF page
     */
    private fun addFooter(
        canvas: android.graphics.Canvas,
        pageWidth: Int,
        pageHeight: Int,
        marginBottom: Float,
        pageNumber: Int,
        totalPages: Int,
        paint: android.graphics.Paint
    ) {
        // Draw separator line
        val linePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#BDBDBD")
            strokeWidth = 1f
        }
        canvas.drawLine(50f, pageHeight.toFloat() - marginBottom + 20f, pageWidth.toFloat() - 50f, pageHeight.toFloat() - marginBottom + 20f, linePaint)

        // Draw page number
        val pageText = "Page $pageNumber of $totalPages"
        paint.textAlign = android.graphics.Paint.Align.CENTER
        canvas.drawText(pageText, pageWidth / 2f, pageHeight.toFloat() - marginBottom + 40f, paint)

        // Draw date
        val dateText = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        paint.textAlign = android.graphics.Paint.Align.LEFT
        paint.textSize = 8f
        canvas.drawText(dateText, 50f, pageHeight.toFloat() - marginBottom + 40f, paint)
    }

    /**
     * Calculate total pages needed for all notes
     */
    private fun calculateTotalPages(
        notes: List<Note>,
        contentWidth: Float,
        pageHeight: Int,
        marginTop: Float,
        marginBottom: Float,
        lineHeight: Float
    ): Int {
        var totalPages = 1
        var currentY = marginTop + 100f
        val availableHeight = pageHeight - marginTop - marginBottom - 40

        val tempPaint = android.graphics.Paint().apply { textSize = 11f }

        for (note in notes) {
            // Title and metadata take approximately 150px
            currentY += 150f

            // Count content lines
            val contentLines = wrapText(note.content, tempPaint, contentWidth)
            currentY += contentLines.size * lineHeight

            // Check if we need new pages
            while (currentY > pageHeight - marginBottom - 40) {
                totalPages++
                currentY -= (pageHeight - marginTop - marginBottom - 40)
            }

            currentY += 30f // Spacing between notes
        }

        return totalPages.coerceAtLeast(1)
    }

    /**
     * Wrap text to fit within specified width
     */
    private fun wrapText(text: String, paint: android.graphics.Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        val paragraphs = text.split("\n")

        for (paragraph in paragraphs) {
            if (paragraph.isEmpty()) {
                lines.add("")
                continue
            }

            val words = paragraph.split(" ")
            var currentLine = ""

            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                val width = paint.measureText(testLine)

                if (width <= maxWidth) {
                    currentLine = testLine
                } else {
                    if (currentLine.isNotEmpty()) {
                        lines.add(currentLine)
                    }
                    currentLine = word
                }
            }

            if (currentLine.isNotEmpty()) {
                lines.add(currentLine)
            }
        }

        return lines
    }

    /**
     * Export notes to plain text format
     */
    private fun exportToTXT(context: Context, uri: Uri, notes: List<Note>): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("Note Taking App - Export\n")
            sb.append("Exported: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}\n")
            sb.append("Total Notes: ${notes.size}\n")
            sb.append("=" .repeat(50)).append("\n\n")

            for ((index, note) in notes.withIndex()) {
                sb.append("NOTE #${index + 1}\n")
                sb.append("Title: ${note.title}\n")
                sb.append("Created: ${formatTimestamp(note.createdAt)}\n")
                sb.append("Updated: ${formatTimestamp(note.updatedAt)}\n")
                if (note.categoryId != null) {
                    sb.append("Category ID: ${note.categoryId}\n")
                }
                sb.append("\nContent:\n")
                sb.append(note.content)
                sb.append("\n\n")
                sb.append("-".repeat(50)).append("\n\n")
            }

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
            } ?: return false

            Log.d(TAG, "TXT export successful: ${notes.size} notes")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting to TXT", e)
            false
        }
    }

    /**
     * Export notes to HTML format
     */
    private fun exportToHTML(context: Context, uri: Uri, notes: List<Note>): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("<!DOCTYPE html>\n<html>\n<head>\n")
            sb.append("<meta charset=\"UTF-8\">\n")
            sb.append("<title>Note Taking App - Export</title>\n")
            sb.append("<style>\n")
            sb.append("body { font-family: Arial, sans-serif; max-width: 800px; margin: 0 auto; padding: 20px; }\n")
            sb.append(".note { border: 1px solid #ddd; margin: 20px 0; padding: 15px; border-radius: 5px; }\n")
            sb.append(".note-title { color: #2196F3; margin-top: 0; }\n")
            sb.append(".note-meta { color: #666; font-size: 0.9em; margin-bottom: 10px; }\n")
            sb.append(".note-content { white-space: pre-wrap; line-height: 1.6; }\n")
            sb.append("</style>\n")
            sb.append("</head>\n<body>\n")
            sb.append("<h1>Note Taking App - Export</h1>\n")
            sb.append("<p>Exported: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}</p>\n")
            sb.append("<p>Total Notes: ${notes.size}</p>\n")

            for (note in notes) {
                sb.append("<div class=\"note\">\n")
                sb.append("<h2 class=\"note-title\">${escapeHtml(note.title)}</h2>\n")
                sb.append("<div class=\"note-meta\">\n")
                sb.append("<p>Created: ${formatTimestamp(note.createdAt)}</p>\n")
                sb.append("<p>Updated: ${formatTimestamp(note.updatedAt)}</p>\n")
                if (note.categoryId != null) {
                    sb.append("<p>Category ID: ${note.categoryId}</p>\n")
                }
                sb.append("</div>\n")
                sb.append("<div class=\"note-content\">${escapeHtml(note.content)}</div>\n")
                sb.append("</div>\n")
            }

            sb.append("</body>\n</html>")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
            } ?: return false

            Log.d(TAG, "HTML export successful: ${notes.size} notes")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting to HTML", e)
            false
        }
    }

    /**
     * Export notes to Markdown format
     */
    private fun exportToMarkdown(context: Context, uri: Uri, notes: List<Note>): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("# Note Taking App - Export\n\n")
            sb.append("**Exported:** ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}\n\n")
            sb.append("**Total Notes:** ${notes.size}\n\n")
            sb.append("---\n\n")

            for ((index, note) in notes.withIndex()) {
                sb.append("## Note #${index + 1}: ${note.title}\n\n")
                sb.append("**Created:** ${formatTimestamp(note.createdAt)}  \n")
                sb.append("**Updated:** ${formatTimestamp(note.updatedAt)}  \n")
                if (note.categoryId != null) {
                    sb.append("**Category ID:** ${note.categoryId}  \n")
                }
                sb.append("\n")
                sb.append(note.content)
                sb.append("\n\n---\n\n")
            }

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
                outputStream.flush()
            } ?: return false

            Log.d(TAG, "Markdown export successful: ${notes.size} notes")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting to Markdown", e)
            false
        }
    }

    /**
     * Helper function to escape HTML special characters
     */
    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    /**
     * Helper function to format timestamp
     */
    private fun formatTimestamp(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
    }

    /**
     * Validate imported data for integrity and consistency
     */
    private fun validateImportData(data: NoteExportData): ValidationResult {
        // Check for null or empty lists (allowed but logged)
        if (data.notes.isEmpty() && data.categories.isEmpty() && data.tags.isEmpty()) {
            return ValidationResult(false, "Import file contains no data")
        }

        // Validate notes
        for ((index, note) in data.notes.withIndex()) {
            if (note.title.isBlank()) {
                return ValidationResult(false, "Note #${index + 1} has empty title")
            }
            if (note.content.isBlank()) {
                Log.w(TAG, "Note '${note.title}' has empty content")
            }
            if (note.createdAt <= 0) {
                return ValidationResult(false, "Note '${note.title}' has invalid creation date")
            }
            if (note.updatedAt < note.createdAt) {
                Log.w(TAG, "Note '${note.title}' has update time before creation time")
            }
        }

        // Validate categories
        val categoryIds = mutableSetOf<Long>()
        for ((index, category) in data.categories.withIndex()) {
            if (category.name.isBlank()) {
                return ValidationResult(false, "Category #${index + 1} has empty name")
            }
            if (category.id in categoryIds) {
                Log.w(TAG, "Duplicate category ID: ${category.id}")
            }
            categoryIds.add(category.id)
        }

        // Validate tags
        val tagNames = mutableSetOf<String>()
        for ((index, tag) in data.tags.withIndex()) {
            if (tag.name.isBlank()) {
                return ValidationResult(false, "Tag #${index + 1} has empty name")
            }
            if (tag.name.lowercase() in tagNames) {
                Log.w(TAG, "Duplicate tag name (case-insensitive): ${tag.name}")
            }
            tagNames.add(tag.name.lowercase())
        }

        // Check for orphaned category references in notes
        for (note in data.notes) {
            if (note.categoryId != null && note.categoryId !in categoryIds) {
                Log.w(TAG, "Note '${note.title}' references non-existent category ${note.categoryId}")
            }
        }

        return ValidationResult(true, null)
    }

    /**
     * Data class for validation results
     */
    private data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String?
    )
}
