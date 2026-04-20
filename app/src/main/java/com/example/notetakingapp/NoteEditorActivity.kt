package com.example.notetakingapp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.data.model.Attachment
import com.example.notetakingapp.data.model.Category
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.Tag
import com.example.notetakingapp.databinding.ActivityNoteEditorBinding
import com.example.notetakingapp.ui.AttachmentAdapter
import com.example.notetakingapp.ui.AudioRecordingAdapter
import com.example.notetakingapp.ui.MarkdownToolbar
import com.example.notetakingapp.ui.viewmodel.MainViewModel
import com.example.notetakingapp.util.AudioRecorderHelper
import com.example.notetakingapp.util.ImagePickerHelper
import com.example.notetakingapp.util.MarkdownUtils
import com.example.notetakingapp.util.NoteStatisticsUtils
import com.example.notetakingapp.util.ReminderScheduler
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class NoteEditorActivity : BaseActivity() {

    private lateinit var binding: ActivityNoteEditorBinding
    private val viewModel: MainViewModel by viewModels()

    private var noteId: Long = 0
    private var currentNote: Note? = null
    private var selectedTagIds = mutableListOf<Long>()
    private var selectedCategoryId: Long? = null
    private var hasUnsavedChanges = false
    private var isPinnedForNewNote = false
    private var isMarkdownMode = false
    
    // Markdown toolbar and preview
    private lateinit var markdownToolbar: MarkdownToolbar
    private lateinit var markdownPreviewText: TextView
    
    // Reminder
    private lateinit var setReminderButton: Button
    private lateinit var reminderStatusText: TextView
    private lateinit var reminderScheduler: ReminderScheduler
    private var selectedReminderTime: Long? = null
    
    // Auto-save indicator with coroutine-based debounce
    private lateinit var autoSaveIndicator: TextView
    private var autoSaveJob: kotlinx.coroutines.Job? = null
    private val AUTO_SAVE_DELAY = 2000L // 2 seconds after last keystroke
    
    // Attachments
    private lateinit var attachmentsRecyclerView: RecyclerView
    private lateinit var addAttachmentButton: Button
    private val attachmentAdapter = AttachmentAdapter(
        onItemClick = { attachment ->
            // Open image in viewer (could use Intent to view)
            openImage(attachment.uri)
        },
        onDeleteClick = { attachment ->
            deleteAttachment(attachment)
        }
    )
    private lateinit var imagePickerHelper: ImagePickerHelper
    private val attachments = mutableListOf<Attachment>()
    
    // Activity result launchers for image picking
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                saveAttachmentFromUri(uri)
            }
        }
    }
    
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            imagePickerHelper.getCurrentPhotoPath()?.let { path ->
                saveAttachmentFromPath(path)
            }
        }
    }
    
    // Audio recording
    private lateinit var audioRecordingsRecyclerView: RecyclerView
    private lateinit var recordAudioButton: Button
    private val audioRecordingAdapter by lazy {
        AudioRecordingAdapter(
            context = this,
            onPlayPauseClick = { attachment ->
                // Playback handled by adapter
            },
            onDeleteClick = { attachment ->
                deleteAudioRecording(attachment)
            }
        )
    }
    private lateinit var audioRecorderHelper: AudioRecorderHelper
    private val audioRecordings = mutableListOf<Attachment>()
    private var recordingDialog: AlertDialog? = null
    private var recordingTimerHandler: Handler? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNoteEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.add_note)

        noteId = intent.getLongExtra("note_id", 0)

        setupViews()
        loadCategories()
        loadTags()

        if (noteId > 0) {
            loadNote()
            supportActionBar?.title = getString(R.string.edit_note)
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Re-apply editor settings when returning from settings
        checkMarkdownMode()
    }

    private fun setupViews() {
        // Initialize Markdown Toolbar
        markdownToolbar = findViewById(R.id.markdownToolbar)
        markdownPreviewText = findViewById(R.id.markdownPreviewText)
        
        // Bind toolbar to content EditText
        markdownToolbar.bindToEditText(binding.contentEditText)
        markdownToolbar.setPreviewTextView(markdownPreviewText)
        
        // Check if markdown mode should be enabled (from preferences or content detection)
        checkMarkdownMode()
        
        // Initialize attachments
        imagePickerHelper = ImagePickerHelper(this)
        attachmentsRecyclerView = findViewById(R.id.attachmentsRecyclerView)
        addAttachmentButton = findViewById(R.id.addAttachmentButton)
        
        setupAttachmentsRecyclerView()
        setupAttachmentButton()
        
        // Initialize audio recordings
        audioRecorderHelper = AudioRecorderHelper(this)
        audioRecordingsRecyclerView = findViewById(R.id.audioRecordingsRecyclerView)
        recordAudioButton = findViewById(R.id.recordAudioButton)
        
        setupAudioRecordingsRecyclerView()
        setupRecordAudioButton()
        
        // Setup version history button
        findViewById<android.widget.ImageButton>(R.id.versionHistoryButton)?.setOnClickListener {
            if (noteId > 0) {
                val intent = Intent(this, VersionHistoryActivity::class.java).apply {
                    putExtra("note_id", noteId)
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, R.string.save_note_first, Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.pinSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (currentNote != null) {
                // Existing note - update immediately
                viewModel.updatePinStatus(currentNote!!.id, isChecked)
            } else {
                // New note - store pin state for when saving
                isPinnedForNewNote = isChecked
                hasUnsavedChanges = true
            }
        }

        binding.addTagButton.setOnClickListener {
            showAddTagDialog()
        }
        
        // Initialize reminder system
        reminderScheduler = ReminderScheduler(this)
        setReminderButton = findViewById(R.id.setReminderButton)
        reminderStatusText = findViewById(R.id.reminderStatusText)
        
        // Initialize auto-save indicator
        autoSaveIndicator = findViewById(R.id.autoSaveIndicator)
        
        setupReminderButton()
        setupAutoSaveIndicator()
    }
    
    private fun setupAutoSaveIndicator() {
        // Track changes and show auto-save indicator with coroutine-based debounce
        val textWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                hasUnsavedChanges = true
                showAutoSavingIndicator()

                // Cancel any pending auto-save job (prevents race conditions)
                autoSaveJob?.cancel()

                // Schedule auto-save after delay using lifecycle-aware coroutine
                autoSaveJob = lifecycleScope.launch {
                    kotlinx.coroutines.delay(AUTO_SAVE_DELAY)
                    performAutoSave()
                }
            }
        }

        binding.titleEditText.addTextChangedListener(textWatcher)
        binding.contentEditText.addTextChangedListener(textWatcher)
    }

    private fun showAutoSavingIndicator() {
        if (currentNote != null) {
            // Only show for existing notes (new notes need to be explicitly saved first)
            autoSaveIndicator.visibility = android.view.View.VISIBLE
            autoSaveIndicator.text = getString(R.string.auto_save_typing)
        }
    }

    private fun hideAutoSaveIndicator() {
        autoSaveIndicator.visibility = android.view.View.GONE
    }

    private fun performAutoSave() {
        if (!hasUnsavedChanges || currentNote == null) {
            hideAutoSaveIndicator()
            return
        }

        val title = binding.titleEditText.text?.toString()?.trim() ?: ""
        val content = binding.contentEditText.text?.toString()?.trim() ?: ""

        if (title.isEmpty()) {
            hideAutoSaveIndicator()
            return
        }

        // Show saving state
        autoSaveIndicator.text = getString(R.string.saving)

        // Use lifecycleScope to prevent memory leaks
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Save version history before update
                    saveVersionHistory(currentNote!!)

                    // Calculate statistics
                    val stats = NoteStatisticsUtils.getNoteStats(Note(title = title, content = content))

                    // Update note
                    val updatedNote = currentNote!!.copy(
                        title = title,
                        content = content,
                        categoryId = selectedCategoryId,
                        updatedAt = System.currentTimeMillis(),
                        wordCount = stats.wordCount,
                        characterCount = stats.characterCount,
                        estimatedReadTime = stats.readingTimeSeconds,
                        reminderDate = selectedReminderTime ?: currentNote?.reminderDate
                    )
                    viewModel.updateNote(updatedNote)

                    // Update tags if changed
                    viewModel.setTagsForNote(updatedNote.id, selectedTagIds)

                    updatedNote
                }.let { updatedNote ->
                    withContext(Dispatchers.Main) {
                        currentNote = updatedNote
                        hasUnsavedChanges = false

                        // Show saved state briefly
                        autoSaveIndicator.text = getString(R.string.saved)
                        lifecycleScope.launch {
                            kotlinx.coroutines.delay(1500)
                            hideAutoSaveIndicator()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    autoSaveIndicator.text = getString(R.string.auto_save_failed)
                    Log.e("NoteEditorActivity", "Auto-save error", e)
                }
            }
        }
    }
    
    private fun setupReminderButton() {
        setReminderButton.setOnClickListener {
            checkNotificationPermissionAndShowPicker()
        }
        
        // Long press to clear reminder
        setReminderButton.setOnLongClickListener {
            if (selectedReminderTime != null || currentNote?.reminderDate != null) {
                AlertDialog.Builder(this)
                    .setTitle(R.string.delete)
                    .setMessage(R.string.remove_reminder_question)
                    .setPositiveButton(R.string.yes) { _, _ ->
                        clearReminder()
                    }
                    .setNegativeButton(R.string.no, null)
                    .show()
            }
            true
        }
    }
    
    private fun checkNotificationPermissionAndShowPicker() {
        when {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    showReminderPicker()
                } else {
                    requestPermissionLauncherNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            else -> {
                showReminderPicker()
            }
        }
    }
    
    private val requestPermissionLauncherNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showReminderPicker()
        } else {
            Toast.makeText(this, R.string.notification_permission_denied, Toast.LENGTH_LONG).show()
        }
    }
    
    private fun showReminderPicker() {
        val calendar = Calendar.getInstance()
        
        // If there's an existing reminder, use that time as default
        currentNote?.reminderDate?.let { reminderTime ->
            if (reminderTime > System.currentTimeMillis()) {
                calendar.timeInMillis = reminderTime
            }
        }
        
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        
        // Show date picker
        android.app.DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val timeCalendar = Calendar.getInstance()
            timeCalendar.set(selectedYear, selectedMonth, selectedDay)
            
            val hour = timeCalendar.get(Calendar.HOUR_OF_DAY)
            val minute = timeCalendar.get(Calendar.MINUTE)
            
            // Show time picker
            android.app.TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                val reminderCalendar = Calendar.getInstance()
                reminderCalendar.set(selectedYear, selectedMonth, selectedDay, selectedHour, selectedMinute, 0)
                reminderCalendar.set(Calendar.MILLISECOND, 0)
                
                selectedReminderTime = reminderCalendar.timeInMillis
                
                // Update UI to show selected reminder
                updateReminderStatus()
            }, hour, minute, true).show()
        }, year, month, day).show()
    }
    
    private fun updateReminderStatus() {
        selectedReminderTime?.let { reminderTime ->
            if (reminderTime > System.currentTimeMillis()) {
                val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                val dateString = dateFormat.format(Date(reminderTime))
                reminderStatusText.text = getString(R.string.reminder_set) + ": $dateString"
                reminderStatusText.visibility = android.view.View.VISIBLE
                setReminderButton.text = getString(R.string.change_reminder)
            } else {
                clearReminderStatus()
            }
        } ?: run {
            clearReminderStatus()
        }
    }
    
    private fun clearReminderStatus() {
        reminderStatusText.visibility = android.view.View.GONE
        setReminderButton.text = getString(R.string.set_reminder)
    }
    
    private fun clearReminder() {
        selectedReminderTime = null
        clearReminderStatus()

        // Cancel any scheduled reminder for existing note
        if (noteId > 0) {
            reminderScheduler.cancelReminder(noteId)
            Toast.makeText(this, R.string.reminder_removed, Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun setupAttachmentsRecyclerView() {
        attachmentsRecyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        attachmentsRecyclerView.adapter = attachmentAdapter
    }
    
    private fun setupAttachmentButton() {
        addAttachmentButton.setOnClickListener {
            showImagePickerDialog()
        }
    }
    
    private fun setupAudioRecordingsRecyclerView() {
        audioRecordingsRecyclerView.layoutManager = LinearLayoutManager(this)
        audioRecordingsRecyclerView.adapter = audioRecordingAdapter
    }
    
    private fun setupRecordAudioButton() {
        recordAudioButton.setOnClickListener {
            checkMicrophonePermissionAndRecord()
        }
    }
    
    private fun checkMicrophonePermissionAndRecord() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> {
                showVoiceRecorderDialog()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showVoiceRecorderDialog()
        } else {
            Toast.makeText(this, R.string.microphone_permission_denied, Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showVoiceRecorderDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_voice_recorder, null)
        val btnStartStop = dialogView.findViewById<Button>(R.id.btnStartStop)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val timerText = dialogView.findViewById<TextView>(R.id.recordingTimer)
        
        recordingDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        var isRecording = false
        var currentRecordingPath: String? = null
        
        // Timer update
        val timerRunnable = object : Runnable {
            override fun run() {
                val duration = audioRecorderHelper.getCurrentRecordingDuration()
                timerText.text = audioRecorderHelper.formatDuration(duration)
                recordingTimerHandler?.postDelayed(this, 1000)
            }
        }
        
        btnStartStop.setOnClickListener {
            if (!isRecording) {
                // Start recording
                currentRecordingPath = audioRecorderHelper.createAudioFilePath()
                val success = audioRecorderHelper.startRecording(currentRecordingPath!!)
                
                if (success) {
                    isRecording = true
                    btnStartStop.text = getString(R.string.stop_recording)
                    btnStartStop.setCompoundDrawablesWithIntrinsicBounds(
                        android.R.drawable.ic_media_pause, 0, 0, 0
                    )
                    
                    // Start timer
                    recordingTimerHandler = Handler(Looper.getMainLooper())
                    recordingTimerHandler?.post(timerRunnable)
                } else {
                    Toast.makeText(this, R.string.failed_to_start_recording, Toast.LENGTH_SHORT).show()
                }
            } else {
                // Stop recording
                recordingTimerHandler?.removeCallbacks(timerRunnable)
                val filePath = audioRecorderHelper.stopRecording()
                
                if (filePath != null) {
                    val duration = audioRecorderHelper.getCurrentRecordingDuration()
                    saveAudioRecording(filePath, duration)
                }
                
                isRecording = false
                recordingDialog?.dismiss()
            }
        }
        
        btnCancel.setOnClickListener {
            if (isRecording) {
                recordingTimerHandler?.removeCallbacks(timerRunnable)
                audioRecorderHelper.cancelRecording()
            }
            recordingDialog?.dismiss()
        }
        
        recordingDialog?.show()
    }
    
    private fun saveAudioRecording(filePath: String, duration: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            val fileSize = audioRecorderHelper.getFileSize(filePath)
            val fileName = filePath.substringAfterLast("/")
            
            val attachment = Attachment(
                noteId = if (noteId > 0) noteId else 0,
                uri = filePath,
                type = "audio",
                fileName = fileName,
                fileSize = fileSize,
                mimeType = "audio/mp4",
                createdAt = System.currentTimeMillis(),
                metadata = duration.toString()
            )
            
            withContext(Dispatchers.Main) {
                audioRecordings.add(attachment)
                audioRecordingAdapter.submitList(audioRecordings.toList())
            }
        }
    }
    
    private fun deleteAudioRecording(attachment: Attachment) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage(R.string.delete_audio_recording)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Delete file from storage
                    audioRecorderHelper.deleteAudioFile(attachment.uri)
                    
                    // Remove from list
                    audioRecordings.remove(attachment)
                    
                    withContext(Dispatchers.Main) {
                        audioRecordingAdapter.submitList(audioRecordings.toList())
                    }
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }
    
    private fun loadAudioRecordings(noteId: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            val noteAttachments = viewModel.getAttachmentsForNote(noteId)
            val audioAttachments = noteAttachments.filter { it.type == "audio" }
            
            withContext(Dispatchers.Main) {
                audioRecordings.clear()
                audioRecordings.addAll(audioAttachments)
                audioRecordingAdapter.submitList(audioRecordings.toList())
            }
        }
    }
    
    private fun showImagePickerDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_image_picker, null)
        val btnGallery = dialogView.findViewById<Button>(R.id.btnGallery)
        val btnCamera = dialogView.findViewById<Button>(R.id.btnCamera)
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        
        btnGallery.setOnClickListener {
            dialog.dismiss()
            openGallery()
        }
        
        btnCamera.setOnClickListener {
            dialog.dismiss()
            openCamera()
        }
        
        dialog.show()
    }
    
    private fun openGallery() {
        val intent = imagePickerHelper.createGalleryIntent()
        galleryLauncher.launch(intent)
    }
    
    private fun openCamera() {
        val intent = imagePickerHelper.createCameraIntent(this)
        cameraLauncher.launch(intent)
    }
    
    private fun saveAttachmentFromUri(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val savedPath = imagePickerHelper.saveImageToInternalStorage(uri)
            if (savedPath != null) {
                val fileSize = imagePickerHelper.getFileSize(savedPath)
                val mimeType = imagePickerHelper.getMimeType(savedPath)
                val fileName = savedPath.substringAfterLast("/")
                
                val attachment = Attachment(
                    noteId = if (noteId > 0) noteId else 0,
                    uri = savedPath,
                    type = "image",
                    fileName = fileName,
                    fileSize = fileSize,
                    mimeType = mimeType,
                    createdAt = System.currentTimeMillis()
                )
                
                withContext(Dispatchers.Main) {
                    attachments.add(attachment)
                    attachmentAdapter.submitList(attachments.toList())
                }
            }
        }
    }
    
    private fun saveAttachmentFromPath(path: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val fileSize = imagePickerHelper.getFileSize(path)
            val mimeType = imagePickerHelper.getMimeType(path)
            val fileName = path.substringAfterLast("/")
            
            val attachment = Attachment(
                noteId = if (noteId > 0) noteId else 0,
                uri = path,
                type = "image",
                fileName = fileName,
                fileSize = fileSize,
                mimeType = mimeType,
                createdAt = System.currentTimeMillis()
            )
            
            withContext(Dispatchers.Main) {
                attachments.add(attachment)
                attachmentAdapter.submitList(attachments.toList())
            }
        }
    }
    
    private fun deleteAttachment(attachment: Attachment) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage(R.string.delete_attachment)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Delete file from storage
                    imagePickerHelper.deleteAttachment(attachment.uri)
                    
                    // Remove from list
                    attachments.remove(attachment)
                    
                    withContext(Dispatchers.Main) {
                        attachmentAdapter.submitList(attachments.toList())
                    }
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }
    
    private fun openImage(imagePath: String) {
        try {
            val file = java.io.File(imagePath)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, getString(R.string.view_image)))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.cannot_open_image, Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadAttachments(noteId: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            val noteAttachments = viewModel.getAttachmentsForNote(noteId)
            withContext(Dispatchers.Main) {
                attachments.clear()
                attachments.addAll(noteAttachments)
                attachmentAdapter.submitList(attachments.toList())
            }
        }
    }
    
    private fun checkMarkdownMode() {
        lifecycleScope.launch {
            // Check user preference for markdown preview
            val enableMarkdownPreview = preferencesManager.getEnableMarkdownPreview()
            
            // Show toolbar if content has markdown OR user preference is enabled
            val content = currentNote?.content ?: ""
            val hasMarkdown = MarkdownUtils.isMarkdown(content)
            isMarkdownMode = hasMarkdown || enableMarkdownPreview
            
            if (isMarkdownMode) {
                markdownToolbar.visibility = android.view.View.VISIBLE
            } else {
                markdownToolbar.visibility = android.view.View.GONE
            }
            
            // Apply spell check setting
            applySpellCheckSetting()
        }
    }
    
    /**
     * Applies the spell check setting to the content EditText
     */
    private fun applySpellCheckSetting() {
        lifecycleScope.launch {
            val spellCheckEnabled = preferencesManager.getSpellCheckEnabled()
            
            // Set input type based on spell check preference
            val currentInputType = binding.contentEditText.inputType
            if (spellCheckEnabled) {
                // Enable spell check by ensuring textAutoCorrect flag is set
                binding.contentEditText.inputType = currentInputType or android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
            } else {
                // Disable spell check by removing textAutoCorrect flag
                binding.contentEditText.inputType = currentInputType and android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT.inv()
            }
        }
    }

    private fun updateStatsIndicator() {
        // Update word count and character count display if needed
        val content = binding.contentEditText.text?.toString() ?: ""
        if (content.isNotEmpty()) {
            val stats = NoteStatisticsUtils.getNoteStats(
                Note(title = "", content = content)
            )
            // Could show stats in a TextView or Snackbar
            android.util.Log.d("NoteEditor", "Words: ${stats.wordCount}, Chars: ${stats.characterCount}, Read time: ${stats.readingTimeFormatted}")
        }
    }

    private fun loadCategories() {
        viewModel.allCategories.observe(this) { categories ->
            updateCategorySpinner(categories)
        }
    }

    private fun updateCategorySpinner(categories: List<Category>) {
        val categoryNames = mutableListOf(getString(R.string.all_notes))
        categoryNames.addAll(categories.map { it.name })

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categoryNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.categorySpinner.adapter = adapter

        binding.categorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                selectedCategoryId = if (position == 0) null else categories[position - 1].id
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                selectedCategoryId = null
            }
        }
    }

    private fun loadTags() {
        viewModel.allTags.observe(this) { tags ->
            updateTagsChipGroup(tags)
        }
    }

    private fun updateTagsChipGroup(tags: List<Tag>) {
        binding.tagsChipGroup.removeAllViews()

        tags.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag.name
                isCheckable = true
                isChecked = selectedTagIds.contains(tag.id)
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedTagIds.add(tag.id)
                    } else {
                        selectedTagIds.remove(tag.id)
                    }
                }
            }
            binding.tagsChipGroup.addView(chip)
        }
    }

    private fun loadNote() {
        lifecycleScope.launch(Dispatchers.IO) {
            val note = viewModel.getNoteById(noteId)
            if (note != null) {
                currentNote = note
                withContext(Dispatchers.Main) {
                    populateFields(note)
                    loadNoteTags(noteId)
                    loadAttachments(noteId)
                    loadAudioRecordings(noteId)
                }
            }
        }
    }

    private fun loadNoteTags(noteId: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            selectedTagIds.clear()
            selectedTagIds.addAll(viewModel.getTagIdsForNote(noteId))
            withContext(Dispatchers.Main) {
                // Refresh the chip group to reflect loaded tags
                viewModel.allTags.value?.let { tags ->
                    updateTagsChipGroup(tags)
                }
            }
        }
    }

    private fun populateFields(note: Note) {
        binding.titleEditText.setText(note.title)
        binding.contentEditText.setText(note.content)
        binding.pinSwitch.isChecked = note.isPinned

        // Check if content has markdown and enable toolbar
        if (MarkdownUtils.isMarkdown(note.content)) {
            isMarkdownMode = true
            markdownToolbar.visibility = android.view.View.VISIBLE
        }

        // Set category
        note.categoryId?.let { categoryId ->
            viewModel.allCategories.value?.indexOfFirst { it.id == categoryId }?.let { index ->
                if (index >= 0) {
                    binding.categorySpinner.setSelection(index + 1) // +1 because of "All Notes" option
                }
            }
        }
        
        // Load reminder if exists
        note.reminderDate?.let { reminderTime ->
            if (reminderTime > System.currentTimeMillis()) {
                selectedReminderTime = reminderTime
                updateReminderStatus()
            }
        }
    }

    private fun showAddTagDialog() {
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle(R.string.add_tag)

        val view = layoutInflater.inflate(R.layout.dialog_add_tag, null)
        val tagNameEditText = view.findViewById<TextInputEditText>(R.id.tagNameEditText)

        builder.setView(view)
        builder.setPositiveButton(R.string.add_tag) { _, _ ->
            val name = tagNameEditText.text?.toString()?.trim()
            if (!name.isNullOrEmpty()) {
                viewModel.insertTag(Tag(name = name)) { tagId ->
                    selectedTagIds.add(tagId)
                    // Refresh tags
                    viewModel.allTags.value?.let { tags ->
                        updateTagsChipGroup(tags)
                    }
                }
            }
        }
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }

    private fun saveNote() {
        val title = binding.titleEditText.text?.toString()?.trim() ?: ""
        val content = binding.contentEditText.text?.toString()?.trim() ?: ""

        if (title.isEmpty()) {
            binding.titleEditText.error = getString(R.string.title_required)
            return
        }

        // Check for duplicates only for new notes
        if (currentNote == null) {
            checkForDuplicatesAndSave(title, content)
        } else {
            performSave(title, content)
        }
    }

    private fun checkForDuplicatesAndSave(title: String, content: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val allNotes = viewModel.allNotes.value ?: emptyList()
            val newNote = Note(title = title, content = content)
            
            val duplicates = NoteStatisticsUtils.findDuplicates(
                listOf(newNote) + allNotes.filter { it.id != newNote.id }
            )

            withContext(Dispatchers.Main) {
                if (duplicates.isNotEmpty()) {
                    // Show duplicate warning dialog
                    showDuplicateWarningDialog(title, content, duplicates.first())
                } else {
                    performSave(title, content)
                }
            }
        }
    }

    private fun showDuplicateWarningDialog(title: String, content: String, duplicatePair: NoteStatisticsUtils.DuplicatePair) {
        AlertDialog.Builder(this)
            .setTitle(R.string.duplicate_detected)
            .setMessage(R.string.duplicate_note_message)
            .setPositiveButton(R.string.create_duplicate) { _, _ ->
                performSave(title, content)
            }
            .setNegativeButton(R.string.cancel, null)
            .setNeutralButton(R.string.go_to_existing) { _, _ ->
                // Navigate to existing note
                val existingNote = if (duplicatePair.note1.title == title) {
                    duplicatePair.note2
                } else {
                    duplicatePair.note1
                }
                startActivity(android.content.Intent(this, NoteEditorActivity::class.java).apply {
                    putExtra("note_id", existingNote.id)
                })
                finish()
            }
            .show()
    }

    private fun performSave(title: String, content: String) {
        // Calculate statistics
        val stats = NoteStatisticsUtils.getNoteStats(Note(title = title, content = content))

        if (currentNote != null) {
            // Before updating, save current version to history
            lifecycleScope.launch(Dispatchers.IO) {
                saveVersionHistory(currentNote!!)
            }
            
            // Update existing note with reminder
            val updatedNote = currentNote!!.copy(
                title = title,
                content = content,
                categoryId = selectedCategoryId,
                updatedAt = System.currentTimeMillis(),
                wordCount = stats.wordCount,
                characterCount = stats.characterCount,
                estimatedReadTime = stats.readingTimeSeconds,
                reminderDate = selectedReminderTime
            )
            viewModel.updateNote(updatedNote)

            // Schedule or cancel reminder based on selection
            if (selectedReminderTime != null && selectedReminderTime!! > System.currentTimeMillis()) {
                reminderScheduler.scheduleReminder(updatedNote.id, title, selectedReminderTime!!)
                Toast.makeText(this, R.string.reminder_set, Toast.LENGTH_SHORT).show()
            } else {
                reminderScheduler.cancelReminder(updatedNote.id)
                if (currentNote?.reminderDate != null) {
                    Toast.makeText(this, R.string.reminder_removed, Toast.LENGTH_SHORT).show()
                }
            }

            // Update tags
            lifecycleScope.launch(Dispatchers.IO) {
                viewModel.setTagsForNote(updatedNote.id, selectedTagIds)
                
                // Save attachments (images)
                saveAttachments(updatedNote.id)
                
                // Save audio recordings
                saveAudioRecordings(updatedNote.id)
            }
        } else {
            // Create new note with reminder
            val newNote = Note(
                title = title,
                content = content,
                categoryId = selectedCategoryId,
                isPinned = isPinnedForNewNote,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                wordCount = stats.wordCount,
                characterCount = stats.characterCount,
                estimatedReadTime = stats.readingTimeSeconds,
                reminderDate = selectedReminderTime
            )
            viewModel.insertNote(newNote) { insertedNoteId ->
                // Schedule reminder if set
                if (selectedReminderTime != null && selectedReminderTime!! > System.currentTimeMillis()) {
                    reminderScheduler.scheduleReminder(insertedNoteId, title, selectedReminderTime!!)
                    runOnUiThread {
                        Toast.makeText(this@NoteEditorActivity, R.string.reminder_set, Toast.LENGTH_SHORT).show()
                    }
                }
                
                // Save tags for new note
                lifecycleScope.launch(Dispatchers.IO) {
                    viewModel.setTagsForNote(insertedNoteId, selectedTagIds)
                    
                    // Save attachments (images)
                    saveAttachments(insertedNoteId)
                    
                    // Save audio recordings
                    saveAudioRecordings(insertedNoteId)
                    
                    // Save initial version
                    saveInitialVersion(insertedNoteId, title, content, selectedCategoryId, selectedTagIds)
                }
            }
        }

        hasUnsavedChanges = false
        hideAutoSaveIndicator()
        finish()
    }
    
    private suspend fun saveVersionHistory(note: com.example.notetakingapp.data.model.Note) {
        try {
            val database = com.example.notetakingapp.data.local.AppDatabase.getDatabase(application)
            val maxVersion = database.noteVersionDao().getMaxVersionNumber(note.id) ?: 0
            
            // Get preferences for max version limit
            val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
            val maxVersions = prefs.getInt("max_version_history", 10)
            
            val version = com.example.notetakingapp.data.model.NoteVersion(
                noteId = note.id,
                title = note.title,
                content = note.content,
                categoryId = note.categoryId,
                tags = note.tags,
                versionNumber = maxVersion + 1,
                createdAt = System.currentTimeMillis(),
                changeSummary = "Auto-saved before update",
                isAutoSaved = true
            )
            
            database.noteVersionDao().insertVersion(version)
            
            // Delete old versions if exceeding limit
            if (maxVersion + 1 > maxVersions) {
                database.noteVersionDao().deleteOldVersions(note.id, maxVersions)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private suspend fun saveInitialVersion(
        noteId: Long,
        title: String,
        content: String,
        categoryId: Long?,
        tagIds: List<Long>
    ) {
        try {
            val database = com.example.notetakingapp.data.local.AppDatabase.getDatabase(application)
            val tagIdsJson = com.google.gson.Gson().toJson(tagIds)
            
            val version = com.example.notetakingapp.data.model.NoteVersion(
                noteId = noteId,
                title = title,
                content = content,
                categoryId = categoryId,
                tags = tagIdsJson,
                versionNumber = 1,
                createdAt = System.currentTimeMillis(),
                changeSummary = "Initial version",
                isAutoSaved = false
            )
            
            database.noteVersionDao().insertVersion(version)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun saveAudioRecordings(noteId: Long) {
        audioRecordings.forEach { attachment ->
            val attachmentWithNoteId = attachment.copy(noteId = noteId)
            viewModel.insertAttachment(attachmentWithNoteId)
        }
    }
    
    private fun saveAttachments(noteId: Long) {
        attachments.forEach { attachment ->
            val attachmentWithNoteId = attachment.copy(noteId = noteId)
            viewModel.insertAttachment(attachmentWithNoteId)
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (hasUnsavedChanges) {
                    showUnsavedChangesDialog()
                } else {
                    finish()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showUnsavedChangesDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.unsaved_changes)
            .setMessage(R.string.unsaved_changes_message)
            .setPositiveButton(R.string.save) { _, _ ->
                saveNote()
            }
            .setNegativeButton(R.string.no) { _, _ ->
                hasUnsavedChanges = false
                finish()
            }
            .setNeutralButton(R.string.cancel, null)
            .show()
    }

    init {
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (hasUnsavedChanges) {
                    showUnsavedChangesDialog()
                } else {
                    finish()
                }
            }
        })
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clean up audio resources
        audioRecorderHelper.release()
        audioRecordingAdapter.release()
        recordingTimerHandler?.removeCallbacksAndMessages(null)

        // Cancel auto-save coroutine job (lifecycleScope handles this automatically, but being explicit)
        autoSaveJob?.cancel()
    }
}
