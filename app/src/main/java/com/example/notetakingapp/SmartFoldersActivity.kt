package com.example.notetakingapp

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.data.local.*
import com.example.notetakingapp.data.model.*
import com.example.notetakingapp.databinding.ActivitySmartFoldersBinding
import com.example.notetakingapp.databinding.DialogCreateSmartFolderBinding
import com.example.notetakingapp.databinding.ItemSmartFolderBinding
import com.example.notetakingapp.util.SmartFolderHelper
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * Activity for managing smart folders with dynamic filtering
 */
class SmartFoldersActivity : BaseActivity() {

    private lateinit var binding: ActivitySmartFoldersBinding
    private lateinit var smartFolderHelper: SmartFolderHelper
    private lateinit var smartFolderDao: SmartFolderDao
    private lateinit var noteDao: NoteDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var tagDao: TagDao
    private lateinit var database: AppDatabase
    private var isRecreating = false // Flag to prevent infinite recreation loops

    private val smartFoldersAdapter = SmartFoldersAdapter(
        onFolderClick = { folder -> showFolderNotes(folder) },
        onEditClick = { folder -> editSmartFolder(folder) },
        onDeleteClick = { folder -> deleteSmartFolder(folder) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySmartFoldersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Smart Folders"
        }

        initializeDatabase()
        setupViews()
        loadSmartFolders()
        initializeSystemFolders()
    }

    override fun onResume() {
        super.onResume()
        // Reset the recreation flag after activity resumes
        isRecreating = false
    }
    
    override fun recreate() {
        if (!isRecreating) {
            isRecreating = true
            super.recreate()
        }
    }

    private fun initializeDatabase() {
        database = AppDatabase.getDatabase(this)
        smartFolderDao = database.smartFolderDao()
        noteDao = database.noteDao()
        categoryDao = database.categoryDao()
        tagDao = database.tagDao()
        smartFolderHelper = SmartFolderHelper.getInstance(this, smartFolderDao, noteDao, categoryDao, tagDao)
    }

