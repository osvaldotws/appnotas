package com.example.notetakingapp.util

import android.content.Context
import android.text.Spanned
import android.widget.TextView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin
import io.noties.markwon.core.CorePlugin

/**
 * Utility class for Markdown rendering
 */
object MarkdownUtils {

    private var markwon: Markwon? = null

    /**
     * Get or create Markwon instance with all plugins
     */
    fun getMarkwon(context: Context): Markwon {
        if (markwon == null) {
            markwon = Markwon.builder(context)
                .usePlugin(CorePlugin.create())
                .usePlugin(TablePlugin.create(context))
                .usePlugin(TaskListPlugin.create(context))
                .usePlugin(StrikethroughPlugin.create())
                .usePlugin(SoftBreakAddsNewLinePlugin.create())
                .usePlugin(object : AbstractMarkwonPlugin() {
                    override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                        builder.linkResolver { _, link ->
                            // Handle link clicks
                            android.util.Log.d("MarkdownUtils", "Link clicked: $link")
                        }
                    }
                })
                .build()
        }
        return markwon!!
    }

    /**
     * Render markdown text to a TextView
     */
    fun setMarkdown(textView: TextView, markdown: String) {
        val context = textView.context
        getMarkwon(context).setMarkdown(textView, markdown)
    }

    /**
     * Convert markdown to spanned text
     */
    fun toMarkdown(context: Context, markdown: String): Spanned {
        return getMarkwon(context).toMarkdown(markdown)
    }

    /**
     * Check if text contains markdown syntax
     */
    fun isMarkdown(text: String): Boolean {
        val markdownPatterns = listOf(
            "^#{1,6}\\s",           // Headers
            "\\*\\*.+?\\*\\*",      // Bold
            "\\*.+?\\*",            // Italic
            "~~.+?~~",              // Strikethrough
            "\\[.+?\\]\\(.+?\\)",   // Links
            "!\\[.+?\\]\\(.+?\\)",  // Images
            "^\\s*[-*+]\\s",       // Unordered lists
            "^\\s*\\d+\\.\\s",     // Ordered lists
            "^\\|.*\\|$",          // Tables
            "^```",                // Code blocks
            "^`[^`]+`$",           // Inline code
            "^>\\s"                // Blockquotes
        )
        
        return markdownPatterns.any { pattern ->
            Regex(pattern, RegexOption.MULTILINE).containsMatchIn(text)
        }
    }

    /**
     * Extract plain text from markdown (remove markdown syntax)
     */
    fun stripMarkdown(markdown: String): String {
        return markdown
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "") // Headers
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1") // Bold
            .replace(Regex("\\*(.+?)\\*"), "$1") // Italic
            .replace(Regex("~~(.+?)~~"), "$1") // Strikethrough
            .replace(Regex("\\[(.+?)\\]\\(.+?\\)"), "$1") // Links
            .replace(Regex("!\\[(.+?)\\]\\(.+?\\)"), "$1") // Images
            .replace(Regex("^\\s*[-*+]\\s+", RegexOption.MULTILINE), "- ") // Unordered lists
            .replace(Regex("^\\s*\\d+\\.\\s+", RegexOption.MULTILINE), "") // Ordered lists
            .replace(Regex("^\\|(.+?)\\|$", RegexOption.MULTILINE), "$1") // Tables
            .replace(Regex("^```[\\s\\S]*?```", RegexOption.MULTILINE), "") // Code blocks
            .replace(Regex("`([^`]+)`"), "$1") // Inline code
            .replace(Regex("^>\\s+", RegexOption.MULTILINE), "") // Blockquotes
            .trim()
    }

    /**
     * Count words in markdown text (excluding markdown syntax)
     */
    fun countWords(markdown: String): Int {
        val plainText = stripMarkdown(markdown)
        return if (plainText.isEmpty()) 0 else plainText.split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
    }

    /**
     * Count characters in markdown text (excluding markdown syntax)
     */
    fun countCharacters(markdown: String): Int {
        return stripMarkdown(markdown).length
    }

    /**
     * Estimate reading time in seconds (average 200 words per minute)
     */
    fun estimateReadingTime(markdown: String): Int {
        val wordCount = countWords(markdown)
        return ((wordCount / 200.0) * 60).toInt().coerceAtLeast(1)
    }

    /**
     * Add checkbox syntax to text for checklists
     */
    fun addCheckbox(text: String, checked: Boolean): String {
        val checkbox = if (checked) "[x]" else "[ ]"
        return "- $checkbox $text"
    }

    /**
     * Create a markdown table from data
     */
    fun createTable(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        
        // Header row
        sb.append("| ${headers.joinToString(" | ")} |\n")
        sb.append("|${headers.joinToString("|") { "---" }}|\n")
        
        // Data rows
        rows.forEach { row ->
            sb.append("| ${row.joinToString(" | ")} |\n")
        }
        
        return sb.toString()
    }

    /**
     * Create a code block with language specification
     */
    fun createCodeBlock(code: String, language: String = ""): String {
        return "```$language\n$code\n```"
    }

    /**
     * Create a markdown link
     */
    fun createLink(text: String, url: String): String {
        return "[$text]($url)"
    }

    /**
     * Detect URLs in text and convert to markdown links
     */
    fun autoLinkUrls(text: String): String {
        val urlPattern = Regex("(https?://[^\\s]+)")
        return urlPattern.replace(text) { match ->
            "[${match.value}](${match.value})"
        }
    }
}
