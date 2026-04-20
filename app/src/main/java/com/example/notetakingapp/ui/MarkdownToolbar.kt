package com.example.notetakingapp.ui

import android.app.AlertDialog
import android.content.Context
import android.text.Editable
import android.text.Spanned
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.core.widget.doOnTextChanged
import com.example.notetakingapp.R
import com.example.notetakingapp.util.MarkdownUtils
import com.google.android.material.textfield.TextInputEditText

/**
 * Custom toolbar for Markdown formatting
 * Provides buttons for common markdown operations
 */
class MarkdownToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private lateinit var editText: TextInputEditText
    private var isPreviewMode = false
    private var previewTextView: android.widget.TextView? = null

    // Toolbar buttons
    private lateinit var btnBold: ImageButton
    private lateinit var btnItalic: ImageButton
    private lateinit var btnHeading: ImageButton
    private lateinit var btnList: ImageButton
    private lateinit var btnCheckbox: ImageButton
    private lateinit var btnLink: ImageButton
    private lateinit var btnCode: ImageButton
    private lateinit var btnTable: ImageButton
    private lateinit var btnQuote: ImageButton
    private lateinit var btnPreview: ImageButton

    init {
        LayoutInflater.from(context).inflate(R.layout.view_markdown_toolbar, this, true)
        setupViews()
    }

    private fun setupViews() {
        btnBold = findViewById(R.id.btnBold)
        btnItalic = findViewById(R.id.btnItalic)
        btnHeading = findViewById(R.id.btnHeading)
        btnList = findViewById(R.id.btnList)
        btnCheckbox = findViewById(R.id.btnCheckbox)
        btnLink = findViewById(R.id.btnLink)
        btnCode = findViewById(R.id.btnCode)
        btnTable = findViewById(R.id.btnTable)
        btnQuote = findViewById(R.id.btnQuote)
        btnPreview = findViewById(R.id.btnPreview)

        setupClickListeners()
    }

    /**
     * Bind the toolbar to an EditText for markdown operations
     */
    fun bindToEditText(editText: TextInputEditText) {
        this.editText = editText
    }

    /**
     * Set a TextView for preview mode
     */
    fun setPreviewTextView(textView: android.widget.TextView) {
        this.previewTextView = textView
    }

    private fun setupClickListeners() {
        btnBold.setOnClickListener { applyBold() }
        btnItalic.setOnClickListener { applyItalic() }
        btnHeading.setOnClickListener { showHeadingDialog() }
        btnList.setOnClickListener { applyBulletList() }
        btnCheckbox.setOnClickListener { applyCheckbox() }
        btnLink.setOnClickListener { showLinkDialog() }
        btnCode.setOnClickListener { showCodeDialog() }
        btnTable.setOnClickListener { showTableDialog() }
        btnQuote.setOnClickListener { applyQuote() }
        btnPreview.setOnClickListener { togglePreview() }
    }

    private fun applyBold() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            // No selection, insert bold markers at cursor
            insertTextAtCursor("**bold**")
            editText.setSelection(start + 2, start + 6)
        } else {
            // Wrap selected text
            val selectedText = text.substring(start, end)
            val newText = "**$selectedText**"
            replaceText(start, end, newText)
            editText.setSelection(start + 2, start + 2 + selectedText.length)
        }
    }

    private fun applyItalic() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            insertTextAtCursor("*italic*")
            editText.setSelection(start + 1, start + 7)
        } else {
            val selectedText = text.substring(start, end)
            val newText = "*$selectedText*"
            replaceText(start, end, newText)
            editText.setSelection(start + 1, start + 1 + selectedText.length)
        }
    }

    private fun showHeadingDialog() {
        val levels = arrayOf("H1", "H2", "H3", "H4", "H5", "H6")
        AlertDialog.Builder(context)
            .setTitle(R.string.md_heading)
            .setItems(levels) { _, which ->
                val level = which + 1
                val prefix = "#".repeat(level) + " "
                insertTextAtCursor(prefix)
            }
            .show()
    }

    private fun applyBulletList() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            insertTextAtCursor("\n- ")
        } else {
            val selectedText = text.substring(start, end)
            val lines = selectedText.split("\n")
            val bulletedLines = lines.map { "- $it" }
            val newText = "\n" + bulletedLines.joinToString("\n")
            replaceText(start, end, newText)
        }
    }

    private fun applyCheckbox() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            insertTextAtCursor("\n- [ ] ")
        } else {
            val selectedText = text.substring(start, end)
            val lines = selectedText.split("\n")
            val checkboxLines = lines.map { "- [ ] $it" }
            val newText = "\n" + checkboxLines.joinToString("\n")
            replaceText(start, end, newText)
        }
    }

    private fun showLinkDialog() {
        val builder = AlertDialog.Builder(context)
        builder.setTitle(R.string.md_link)

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_insert_link, null)
        val textInput = view.findViewById<TextInputEditText>(R.id.linkTextInput)
        val urlInput = view.findViewById<TextInputEditText>(R.id.linkUrlInput)

        builder.setView(view)
        builder.setPositiveButton(R.string.insert) { _, _ ->
            val text = textInput.text?.toString()?.trim() ?: "link"
            val url = urlInput.text?.toString()?.trim() ?: ""
            if (url.isNotEmpty()) {
                val linkMarkdown = MarkdownUtils.createLink(text, url)
                insertTextAtCursor(linkMarkdown)
            }
        }
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }

    private fun showCodeDialog() {
        val options = arrayOf(
            context.getString(R.string.code_inline),
            context.getString(R.string.code_block)
        )

        AlertDialog.Builder(context)
            .setTitle(R.string.md_code)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> applyInlineCode()
                    1 -> showCodeBlockDialog()
                }
            }
            .show()
    }

    private fun applyInlineCode() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            insertTextAtCursor("`code`")
            editText.setSelection(start + 1, start + 5)
        } else {
            val selectedText = text.substring(start, end)
            val newText = "`$selectedText`"
            replaceText(start, end, newText)
        }
    }

    private fun showCodeBlockDialog() {
        val languages = arrayOf("plaintext", "kotlin", "java", "python", "javascript", "html", "css", "sql", "json", "xml")

        val builder = AlertDialog.Builder(context)
        builder.setTitle(R.string.code_block)

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_insert_code, null)
        val codeInput = view.findViewById<TextInputEditText>(R.id.codeInput)
        val languageSpinner = view.findViewById<android.widget.Spinner>(R.id.languageSpinner)

        val adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_item, languages)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        languageSpinner.adapter = adapter

        builder.setView(view)
        builder.setPositiveButton(R.string.insert) { _, _ ->
            val code = codeInput.text?.toString() ?: ""
            val language = languages[languageSpinner.selectedItemPosition]
            val codeBlock = MarkdownUtils.createCodeBlock(code, language)
            insertTextAtCursor("\n$codeBlock\n")
        }
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }

    private fun showTableDialog() {
        val builder = AlertDialog.Builder(context)
        builder.setTitle(R.string.md_table)

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_insert_table, null)
        val rowsInput = view.findViewById<TextInputEditText>(R.id.tableRowsInput)
        val colsInput = view.findViewById<TextInputEditText>(R.id.tableColsInput)

        rowsInput.setText("3")
        colsInput.setText("3")

        builder.setView(view)
        builder.setPositiveButton(R.string.insert) { _, _ ->
            val rows = rowsInput.text?.toString()?.toIntOrNull() ?: 3
            val cols = colsInput.text?.toString()?.toIntOrNull() ?: 3

            val headers = (1..cols).map { "Header $it" }
            val dataRows = (1 until rows).map { row ->
                (1..cols).map { "Cell $row-$it" }
            }

            val table = MarkdownUtils.createTable(headers, dataRows)
            insertTextAtCursor("\n$table\n")
        }
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }

    private fun applyQuote() {
        val text = editText.text ?: return
        val start = editText.selectionStart
        val end = editText.selectionEnd

        if (start == end) {
            insertTextAtCursor("\n> ")
        } else {
            val selectedText = text.substring(start, end)
            val lines = selectedText.split("\n")
            val quotedLines = lines.map { "> $it" }
            val newText = "\n" + quotedLines.joinToString("\n")
            replaceText(start, end, newText)
        }
    }

    private fun togglePreview() {
        isPreviewMode = !isPreviewMode

        if (isPreviewMode) {
            // Show markdown preview
            val markdown = editText.text?.toString() ?: ""
            previewTextView?.let { textView ->
                MarkdownUtils.setMarkdown(textView, markdown)
                textView.visibility = android.view.View.VISIBLE
                editText.visibility = android.view.View.GONE
                btnPreview.setImageResource(android.R.drawable.ic_menu_edit)
            }
        } else {
            // Show plain text editor
            previewTextView?.visibility = android.view.View.GONE
            editText.visibility = android.view.View.VISIBLE
            btnPreview.setImageResource(android.R.drawable.ic_menu_view)
        }
    }

    private fun insertTextAtCursor(text: String) {
        val start = editText.selectionStart
        val editable = editText.text ?: return
        editable.insert(start, text)
    }

    private fun replaceText(start: Int, end: Int, newText: String) {
        val editable = editText.text ?: return
        editable.replace(start, end, newText)
    }

    /**
     * Enable or disable the toolbar
     */
    fun setToolbarEnabled(enabled: Boolean) {
        val container = findViewById<LinearLayout>(R.id.toolbarContainer)
        for (i in 0 until container.childCount) {
            container.getChildAt(i).isEnabled = enabled
            container.getChildAt(i).alpha = if (enabled) 1.0f else 0.5f
        }
    }

    /**
     * Check if currently in preview mode
     */
    fun isPreviewMode(): Boolean = isPreviewMode
}
