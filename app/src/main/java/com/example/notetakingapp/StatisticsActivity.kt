package com.example.notetakingapp

import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.notetakingapp.data.local.AppDatabase
import com.example.notetakingapp.util.NoteStatisticsUtils
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * Activity to display note statistics with charts
 */
class StatisticsActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    
    // Statistic TextViews
    private lateinit var totalNotesText: TextView
    private lateinit var totalWordsText: TextView
    private lateinit var avgReadTimeText: TextView
    private lateinit var archivedCountText: TextView
    private lateinit var pinnedCountText: TextView
    private lateinit var draftsCountText: TextView
    
    // Charts
    private lateinit var categoryPieChart: PieChart
    private lateinit var notesPerWeekBarChart: BarChart
    private lateinit var tagUsageBarChart: BarChart

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)

        database = AppDatabase.getDatabase(application)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.statistics)

        initializeViews()
        loadStatistics()
    }

    private fun initializeViews() {
        totalNotesText = findViewById(R.id.totalNotesText)
        totalWordsText = findViewById(R.id.totalWordsText)
        avgReadTimeText = findViewById(R.id.avgReadTimeText)
        archivedCountText = findViewById(R.id.archivedCountText)
        pinnedCountText = findViewById(R.id.pinnedCountText)
        draftsCountText = findViewById(R.id.draftsCountText)

        categoryPieChart = findViewById(R.id.categoryPieChart)
        notesPerWeekBarChart = findViewById(R.id.notesPerWeekBarChart)
        tagUsageBarChart = findViewById(R.id.tagUsageBarChart)
    }

    private fun loadStatistics() {
        CoroutineScope(Dispatchers.IO).launch {
            val allNotes = database.noteDao().getAllNotesSync()
            val categories = database.categoryDao().getAllCategoriesSync()
            val tags = database.tagDao().getAllTagsSync()

            // Calculate total statistics
            val totalStats = NoteStatisticsUtils.calculateTotalStats(allNotes)

            // Calculate category distribution - group notes by category
            val categoryStats = allNotes.groupBy { note ->
                note.categoryId?.toString() ?: getString(R.string.uncategorized)
            }.mapValues { (_, notes) -> notes.size }

            // Get counts for different statuses
            val archivedCount = allNotes.count { it.isArchived }
            val pinnedCount = allNotes.count { it.isPinned }
            val draftsCount = allNotes.count { it.isDraft }

            withContext(Dispatchers.Main) {
                // Display basic statistics
                totalNotesText.text = "${allNotes.size}"
                totalWordsText.text = "${totalStats.totalWords}"
                avgReadTimeText.text = NoteStatisticsUtils.formatReadingTime(
                    if (allNotes.isNotEmpty()) totalStats.totalReadingTimeSeconds / allNotes.size else 0
                )
                archivedCountText.text = "$archivedCount"
                pinnedCountText.text = "$pinnedCount"
                draftsCountText.text = "$draftsCount"

                // Render charts
                renderCategoryPieChart(categoryStats)
                renderNotesPerWeekChart(allNotes)
                renderTagUsageChart(tags)
            }
        }
    }

    private fun renderCategoryPieChart(categoryStats: Map<String, Int>) {
        val entries = categoryStats.map { (name, count) ->
            PieEntry(count.toFloat(), name)
        }

        if (entries.isEmpty()) {
            categoryPieChart.setNoDataText(getString(R.string.no_categories_yet))
            return
        }

        val dataSet = PieDataSet(entries, getString(R.string.notes_by_category)).apply {
            colors = listOf(
                ContextCompat.getColor(this@StatisticsActivity, R.color.primary_color),
                Color.parseColor("#FF4081"),
                Color.parseColor("#4CAF50"),
                Color.parseColor("#FF9800"),
                Color.parseColor("#9C27B0"),
                Color.parseColor("#00BCD4"),
                Color.parseColor("#F44336"),
                Color.parseColor("#FFEB3B")
            )
            valueTextSize = 14f
            valueTextColor = Color.WHITE
        }

        val data = PieData(dataSet)
        categoryPieChart.data = data
        categoryPieChart.description.isEnabled = false
        categoryPieChart.legend.isEnabled = true
        categoryPieChart.animateY(1000)
        categoryPieChart.invalidate()
    }

    private fun renderNotesPerWeekChart(allNotes: List<com.example.notetakingapp.data.model.Note>) {
        // Calculate notes created per week (last 8 weeks)
        val calendar = Calendar.getInstance()
        val weeklyData = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        for (i in 7 downTo 0) {
            calendar.time = Date()
            calendar.add(Calendar.WEEK_OF_YEAR, -i)
            
            val weekStart = calendar.timeInMillis
            calendar.add(Calendar.WEEK_OF_YEAR, 1)
            val weekEnd = calendar.timeInMillis

            val count = allNotes.count { note ->
                note.createdAt >= weekStart && note.createdAt < weekEnd
            }

            weeklyData.add(BarEntry((7 - i).toFloat(), count.toFloat()))
            
            val sdf = SimpleDateFormat("MM/dd", Locale.getDefault())
            calendar.time = Date(weekStart)
            labels.add(sdf.format(Date(weekStart)))
        }

        val dataSet = BarDataSet(weeklyData, "Notes Created").apply {
            color = ContextCompat.getColor(this@StatisticsActivity, R.color.primary_color)
            valueTextSize = 12f
            valueTextColor = Color.DKGRAY
        }

        val barData = BarData(dataSet).apply {
            barWidth = 0.7f
        }

        notesPerWeekBarChart.data = barData
        notesPerWeekBarChart.apply {
            description.isEnabled = false
            setFitBars(true)
            animateY(1000)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                valueFormatter = IndexAxisValueFormatter(labels)
                labelRotationAngle = -45f
            }
            
            axisLeft.apply {
                axisMinimum = 0f
            }
            axisRight.isEnabled = false
            
            invalidate()
        }
    }

    private fun renderTagUsageChart(tags: List<com.example.notetakingapp.data.model.Tag>) {
        // Get top 10 most used tags
        val topTags = tags.sortedByDescending { it.usageCount }.take(10)

        val entries = topTags.mapIndexed { index, tag ->
            BarEntry(index.toFloat(), tag.usageCount.toFloat())
        }

        if (entries.isEmpty()) {
            tagUsageBarChart.setNoDataText("No tags yet")
            return
        }

        val labels = topTags.map { it.name }

        val dataSet = BarDataSet(entries, "Tag Usage").apply {
            color = Color.parseColor("#FF4081")
            valueTextSize = 12f
            valueTextColor = Color.DKGRAY
        }

        val barData = BarData(dataSet).apply {
            barWidth = 0.7f
        }

        tagUsageBarChart.data = barData
        tagUsageBarChart.apply {
            description.isEnabled = false
            setFitBars(true)
            animateY(1000)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                valueFormatter = IndexAxisValueFormatter(labels)
                labelRotationAngle = -45f
            }
            
            axisLeft.apply {
                axisMinimum = 0f
            }
            axisRight.isEnabled = false
            
            invalidate()
        }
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
}
