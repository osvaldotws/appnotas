package com.example.notetakingapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.data.model.Category
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.Tag
import com.example.notetakingapp.databinding.ActivityMainBinding
import com.example.notetakingapp.ui.MultiSelectHelper
import com.example.notetakingapp.ui.SwipeHelper
import com.example.notetakingapp.ui.adapter.NoteAdapter
import com.example.notetakingapp.ui.viewmodel.MainViewModel
import com.example.notetakingapp.util.NoteExportImportHelper
import com.example.notetakingapp.util.PreferencesManager
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    internal lateinit var noteAdapter: NoteAdapter
    private lateinit var multiSelectHelper: MultiSelectHelper
    private lateinit var mainPreferencesManager: PreferencesManager
    private var isGridView = false
    private var currentViewTitle: String? = null // Track current view title
    private var isRecreating = false // Flag to prevent infinite recreation loops

    // Secure password storage using CharArray (can be zeroed out after use)
    private var pendingExportPassword: CharArray? = null

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                exportNotes(uri)
            }
        }
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                importNotes(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        
        mainPreferencesManager = PreferencesManager.getInstance(this)
        
        // Load initial preferences
        lifecycleScope.launch {
            isGridView = mainPreferencesManager.getViewMode() == "grid"
        }
        
        setupRecyclerView()
        setupSearch()
        setupFab()
        observeData()
        
        // Observe changes to view mode and apply dynamically
        lifecycleScope.launch {
            mainPreferencesManager.notesViewMode.collect { mode ->
                val newIsGrid = mode == "grid"
                if (newIsGrid != isGridView) {
                    isGridView = newIsGrid
                    updateLayoutManager()
                }
            }
        }
        
        // Observe changes to sort order and apply dynamically
        lifecycleScope.launch {
            mainPreferencesManager.sortOrder.collect { order ->
                applySortOrder(order)
            }
        }
        
        // Observe changes to color scheme and apply dynamically
        lifecycleScope.launch {
            mainPreferencesManager.colorScheme.collect { scheme ->
                applyColorScheme(scheme)
            }
        }
        
        // Observe changes to markdown preview setting and update adapter
        lifecycleScope.launch {
            mainPreferencesManager.enableMarkdownPreview.collect { showPreview ->
                // Only recreate if not already in the process of recreating
                if (!isRecreating) {
                    isRecreating = true
                    recreate()
                }
            }
        }
        
        // Check if opened from notification
        handleNotificationIntent(intent)
    }

    private fun updateLayoutManager() {
        binding.notesRecyclerView.layoutManager = if (isGridView) {
            GridLayoutManager(this, 2)
        } else {
            LinearLayoutManager(this)
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Reset the recreation flag after activity resumes
        isRecreating = false
    }
    
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }
    
    private fun handleNotificationIntent(intent: Intent) {
        val noteId = intent.getLongExtra("open_note_id", 0)
        if (noteId > 0) {
            // Clear the extra to prevent re-opening on configuration changes
            intent.removeExtra("open_note_id")
            
            // Open the note editor for this note
            val editIntent = Intent(this, NoteEditorActivity::class.java).apply {
                putExtra("note_id", noteId)
            }
            startActivity(editIntent)
        }
    }

    private fun setupRecyclerView() {
        // Initialize MultiSelectHelper
        multiSelectHelper = MultiSelectHelper(
            recyclerView = binding.notesRecyclerView,
            onSelectionChanged = { count ->
                updateSelectionTitle(count)
            },
            onDeleteSelected = { deleteSelectedNotes() },
            onArchiveSelected = { archiveSelectedNotes() },
            onPinSelected = { pinSelectedNotes() },
            onMoveSelected = { moveSelectedNotes() },
            getAllNoteIds = { noteAdapter.currentList.map { it.id } }
        )
        
        noteAdapter = NoteAdapter(
            onItemClick = { note ->
                if (multiSelectHelper.isInMultiSelectMode()) {
                    // In multi-select mode, toggle selection
                    multiSelectHelper.toggleSelection(note.id)
                    noteAdapter.notifyDataSetChanged()
                } else {
                    // Normal mode, open note editor
                    val intent = Intent(this, NoteEditorActivity::class.java).apply {
                        putExtra("note_id", note.id)
                    }
                    startActivity(intent)
                }
            },
            onLongClick = { note ->
                if (!multiSelectHelper.isInMultiSelectMode()) {
                    // Start multi-select mode on long click
                    multiSelectHelper.startMultiSelect(note.id, noteAdapter)
                    noteAdapter.notifyDataSetChanged()
                    true
                } else {
                    false
                }
            },
            isInMultiSelectMode = { multiSelectHelper.isInMultiSelectMode() },
            onNoteSelected = { note, isChecked ->
                // Handle checkbox selection - simplified logic
                multiSelectHelper.toggleSelection(note.id)
                noteAdapter.notifyDataSetChanged()
            },
            isGridView = isGridView
        )

        binding.notesRecyclerView.apply {
            layoutManager = if (isGridView) {
                GridLayoutManager(this@MainActivity, 2) // 2 columns
            } else {
                LinearLayoutManager(this@MainActivity)
            }
            adapter = noteAdapter
        }
        
        // Setup swipe actions (disable in multi-select mode)
        setupSwipeActions()
    }
    
    private fun updateSelectionTitle(count: Int) {
        supportActionBar?.title = if (count > 0) {
            getString(R.string.selected_count, count)
        } else {
            getString(R.string.app_name)
        }
    }
    
    private fun deleteSelectedNotes() {
        val selectedIds = multiSelectHelper.getSelectedIds()
        val notesToDelete = noteAdapter.currentList.filter { it.id in selectedIds }
        
        notesToDelete.forEach { note ->
            viewModel.moveToTrash(note.id)
        }
        
        Toast.makeText(this, "Moved ${notesToDelete.size} notes to trash", Toast.LENGTH_SHORT).show()
        multiSelectHelper.clearSelection()
    }
    
    private fun archiveSelectedNotes() {
        val selectedIds = multiSelectHelper.getSelectedIds()
        val notesToArchive = noteAdapter.currentList.filter { it.id in selectedIds && !it.isArchived }
        
        notesToArchive.forEach { note ->
            viewModel.updateNote(note.copy(isArchived = true, updatedAt = System.currentTimeMillis()))
        }
        
        Toast.makeText(this, getString(R.string.archived_notes_count, notesToArchive.size), Toast.LENGTH_SHORT).show()
        multiSelectHelper.clearSelection()
    }
    
    private fun pinSelectedNotes() {
        val selectedIds = multiSelectHelper.getSelectedIds()
        val notesToPin = noteAdapter.currentList.filter { it.id in selectedIds }
        
        notesToPin.forEach { note ->
            viewModel.updateNote(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
        }
        
        Toast.makeText(this, getString(R.string.updated_notes_count, notesToPin.size), Toast.LENGTH_SHORT).show()
        multiSelectHelper.clearSelection()
    }

    private fun moveSelectedNotes() {
        val categories = viewModel.allCategories.value ?: emptyList()
        
        if (categories.isEmpty()) {
            Toast.makeText(this, R.string.no_categories_yet, Toast.LENGTH_SHORT).show()
            return
        }
        
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.move_to)
        
        val categoryNames = categories.map { it.name }.toTypedArray()
        var selectedCategoryIndex = -1
        
        builder.setSingleChoiceItems(categoryNames, -1) { _, which ->
            selectedCategoryIndex = which
        }
        
        builder.setPositiveButton(R.string.yes) { _, _ ->
            if (selectedCategoryIndex >= 0) {
                val selectedCategory = categories[selectedCategoryIndex]
                val selectedIds = multiSelectHelper.getSelectedIds()
                val notesToMove = noteAdapter.currentList.filter { it.id in selectedIds }
                
                notesToMove.forEach { note ->
                    viewModel.updateNote(note.copy(
                        categoryId = selectedCategory.id,
                        updatedAt = System.currentTimeMillis()
                    ))
                }
                
                Toast.makeText(
                    this, 
                    getString(R.string.updated_notes_count, notesToMove.size), 
                    Toast.LENGTH_SHORT
                ).show()
                multiSelectHelper.clearSelection()
            }
        }
        
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }
    
    private fun setupSwipeActions() {
        val swipeHelper = object : SwipeHelper(
            onSwipeLeft = { viewHolder, position ->
                if (!multiSelectHelper.isInMultiSelectMode()) {
                    handleSwipeLeft(position)
                }
            },
            onSwipeRight = { viewHolder, position ->
                if (!multiSelectHelper.isInMultiSelectMode()) {
                    handleSwipeRight(position)
                }
            },
            swipeLeftAction = SwipeHelper.SwipeAction.ARCHIVE,
            swipeRightAction = SwipeHelper.SwipeAction.PIN
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                // Disable drag in multi-select mode
                return !multiSelectHelper.isInMultiSelectMode() && super.onMove(recyclerView, viewHolder, target)
            }
            
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                // Disable swipe in multi-select mode
                return if (multiSelectHelper.isInMultiSelectMode()) 1.1f else super.getSwipeThreshold(viewHolder)
            }
        }
        
        val itemTouchHelper = ItemTouchHelper(swipeHelper)
        itemTouchHelper.attachToRecyclerView(binding.notesRecyclerView)
    }
    
    private fun handleSwipeLeft(position: Int) {
        val note = noteAdapter.currentList.getOrNull(position)
        note?.let {
            if (it.isArchived) {
                // If already archived, move to trash
                viewModel.moveToTrash(it.id)
                Toast.makeText(this, "Moved to trash", Toast.LENGTH_SHORT).show()
            } else {
                // Archive the note
                viewModel.updateNote(it.copy(isArchived = true, updatedAt = System.currentTimeMillis()))
                Toast.makeText(this, R.string.note_archived_toast, Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun handleSwipeRight(position: Int) {
        val note = noteAdapter.currentList.getOrNull(position)
        note?.let {
            // Toggle pin status
            val newPinStatus = !it.isPinned
            viewModel.updateNote(it.copy(isPinned = newPinStatus, updatedAt = System.currentTimeMillis()))
            val messageResId = if (newPinStatus) R.string.note_pinned else R.string.note_unpinned
            Toast.makeText(this, getString(messageResId), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSearch() {
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                viewModel.setSearchQuery(s.toString())
            }
        })
    }

    private fun setupFab() {
        binding.fabAddNote.setOnClickListener {
            val intent = Intent(this, NoteEditorActivity::class.java)
            startActivity(intent)
        }
    }

    private var isFirstLoad = true

    private fun observeData() {
        viewModel.getFilteredNotes().observe(this) { notes ->
            noteAdapter.submitList(notes)

            val isEmpty = notes.isEmpty()
            
            // Update empty state message based on current filter mode
            if (isEmpty) {
                val emptyMessageResId = when (viewModel.currentFilterMode.value) {
                    MainViewModel.FilterMode.ARCHIVED -> R.string.no_notes
                    MainViewModel.FilterMode.DRAFTS -> R.string.no_notes
                    MainViewModel.FilterMode.FAVORITES -> R.string.no_notes
                    else -> R.string.no_notes
                }
                binding.emptyStateTextView.text = getString(emptyMessageResId)
                binding.emptyStateTextView.visibility = View.VISIBLE
                binding.notesRecyclerView.visibility = View.GONE
            } else {
                binding.emptyStateTextView.visibility = View.GONE
                binding.notesRecyclerView.visibility = View.VISIBLE
            }
        }

        viewModel.allCategories.observe(this) { categories ->
            updateCategoryChips(categories)
        }
    }

    private fun updateCategoryChips(categories: List<Category>) {
        binding.categoryChipGroup.removeAllViews()

        // Add "All Notes" chip
        val allChip = Chip(this).apply {
            text = getString(R.string.all_notes)
            isCheckable = true
            isChecked = viewModel.currentCategoryFilter.value == null
            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    viewModel.setCategoryFilter(null)
                }
            }
        }
        binding.categoryChipGroup.addView(allChip)

        // Add category chips
        categories.forEach { category ->
            val chip = Chip(this).apply {
                text = category.name
                isCheckable = true
                isChecked = viewModel.currentCategoryFilter.value == category.id
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        viewModel.setCategoryFilter(category.id)
                    }
                }
            }
            binding.categoryChipGroup.addView(chip)
        }
    }

    private fun showDeleteConfirmation(note: Note) {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_delete)
            .setMessage("Move this note to trash? It will be permanently deleted after 30 days.")
            .setPositiveButton("Move to Trash") { _, _ ->
                viewModel.moveToTrash(note.id)
                Toast.makeText(this, "Note moved to trash", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun showManageCategoriesDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.manage_categories)

        val view = layoutInflater.inflate(R.layout.dialog_add_category, null)
        val categoryNameEditText = view.findViewById<TextInputEditText>(R.id.categoryNameEditText)

        builder.setView(view)
        builder.setPositiveButton(R.string.add_category) { _, _ ->
            val name = categoryNameEditText.text?.toString()?.trim()
            if (name.isNullOrEmpty()) {
                Toast.makeText(this, R.string.title_required, Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            // Check for duplicates (case-insensitive)
            val existingCategories = viewModel.allCategories.value ?: emptyList()
            val isDuplicate = existingCategories.any { it.name.equals(name, ignoreCase = true) }

            if (isDuplicate) {
                Toast.makeText(this, getString(R.string.category_already_exists, name), Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            viewModel.insertCategory(Category(name = name)) {
                Toast.makeText(this, R.string.category_added, Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton(R.string.cancel, null)

        val dialog = builder.create()
        dialog.show()
    }

    private fun showManageTagsDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.manage_tags)

        val view = layoutInflater.inflate(R.layout.dialog_add_tag, null)
        val tagNameEditText = view.findViewById<TextInputEditText>(R.id.tagNameEditText)

        builder.setView(view)
        builder.setPositiveButton(R.string.add_tag) { _, _ ->
            val name = tagNameEditText.text?.toString()?.trim()
            if (name.isNullOrEmpty()) {
                Toast.makeText(this, R.string.title_required, Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            // Check for duplicates (case-insensitive)
            val existingTags = viewModel.allTags.value ?: emptyList()
            val isDuplicate = existingTags.any { it.name.equals(name, ignoreCase = true) }

            if (isDuplicate) {
                Toast.makeText(this, getString(R.string.tag_already_exists, name), Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            viewModel.insertTag(Tag(name = name)) {
                Toast.makeText(this, R.string.tag_added, Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton(R.string.cancel, null)

        val dialog = builder.create()
        dialog.show()
    }

    private fun exportNotes(uri: android.net.Uri) {
        // Get current values from LiveData - they should be observed and non-null at this point
        val notes = viewModel.allNotes.value ?: emptyList()
        val categories = viewModel.allCategories.value ?: emptyList()
        val tags = viewModel.allTags.value ?: emptyList()

        Log.d("MainActivity", "=== EXPORT STARTED ===")
        Log.d("MainActivity", "Data: ${notes.size} notes, ${categories.size} categories, ${tags.size} tags")
        Log.d("MainActivity", "Password: ${if (pendingExportPassword != null) "SET" else "NULL"}")

        if (notes.isEmpty() && categories.isEmpty() && tags.isEmpty()) {
            Toast.makeText(this, R.string.no_notes, Toast.LENGTH_SHORT).show()
            clearPassword()
            return
        }

        // Convert CharArray to String for export helper, then clear immediately after use
        val passwordString = pendingExportPassword?.let { String(it) }

        Log.d("MainActivity", "Calling exportNotesEncrypted...")
        val success = NoteExportImportHelper.exportNotesEncrypted(
            this, uri, notes, categories, tags, passwordString
        )

        Log.d("MainActivity", "Export result: ${if (success) "SUCCESS" else "FAILED"}")

        if (success) {
            val encryptionStatus = if (passwordString != null) "(Encriptado) " else ""
            val message = if (notes.size > 0) {
                "${notes.size} ${encryptionStatus}${getString(R.string.export_success)}"
            } else {
                "${encryptionStatus}${getString(R.string.export_success)}"
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            Log.d("MainActivity", "Toast shown: $message")
        } else {
            Toast.makeText(this, R.string.export_error, Toast.LENGTH_SHORT).show()
            Log.e("MainActivity", "Export failed!")
        }

        // Securely clear password from memory
        clearPassword()
        Log.d("MainActivity", "=== EXPORT COMPLETED ===")
    }

    /**
     * Securely clears the stored password by zeroing out the CharArray
     */
    private fun clearPassword() {
        pendingExportPassword?.fill('0') // Overwrite with zeros
        pendingExportPassword = null
    }

    private fun importNotes(uri: android.net.Uri) {
        // First, try to read the file to check if it's encrypted
        val inputStream = contentResolver.openInputStream(uri)
        val rawData = inputStream?.readBytes()
        inputStream?.close()

        if (rawData == null || rawData.isEmpty()) {
            Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show()
            return
        }

        // Check if file is encrypted
        if (com.example.notetakingapp.util.EncryptionHelper.isEncrypted(rawData)) {
            // File is encrypted - show password dialog
            showImportPasswordDialog(uri)
            return
        }

        // Not encrypted - proceed with normal import
        performImport(uri, null)
    }

    private fun importNotesEncrypted(uri: android.net.Uri, password: String) {
        performImport(uri, password)
    }

    private fun performImport(uri: android.net.Uri, password: String?) {
        val importData = NoteExportImportHelper.importNotesEncrypted(this, uri, password)
        if (importData != null) {
            var importedCount = 0

            // Import categories first (avoid duplicates by name)
            val existingCategories = mutableSetOf<String>()
            viewModel.allCategories.value?.forEach { cat ->
                existingCategories.add(cat.name.lowercase())
            }

            importData.categories.forEach { category ->
                if (!existingCategories.contains(category.name.lowercase())) {
                    viewModel.insertCategory(category) {}
                    existingCategories.add(category.name.lowercase())
                }
            }

            // Import tags (avoid duplicates by name)
            val existingTags = mutableSetOf<String>()
            viewModel.allTags.value?.forEach { tag ->
                existingTags.add(tag.name.lowercase())
            }

            importData.tags.forEach { tag ->
                if (!existingTags.contains(tag.name.lowercase())) {
                    viewModel.insertTag(tag) {}
                    existingTags.add(tag.name.lowercase())
                }
            }

            // Import notes
            importData.notes.forEach { note ->
                viewModel.insertNote(note.copy(id = 0)) {
                    importedCount++
                }
            }

            if (importedCount > 0) {
                Toast.makeText(this, "$importedCount ${getString(R.string.import_success)}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        
        // Show "All Notes" option only when in a filtered view
        val allNotesItem = menu.findItem(R.id.action_all_notes)
        val currentMode = viewModel.currentFilterMode.value
        allNotesItem?.isVisible = currentMode != MainViewModel.FilterMode.ALL_NOTES
        
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_manage_categories -> {
                showManageCategoriesDialog()
                true
            }
            R.id.action_manage_tags -> {
                showManageTagsDialog()
                true
            }
            R.id.action_export -> {
                showExportPasswordDialog()
                true
            }
            R.id.action_import -> {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                }
                importLauncher.launch(intent)
                true
            }
            R.id.action_archived -> {
                showArchivedNotes()
                true
            }
            R.id.action_drafts -> {
                showDrafts()
                true
            }
            R.id.action_favorites -> {
                showFavorites()
                true
            }
            R.id.action_calendar -> {
                showCalendarView()
                true
            }
            R.id.action_all_notes -> {
                showAllNotes()
                true
            }
            R.id.action_view_mode -> {
                toggleViewMode()
                true
            }
            R.id.action_sort -> {
                showSortDialog()
                true
            }
            R.id.action_select_multiple -> {
                toggleSelectionMode()
                true
            }
            R.id.action_search_advanced -> {
                showAdvancedSearchDialog()
                true
            }
            R.id.action_statistics -> {
                startActivity(Intent(this, StatisticsActivity::class.java))
                true
            }
            R.id.action_trash -> {
                startActivity(Intent(this, TrashActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun toggleViewMode() {
        lifecycleScope.launch {
            val newMode = if (isGridView) "list" else "grid"
            mainPreferencesManager.updateViewMode(newMode)
            // The collect block in onCreate will handle the UI update automatically
            val modeTextResId = if (newMode == "grid") R.string.view_grid_label else R.string.view_list_label
            Toast.makeText(this@MainActivity, getString(R.string.switched_to_view, getString(modeTextResId)), Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Applies the sort order from preferences and updates the UI
     */
    private fun applySortOrder(order: String) {
        viewModel.setSortOrder(order)
        // Force refresh by updating the adapter's sort state
        noteAdapter.notifyDataSetChanged()
    }
    
    /**
     * Applies the color scheme from preferences
     */
    private fun applyColorScheme(scheme: String) {
        // Color scheme is applied through the theme system.
        // When changed, we need to recreate the activity to apply new colors.
        // Only recreate if not already in the process of recreating
        if (!isRecreating) {
            isRecreating = true
            recreate()
        }
    }

    private fun showSortDialog() {
        val sortOptions = arrayOf(
            getString(R.string.sort_by_updated),
            getString(R.string.sort_by_title),
            getString(R.string.sort_by_created),
            getString(R.string.sort_by_category)
        )

        // Get current sort order to show selected item
        val currentSortOrder = viewModel.currentSortOrder.value ?: "updated"
        val selectedIndex = when (currentSortOrder) {
            "updated" -> 0
            "title" -> 1
            "created" -> 2
            "category" -> 3
            else -> 0
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.sort_order)
            .setSingleChoiceItems(sortOptions, selectedIndex) { dialog, which ->
                // Apply sorting in ViewModel
                val sortType = when (which) {
                    0 -> "updated"
                    1 -> "title"
                    2 -> "created"
                    3 -> "category"
                    else -> "updated"
                }
                viewModel.setSortOrder(sortType)
                lifecycleScope.launch {
                    mainPreferencesManager.updateSortOrder(sortType)
                }
                Toast.makeText(this, "${getString(R.string.sorted_by)}: ${sortOptions[which]}", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .show()
    }

    private fun toggleSelectionMode() {
        if (multiSelectHelper.isInMultiSelectMode()) {
            multiSelectHelper.clearSelection()
            supportActionBar?.title = getString(R.string.app_name)
            Toast.makeText(this, R.string.selection_mode_disabled, Toast.LENGTH_SHORT).show()
        } else {
            // Actually start multi-select mode from menu
            multiSelectHelper.startMultiSelectMode(noteAdapter)
            noteAdapter.notifyDataSetChanged()
            Toast.makeText(this, R.string.selection_mode_enabled, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAdvancedSearchDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.advanced_search)
        
        val view = layoutInflater.inflate(R.layout.dialog_add_category, null)
        val searchEditText = view.findViewById<TextInputEditText>(R.id.categoryNameEditText)
        searchEditText.hint = getString(R.string.search_notes)
        
        builder.setView(view)
        
        // Add date range options (simplified - just showing the dialog structure)
        val options = arrayOf(
            getString(R.string.today),
            getString(R.string.this_week),
            getString(R.string.last_month),
            getString(R.string.last_year)
        )
        
        var selectedOption = 0
        builder.setSingleChoiceItems(options, 0) { _, which ->
            selectedOption = which
        }
        
        builder.setPositiveButton(R.string.search_notes) { _, _ ->
            val query = searchEditText.text?.toString()?.trim() ?: ""
            if (query.isNotEmpty()) {
                viewModel.setSearchQuery(query)
            }
        }
        
        builder.setNegativeButton(R.string.cancel, null)
        builder.show()
    }
    
    private fun showArchivedNotes() {
        viewModel.setFilterMode(MainViewModel.FilterMode.ARCHIVED)
        viewModel.setCategoryFilter(null)
        viewModel.setSearchQuery("")
        currentViewTitle = getString(R.string.archived)
        supportActionBar?.title = currentViewTitle
        
        // Update menu to show "All Notes" option
        invalidateOptionsMenu()
        
        Toast.makeText(this, getString(R.string.archived_notes_count, 
            noteAdapter.currentList.size), Toast.LENGTH_SHORT).show()
    }
    
    private fun showDrafts() {
        viewModel.setFilterMode(MainViewModel.FilterMode.DRAFTS)
        viewModel.setCategoryFilter(null)
        viewModel.setSearchQuery("")
        currentViewTitle = getString(R.string.drafts)
        supportActionBar?.title = currentViewTitle
        
        invalidateOptionsMenu()
        
        Toast.makeText(this, getString(R.string.drafts_label), Toast.LENGTH_SHORT).show()
    }
    
    private fun showFavorites() {
        viewModel.setFilterMode(MainViewModel.FilterMode.FAVORITES)
        viewModel.setCategoryFilter(null)
        viewModel.setSearchQuery("")
        currentViewTitle = getString(R.string.favorites)
        supportActionBar?.title = currentViewTitle
        
        invalidateOptionsMenu()
        
        Toast.makeText(this, R.string.pinned, Toast.LENGTH_SHORT).show()
    }
    
    private fun showCalendarView() {
        // Show notes organized by date (simplified calendar view)
        val notes = viewModel.getFilteredNotes().value ?: emptyList()
        
        if (notes.isEmpty()) {
            Toast.makeText(this, R.string.no_notes, Toast.LENGTH_SHORT).show()
            return
        }
        
        // Group notes by date
        val groupedNotes = notes.groupBy { note ->
            val date = java.util.Date(note.createdAt)
            val dateFormat = android.text.format.DateFormat.getLongDateFormat(this)
            dateFormat.format(date)
        }
        
        // Create a simple list dialog showing dates and note counts
        val dates = groupedNotes.keys.toTypedArray()
        val noteCounts = groupedNotes.values.map { it.size }.toIntArray()
        
        val displayItems = dates.mapIndexed { index, date ->
            "$date (${noteCounts[index]} ${getString(R.string.notes_created)})"
        }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle(R.string.calendar_view)
            .setItems(displayItems) { _, which ->
                val selectedDate = dates[which]
                val notesOnDate = groupedNotes[selectedDate]
                notesOnDate?.let {
                    noteAdapter.submitList(it)
                    supportActionBar?.title = selectedDate
                }
            }
            .setPositiveButton(R.string.all_notes) { _, _ ->
                // Reset to show all notes
                viewModel.setFilterMode(MainViewModel.FilterMode.ALL_NOTES)
                supportActionBar?.title = getString(R.string.app_name)
            }
            .show()
    }
    
    private fun showAllNotes() {
        viewModel.setFilterMode(MainViewModel.FilterMode.ALL_NOTES)
        viewModel.setCategoryFilter(null)
        viewModel.setSearchQuery("")
        currentViewTitle = getString(R.string.app_name)
        supportActionBar?.title = currentViewTitle
        
        invalidateOptionsMenu()
    }

    /**
     * Shows dialog to ask for export password (optional)
     */
    private fun showExportPasswordDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.protect_export)
        builder.setMessage(R.string.protect_export_message)

        val input = EditText(this)
        input.hint = getString(R.string.password_optional)
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        
        val container = android.widget.LinearLayout(this)
        container.orientation = android.widget.LinearLayout.VERTICAL
        container.setPadding(50, 40, 50, 10)
        container.addView(input)
        
        builder.setView(container)
        
        builder.setPositiveButton(R.string.encrypted) { _, _ ->
            val password = input.text?.toString()?.trim()
            if (!password.isNullOrEmpty()) {
                android.util.Log.d("MainActivity", "Starting encrypted export with password")
                startEncryptedExport(password)
            } else {
                android.widget.Toast.makeText(this, R.string.no_password_exporting_plain, android.widget.Toast.LENGTH_LONG).show()
                startPlainExport()
            }
        }
        
        builder.setNeutralButton(R.string.not_encrypted) { _, _ ->
            android.util.Log.d("MainActivity", "Starting plain export")
            startPlainExport()
        }
        
        builder.setNegativeButton(R.string.cancel, null)

        val dialog = builder.create()
        dialog.show()
    }

    /**
     * Start export with encryption
     */
    private fun startEncryptedExport(password: String) {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "notes_export_encrypted_${System.currentTimeMillis()}.json")
        }

        // Store password temporarily for use in export function
        pendingExportPassword = password.toCharArray()
        exportLauncher.launch(intent)
    }

    /**
     * Start export without encryption
     */
    private fun startPlainExport() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "notes_export_${System.currentTimeMillis()}.json")
        }
        pendingExportPassword = null
        exportLauncher.launch(intent)
    }

    /**
     * Shows dialog to ask for import password if file is encrypted
     */
    private fun showImportPasswordDialog(uri: android.net.Uri) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(R.string.encrypted_file)
        builder.setMessage(R.string.encrypted_file_message)

        val passwordEditText = EditText(this)
        passwordEditText.hint = getString(R.string.password)
        passwordEditText.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        passwordEditText.setPadding(50, 40, 50, 10)

        builder.setView(passwordEditText)
        builder.setPositiveButton(R.string.decrypt_and_import) { _, _ ->
            val password = passwordEditText.text?.toString()?.trim()
            if (!password.isNullOrEmpty()) {
                importNotesEncrypted(uri, password)
            } else {
                Toast.makeText(this, R.string.password_required, Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton(R.string.cancel, null)

        val dialog = builder.create()
        dialog.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Securely clear sensitive data
        clearPassword()
    }
}