    private fun setupViews() {
        binding.smartFoldersRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@SmartFoldersActivity)
            adapter = smartFoldersAdapter
        }

        binding.addSmartFolderFab.setOnClickListener {
            showCreateSmartFolderDialog()
        }

        binding.createFirstFolderButton.setOnClickListener {
            showCreateSmartFolderDialog()
        }
    }

    private fun loadSmartFolders() {
        lifecycleScope.launch {
            smartFolderDao.getAllSmartFolders().observe(this@SmartFoldersActivity) { folders ->
                if (folders.isEmpty()) {
                    binding.emptyStateLayout.visibility = View.VISIBLE
                    binding.smartFoldersRecyclerView.visibility = View.GONE
                } else {
                    binding.emptyStateLayout.visibility = View.GONE
                    binding.smartFoldersRecyclerView.visibility = View.VISIBLE
                    smartFoldersAdapter.submitList(folders)
                }
            }
        }
    }

    private fun initializeSystemFolders() {
        lifecycleScope.launch {
            smartFolderHelper.initializeSystemFolders()
            smartFolderHelper.updateAllFolderStats()
        }
    }

    private fun showCreateSmartFolderDialog(existingFolder: SmartFolder? = null) {
        val dialogBinding = DialogCreateSmartFolderBinding.inflate(LayoutInflater.from(this))
        val isEditing = existingFolder != null

        // Setup icon spinner
        val icons = smartFolderHelper.getAvailableIcons()
        val iconAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, icons)
        iconAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dialogBinding.iconSpinner.adapter = iconAdapter

        // Setup color chips
        val colors = smartFolderHelper.getAvailableColors()
        setupColorChips(dialogBinding, colors, existingFolder?.color ?: "#2196F3")

        if (isEditing && existingFolder != null) {
            dialogBinding.folderNameEditText.setText(existingFolder.name)
            dialogBinding.descriptionEditText.setText(existingFolder.description)

            // Set current icon
            val iconPosition = icons.indexOf(existingFolder.icon)
            if (iconPosition >= 0) {
                dialogBinding.iconSpinner.setSelection(iconPosition)
            }

            // Load filter rules
            val rules = existingFolder.getParsedFilterRules()
            setupFilterUI(dialogBinding, rules)
        } else {
            // Default filter setup
            setupFilterUI(dialogBinding, FilterRules())
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (isEditing) "Edit Smart Folder" else "Create Smart Folder")
            .setView(dialogBinding.root)
            .setPositiveButton(if (isEditing) "Update" else "Create", null) // Set to null to override
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                if (validateAndSaveFolder(dialogBinding, existingFolder)) {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun setupColorChips(dialogBinding: DialogCreateSmartFolderBinding, colors: List<String>, selectedColor: String) {
        dialogBinding.colorChipsGroup.removeAllViews()
        var selectedChipId = -1

        colors.forEachIndexed { index, color ->
            val chip = Chip(this).apply {
                text = ""
                setBackgroundColor(Color.parseColor(color))
                isCheckable = true
                id = View.generateViewId()
                val chipSize = 144 // 48dp in pixels (approx)
                layoutParams = ViewGroup.LayoutParams(chipSize, chipSize)

                if (color == selectedColor) {
                    isChecked = true
                    selectedChipId = id
                }

                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        // Uncheck other chips
                        for (i in 0 until dialogBinding.colorChipsGroup.childCount) {
                            val child = dialogBinding.colorChipsGroup.getChildAt(i)
                            if (child is Chip && child.id != id) {
                                child.isChecked = false
                            }
                        }
                    }
                }
            }
            dialogBinding.colorChipsGroup.addView(chip)
        }

        // Store selected color in tag
        dialogBinding.colorChipsGroup.tag = selectedColor
    }

    private fun getSelectedColor(dialogBinding: DialogCreateSmartFolderBinding): String {
        for (i in 0 until dialogBinding.colorChipsGroup.childCount) {
            val child = dialogBinding.colorChipsGroup.getChildAt(i)
            if (child is Chip && child.isChecked) {
                // Get the color from the background drawable
                val bgDrawable = child.background
                if (bgDrawable is android.graphics.drawable.ColorDrawable) {
                    return String.format("#%06X", 0xFFFFFF and bgDrawable.color)
                }
            }
        }
        return "#2196F3" // Default blue
    }

    private fun setupFilterUI(dialogBinding: DialogCreateSmartFolderBinding, rules: FilterRules) {
        // Category filter
        lifecycleScope.launch {
            val categories = categoryDao.getAllCategoriesSync()
            val categoryNames = listOf("Any Category") + categories.map { it.name }
            val categoryAdapter = ArrayAdapter(this@SmartFoldersActivity, android.R.layout.simple_spinner_item, categoryNames)
            categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            dialogBinding.categorySpinner.adapter = categoryAdapter

            val categoryPosition = if (rules.categoryId != null) {
                categories.indexOfFirst { it.id == rules.categoryId } + 1
            } else {
                0
            }
            dialogBinding.categorySpinner.setSelection(categoryPosition.coerceAtLeast(0))
        }

        // Date range filter
        val dateRangeTypes = DateRangeFilter.DateRangeType.values().map {
            when (it) {
                DateRangeFilter.DateRangeType.ALL -> "All Time"
                DateRangeFilter.DateRangeType.TODAY -> "Today"
                DateRangeFilter.DateRangeType.THIS_WEEK -> "This Week"
                DateRangeFilter.DateRangeType.THIS_MONTH -> "This Month"
                DateRangeFilter.DateRangeType.LAST_30_DAYS -> "Last 30 Days"
                DateRangeFilter.DateRangeType.LAST_90_DAYS -> "Last 90 Days"
                DateRangeFilter.DateRangeType.THIS_YEAR -> "This Year"
                DateRangeFilter.DateRangeType.CUSTOM -> "Custom Range"
            }
        }
        val dateRangeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, dateRangeTypes)
        dateRangeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dialogBinding.dateRangeSpinner.adapter = dateRangeAdapter

        val dateRangePosition = rules.dateRange?.type?.ordinal ?: 0
        dialogBinding.dateRangeSpinner.setSelection(dateRangePosition)

        // Text contains filter
        dialogBinding.containsTextEditText.setText(rules.containsText ?: "")

        // Boolean filters
        dialogBinding.isPinnedSwitch.isChecked = rules.isPinned ?: false
        dialogBinding.hasAttachmentsSwitch.isChecked = rules.hasAttachments ?: false
        dialogBinding.hasReminderSwitch.isChecked = rules.hasReminder ?: false

        // Word count filters
        dialogBinding.minWordCountEditText.setText(rules.minWordCount?.toString() ?: "")
        dialogBinding.maxWordCountEditText.setText(rules.maxWordCount?.toString() ?: "")

        // Exclude options
        dialogBinding.excludeArchivedSwitch.isChecked = rules.excludeArchived
        dialogBinding.excludePrivateSwitch.isChecked = rules.excludePrivate
    }

    private fun validateAndSaveFolder(dialogBinding: DialogCreateSmartFolderBinding, existingFolder: SmartFolder?): Boolean {
        val name = dialogBinding.folderNameEditText.text?.toString()?.trim()
        if (name.isNullOrEmpty()) {
            dialogBinding.folderNameEditText.error = "Name is required"
            return false
        }

        val description = dialogBinding.descriptionEditText.text?.toString()?.trim()
        val icon = dialogBinding.iconSpinner.selectedItem?.toString()
        val color = getSelectedColor(dialogBinding)

        // Build filter rules
        val categoryId = if (dialogBinding.categorySpinner.selectedItemPosition > 0) {
            // Get actual category ID (would need to fetch from adapter)
            null // Simplified for now
        } else null

        val dateRangeType = DateRangeFilter.DateRangeType.values()[dialogBinding.dateRangeSpinner.selectedItemPosition]
        val dateRange = if (dateRangeType != DateRangeFilter.DateRangeType.ALL) {
            DateRangeFilter(type = dateRangeType)
        } else null

        val containsText = dialogBinding.containsTextEditText.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val isPinned = if (dialogBinding.isPinnedSwitch.isChecked) true else null
        val hasAttachments = if (dialogBinding.hasAttachmentsSwitch.isChecked) true else null
        val hasReminder = if (dialogBinding.hasReminderSwitch.isChecked) true else null

        val minWordCount = dialogBinding.minWordCountEditText.text?.toString()?.trim()?.toIntOrNull()
        val maxWordCount = dialogBinding.maxWordCountEditText.text?.toString()?.trim()?.toIntOrNull()

        val excludeArchived = dialogBinding.excludeArchivedSwitch.isChecked
        val excludePrivate = dialogBinding.excludePrivateSwitch.isChecked

        val filterRules = FilterRules(
            categoryId = categoryId,
            dateRange = dateRange,
            containsText = containsText,
            isPinned = isPinned,
            hasAttachments = hasAttachments,
            hasReminder = hasReminder,
            minWordCount = minWordCount,
            maxWordCount = maxWordCount,
            excludeArchived = excludeArchived,
            excludePrivate = excludePrivate
        )

        // Validate
        val validation = smartFolderHelper.validateFilterRules(filterRules)
        if (!validation.isValid) {
            AlertDialog.Builder(this)
                .setTitle("Validation Error")
                .setMessage(validation.errorMessage)
                .setPositiveButton("OK", null)
                .show()
            return false
        }

        // Save
        lifecycleScope.launch {
            if (existingFolder != null) {
                val updated = existingFolder.copy(
                    name = name,
                    description = description,
                    filterRules = com.google.gson.Gson().toJson(filterRules),
                    icon = icon,
                    color = color,
                    updatedAt = System.currentTimeMillis()
                )
                smartFolderDao.updateSmartFolder(updated)
                Toast.makeText(this@SmartFoldersActivity, "Smart folder updated", Toast.LENGTH_SHORT).show()
            } else {
                smartFolderHelper.createSmartFolder(
                    name = name,
                    description = description,
                    filterRules = filterRules,
                    icon = icon,
                    color = color
                )
                Toast.makeText(this@SmartFoldersActivity, "Smart folder created", Toast.LENGTH_SHORT).show()
            }

            // Update stats
            smartFolderHelper.updateAllFolderStats()
        }

        return true
    }

    private fun editSmartFolder(folder: SmartFolder) {
        if (folder.isSystem) {
            Toast.makeText(this, "System folders cannot be edited", Toast.LENGTH_SHORT).show()
            return
        }
        showCreateSmartFolderDialog(folder)
    }

    private fun deleteSmartFolder(folder: SmartFolder) {
        AlertDialog.Builder(this)
            .setTitle("Delete Smart Folder")
            .setMessage("Are you sure you want to delete '${folder.name}'? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    val deleted = smartFolderHelper.deleteSmartFolder(folder)
                    if (deleted) {
                        Toast.makeText(this@SmartFoldersActivity, "Smart folder deleted", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SmartFoldersActivity, "Cannot delete system folder", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showFolderNotes(folder: SmartFolder) {
        // Navigate to MainActivity with filter for this smart folder
        val intent = android.content.Intent(this, MainActivity::class.java).apply {
            putExtra("SMART_FOLDER_ID", folder.id)
            putExtra("SMART_FOLDER_NAME", folder.name)
        }
        startActivity(intent)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Adapter for smart folders list
    inner class SmartFoldersAdapter(
        private val onFolderClick: (SmartFolder) -> Unit,
        private val onEditClick: (SmartFolder) -> Unit,
        private val onDeleteClick: (SmartFolder) -> Unit
    ) : RecyclerView.Adapter<SmartFoldersAdapter.ViewHolder>() {

        private var folders = listOf<SmartFolder>()

        fun submitList(newFolders: List<SmartFolder>) {
            folders = newFolders
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemSmartFolderBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(folders[position])
        }

        override fun getItemCount() = folders.size

        inner class ViewHolder(
            private val binding: ItemSmartFolderBinding
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(folder: SmartFolder) {
                binding.folderNameText.text = folder.name
                binding.folderDescriptionText.text = folder.description ?: "No description"
                binding.noteCountText.text = "${folder.noteCount} notes"

                // Set color indicator
                try {
                    binding.colorIndicator.setBackgroundColor(Color.parseColor(folder.color))
                } catch (e: Exception) {
                    binding.colorIndicator.setBackgroundColor(Color.parseColor("#2196F3"))
                }

                // Show system badge
                binding.systemBadge.visibility = if (folder.isSystem) View.VISIBLE else View.GONE

                binding.root.setOnClickListener { onFolderClick(folder) }
                binding.editButton.setOnClickListener { onEditClick(folder) }
                binding.deleteButton.setOnClickListener {
                    if (!folder.isSystem) {
                        onDeleteClick(folder)
                    }
                }
            }
        }
    }
}
