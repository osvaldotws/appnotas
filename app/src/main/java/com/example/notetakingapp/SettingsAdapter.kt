package com.example.notetakingapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Adapter for displaying settings sections and items
 */
class SettingsAdapter(
    private val onItemClick: (SettingItem) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var sections: List<SettingsSection> = emptyList()

    companion object {
        private const val TYPE_SECTION_HEADER = 0
        private const val TYPE_SETTING_ITEM = 1
    }

    fun submitList(newSections: List<SettingsSection>) {
        val diffCallback = SettingsDiffCallback(sections, newSections)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        sections = newSections
        diffResult.dispatchUpdatesTo(this)
    }

    override fun getItemViewType(position: Int): Int {
        var currentPosition = 0
        for (section in sections) {
            if (position == currentPosition) {
                return TYPE_SECTION_HEADER
            }
            currentPosition++
            if (position < currentPosition + section.items.size) {
                return TYPE_SETTING_ITEM
            }
            currentPosition += section.items.size
        }
        return TYPE_SETTING_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_SECTION_HEADER -> SectionHeaderViewHolder(
                LayoutInflater.from(parent.context).inflate(
                    R.layout.item_settings_section_header, parent, false
                )
            )
            else -> SettingItemViewHolder(
                LayoutInflater.from(parent.context).inflate(
                    R.layout.item_setting, parent, false
                ),
                onItemClick
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        var currentPosition = 0
        for (section in sections) {
            if (position == currentPosition) {
                if (holder is SectionHeaderViewHolder) {
                    holder.bind(section)
                }
                return
            }
            currentPosition++
            val itemIndex = position - currentPosition
            if (itemIndex >= 0 && itemIndex < section.items.size) {
                if (holder is SettingItemViewHolder) {
                    holder.bind(section.items[itemIndex])
                }
                return
            }
            currentPosition += section.items.size
        }
    }

    override fun getItemCount(): Int {
        return sections.sumOf { 1 + it.items.size }
    }

    class SectionHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.sectionTitleTextView)

        fun bind(section: SettingsSection) {
            titleTextView.text = section.title
        }
    }

    class SettingItemViewHolder(
        itemView: View,
        private val onItemClick: (SettingItem) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val iconImageView: ImageView = itemView.findViewById(R.id.settingIconImageView)
        private val titleTextView: TextView = itemView.findViewById(R.id.settingTitleTextView)
        private val subtitleTextView: TextView = itemView.findViewById(R.id.settingSubtitleTextView)
        private val toggleSwitch: Switch = itemView.findViewById(R.id.settingToggleSwitch)

        fun bind(item: SettingItem) {
            titleTextView.text = item.title
            subtitleTextView.text = item.subtitle
            subtitleTextView.visibility = if (item.subtitle.isEmpty()) View.GONE else View.VISIBLE

            if (item.isToggle) {
                toggleSwitch.visibility = View.VISIBLE
                toggleSwitch.isChecked = item.isChecked
                toggleSwitch.setOnCheckedChangeListener { _, isChecked ->
                    item.isChecked = isChecked
                    onItemClick(item)
                }
            } else {
                toggleSwitch.visibility = View.GONE
            }

            itemView.setOnClickListener {
                if (!item.isToggle) {
                    onItemClick(item)
                }
            }
        }
    }

    class SettingsDiffCallback(
        private val oldList: List<SettingsSection>,
        private val newList: List<SettingsSection>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldList.sumOf { 1 + it.items.size }
        override fun getNewListSize(): Int = newList.sumOf { 1 + it.items.size }

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = getItemAt(oldItemPosition, oldList)
            val newItem = getItemAt(newItemPosition, newList)
            return oldItem?.id == newItem?.id
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = getItemAt(oldItemPosition, oldList)
            val newItem = getItemAt(newItemPosition, newList)
            return oldItem == newItem
        }

        private fun getItemAt(position: Int, sections: List<SettingsSection>): SettingItem? {
            var currentPosition = 0
            for (section in sections) {
                // Skip headers
                if (position == currentPosition) {
                    currentPosition++
                    continue
                }
                val itemIndex = position - currentPosition
                if (itemIndex >= 0 && itemIndex < section.items.size) {
                    return section.items[itemIndex]
                }
                currentPosition += 1 + section.items.size
            }
            return null
        }
    }
}
