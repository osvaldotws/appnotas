package com.example.notetakingapp.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.R

/**
 * Helper class to implement swipe actions on RecyclerView items
 * Supports different actions for left and right swipes
 */
open class SwipeHelper(
    private val onSwipeLeft: (RecyclerView.ViewHolder, Int) -> Unit,
    private val onSwipeRight: (RecyclerView.ViewHolder, Int) -> Unit,
    private val swipeLeftAction: SwipeAction = SwipeAction.ARCHIVE,
    private val swipeRightAction: SwipeAction = SwipeAction.PIN
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

    enum class SwipeAction {
        ARCHIVE, DELETE, PIN, FAVORITE, NONE
    }

    private val backgroundPaint = Paint()
    private val iconPaint = Paint()
    private val textPaint = Paint().apply {
        textSize = 40f
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    init {
        iconPaint.isAntiAlias = true
        iconPaint.style = Paint.Style.FILL
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        // We don't support drag and drop
        return false
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        when (direction) {
            ItemTouchHelper.LEFT -> onSwipeLeft(viewHolder, viewHolder.adapterPosition)
            ItemTouchHelper.RIGHT -> onSwipeRight(viewHolder, viewHolder.adapterPosition)
        }
    }

    override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
    ) {
        val itemView = viewHolder.itemView
        val itemHeight = itemView.bottom - itemView.top

        if (dX > 0) {
            // Swiping to the right
            drawSwipeBackground(c, itemView, dX, itemHeight, swipeRightAction, true)
        } else {
            // Swiping to the left
            drawSwipeBackground(c, itemView, dX, itemHeight, swipeLeftAction, false)
        }

        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
    }

    private fun drawSwipeBackground(
        c: Canvas,
        itemView: View,
        dX: Float,
        itemHeight: Int,
        action: SwipeAction,
        isRightSwipe: Boolean
    ) {
        val context = itemView.context

        // Set colors based on action
        val (backgroundColor, iconResId, label) = when (action) {
            SwipeAction.ARCHIVE -> Triple(
                ContextCompat.getColor(context, R.color.swipe_archive),
                android.R.drawable.ic_menu_upload,
                context.getString(R.string.action_archive)
            )
            SwipeAction.DELETE -> Triple(
                ContextCompat.getColor(context, R.color.swipe_delete),
                android.R.drawable.ic_menu_delete,
                context.getString(R.string.action_delete)
            )
            SwipeAction.PIN -> Triple(
                ContextCompat.getColor(context, R.color.swipe_pin),
                android.R.drawable.ic_lock_idle_lock,
                context.getString(R.string.action_pin)
            )
            SwipeAction.FAVORITE -> Triple(
                ContextCompat.getColor(context, R.color.swipe_favorite),
                android.R.drawable.btn_star_big_on,
                context.getString(com.example.notetakingapp.R.string.mark_as_favorite)
            )
            SwipeAction.NONE -> Triple(Color.TRANSPARENT, 0, "")
        }

        // Draw background
        if (backgroundColor != Color.TRANSPARENT) {
            val background = ColorDrawable(backgroundColor)
            if (isRightSwipe) {
                background.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemView.bottom)
            } else {
                background.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemView.bottom)
            }
            background.draw(c)

            // Draw icon
            val icon = ContextCompat.getDrawable(context, iconResId)
            icon?.let {
                val iconMargin = (itemHeight - it.intrinsicHeight) / 2
                val iconTop = itemView.top + (itemHeight - it.intrinsicHeight) / 2
                val iconBottom = iconTop + it.intrinsicHeight

                if (isRightSwipe) {
                    val iconLeft = itemView.left + iconMargin
                    val iconRight = iconLeft + it.intrinsicWidth
                    it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                } else {
                    val iconRight = itemView.right - iconMargin
                    val iconLeft = iconRight - it.intrinsicWidth
                    it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                }
                it.draw(c)
            }

            // Draw label
            textPaint.color = Color.WHITE
            textPaint.textSize = 36f
            if (isRightSwipe) {
                c.drawText(label, itemView.left + dX / 2, itemView.top + itemHeight / 2f + 15, textPaint)
            } else {
                c.drawText(label, itemView.right + dX / 2, itemView.top + itemHeight / 2f + 15, textPaint)
            }
        }
    }

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
        return 0.7f // Require 70% swipe to trigger action
    }

    override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
        return defaultValue * 2 // Faster escape velocity
    }

    override fun getSwipeVelocityThreshold(defaultValue: Float): Float {
        return defaultValue / 2 // Slower velocity threshold for easier swipe
    }
}
