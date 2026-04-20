package com.example.notetakingapp.util

import com.example.notetakingapp.data.model.Note

/**
 * Utility class for note statistics and calculations
 */
object NoteStatisticsUtils {

    /**
     * Calculate word count for a note
     */
    fun calculateWordCount(content: String): Int {
        if (content.isBlank()) return 0
        val plainText = if (MarkdownUtils.isMarkdown(content)) {
            MarkdownUtils.stripMarkdown(content)
        } else {
            content
        }
        return plainText.split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
    }

    /**
     * Calculate character count for a note
     */
    fun calculateCharacterCount(content: String): Int {
        return if (MarkdownUtils.isMarkdown(content)) {
            MarkdownUtils.countCharacters(content)
        } else {
            content.length
        }
    }

    /**
     * Estimate reading time in seconds (200 words per minute average)
     */
    fun estimateReadingTime(content: String): Int {
        return if (MarkdownUtils.isMarkdown(content)) {
            MarkdownUtils.estimateReadingTime(content)
        } else {
            val wordCount = calculateWordCount(content)
            ((wordCount / 200.0) * 60).toInt().coerceAtLeast(1)
        }
    }

    /**
     * Format reading time for display
     */
    fun formatReadingTime(seconds: Int): String {
        return when {
            seconds < 60 -> "$seconds sec"
            else -> "${seconds / 60} min"
        }
    }

    /**
     * Get complete statistics for a note
     */
    fun getNoteStats(note: Note): NoteStats {
        val wordCount = calculateWordCount(note.content)
        val charCount = calculateCharacterCount(note.content)
        val readTime = estimateReadingTime(note.content)
        
        return NoteStats(
            wordCount = wordCount,
            characterCount = charCount,
            readingTimeSeconds = readTime,
            readingTimeFormatted = formatReadingTime(readTime)
        )
    }

    /**
     * Update note with calculated statistics
     */
    fun updateNoteWithStats(note: Note): Note {
        val stats = getNoteStats(note)
        return note.copy(
            wordCount = stats.wordCount,
            characterCount = stats.characterCount,
            estimatedReadTime = stats.readingTimeSeconds
        )
    }

    /**
     * Data class representing note statistics
     */
    data class NoteStats(
        val wordCount: Int,
        val characterCount: Int,
        val readingTimeSeconds: Int,
        val readingTimeFormatted: String
    )

    /**
     * Calculate total statistics for a list of notes
     */
    fun calculateTotalStats(notes: List<Note>): TotalStats {
        var totalWords = 0
        var totalChars = 0
        var totalReadTime = 0

        notes.forEach { note ->
            val stats = getNoteStats(note)
            totalWords += stats.wordCount
            totalChars += stats.characterCount
            totalReadTime += stats.readingTimeSeconds
        }

        return TotalStats(
            noteCount = notes.size,
            totalWords = totalWords,
            totalCharacters = totalChars,
            totalReadingTimeSeconds = totalReadTime,
            averageWordsPerNote = if (notes.isNotEmpty()) totalWords / notes.size else 0,
            averageReadTimeFormatted = formatReadingTime(if (notes.isNotEmpty()) totalReadTime / notes.size else 0)
        )
    }

    /**
     * Data class representing total statistics
     */
    data class TotalStats(
        val noteCount: Int,
        val totalWords: Int,
        val totalCharacters: Int,
        val totalReadingTimeSeconds: Int,
        val averageWordsPerNote: Int,
        val averageReadTimeFormatted: String
    )

    /**
     * Check if note appears to be a duplicate based on content similarity
     */
    fun isDuplicate(newNote: Note, existingNote: Note, threshold: Double = 0.85): Boolean {
        // Compare titles (exact match)
        if (newNote.title.equals(existingNote.title, ignoreCase = true)) {
            // Compare content similarity
            val similarity = calculateSimilarity(newNote.content, existingNote.content)
            return similarity >= threshold
        }
        return false
    }

    /**
     * Calculate text similarity using Levenshtein distance (simplified)
     */
    private fun calculateSimilarity(text1: String, text2: String): Double {
        val s1 = text1.lowercase().trim()
        val s2 = text2.lowercase().trim()

        if (s1.isEmpty() && s2.isEmpty()) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0

        val longer = if (s1.length > s2.length) s1 else s2
        val shorter = if (s1.length > s2.length) s2 else s1

        val distance = levenshteinDistance(longer, shorter)
        return (longer.length - distance).toDouble() / longer.length
    }

    /**
     * Calculate Levenshtein distance between two strings
     */
    private fun levenshteinDistance(s1: String, s2: String): Int {
        // For performance, only compare first 500 characters
        val str1 = s1.take(500)
        val str2 = s2.take(500)

        val costs = IntArray(str2.length + 1)
        for (i in costs.indices) costs[i] = i

        for (i in 1..str1.length) {
            var lastValue = i
            for (j in 1..str2.length) {
                val newValue = if (str1[i - 1] == str2[j - 1]) {
                    costs[j - 1]
                } else {
                    minOf(costs[j - 1], lastValue, costs[j]) + 1
                }
                costs[j - 1] = lastValue
                lastValue = newValue
            }
            costs[str2.length] = lastValue
        }
        return costs[str2.length]
    }

    /**
     * Detect potential duplicates in a list of notes
     */
    fun findDuplicates(notes: List<Note>, threshold: Double = 0.85): List<DuplicatePair> {
        val duplicates = mutableListOf<DuplicatePair>()
        
        for (i in notes.indices) {
            for (j in i + 1 until notes.size) {
                if (isDuplicate(notes[i], notes[j], threshold)) {
                    duplicates.add(DuplicatePair(notes[i], notes[j]))
                }
            }
        }
        
        return duplicates
    }

    /**
     * Data class representing a pair of duplicate notes
     */
    data class DuplicatePair(
        val note1: Note,
        val note2: Note
    )

    /**
     * Get notes created within a specific time range
     */
    fun getNotesInRange(notes: List<Note>, startTime: Long, endTime: Long): List<Note> {
        return notes.filter { it.createdAt in startTime..endTime }
    }

    /**
     * Get notes by category
     */
    fun getNotesByCategory(notes: List<Note>, categoryId: Long?): List<Note> {
        return if (categoryId == null) {
            notes.filter { it.categoryId == null }
        } else {
            notes.filter { it.categoryId == categoryId }
        }
    }

    /**
     * Get pinned notes
     */
    fun getPinnedNotes(notes: List<Note>): List<Note> {
        return notes.filter { it.isPinned }
    }

    /**
     * Get archived notes
     */
    fun getArchivedNotes(notes: List<Note>): List<Note> {
        return notes.filter { it.isArchived }
    }

    /**
     * Get draft notes
     */
    fun getDraftNotes(notes: List<Note>): List<Note> {
        return notes.filter { it.isDraft }
    }

    /**
     * Get private notes
     */
    fun getPrivateNotes(notes: List<Note>): List<Note> {
        return notes.filter { it.isPrivate }
    }

    /**
     * Get encrypted notes
     */
    fun getEncryptedNotes(notes: List<Note>): List<Note> {
        return notes.filter { it.isEncrypted }
    }

    /**
     * Get notes with reminders
     */
    fun getNotesWithReminders(notes: List<Note>): List<Note> {
        return notes.filter { it.reminderDate != null }
    }

    /**
     * Get notes with attachments
     */
    fun getNotesWithAttachments(notes: List<Note>): List<Note> {
        return notes.filter { !it.attachments.isNullOrEmpty() }
    }
}
