package com.example.socialapp.feature_socialApp.feature_notification.presentation

import android.graphics.Canvas
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

class SwipeToDeleteCallback(
    private val onItemSwiped: (position: Int) -> Unit
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ) = false

    // The swipe must travel 40% of the width, so a light brush never deletes anything
    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = 0.4f

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val position = viewHolder.bindingAdapterPosition
        if (position != RecyclerView.NO_POSITION) onItemSwiped(position)
    }

    // Tell ItemTouchHelper to move only the foreground, not the whole row
    override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
        if (viewHolder is NotificationAdapter.NotificationViewHolder) {
            getDefaultUIUtil().onSelected(viewHolder.foregroundView)
        }
    }

    override fun onChildDraw(
        c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
        dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
    ) {
        if (viewHolder !is NotificationAdapter.NotificationViewHolder) {
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            return
        }
        updateDeleteIndicator(viewHolder, dX)
        getDefaultUIUtil().onDraw(
            c, recyclerView, viewHolder.foregroundView, dX, dY, actionState, isCurrentlyActive
        )
    }

    override fun onChildDrawOver(
        c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder?,
        dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
    ) {
        if (viewHolder !is NotificationAdapter.NotificationViewHolder) {
            super.onChildDrawOver(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            return
        }
        getDefaultUIUtil().onDrawOver(
            c, recyclerView, viewHolder.foregroundView, dX, dY, actionState, isCurrentlyActive
        )
    }

    // Runs when the swipe ends (completed or cancelled): reset the row for recycling
    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        if (viewHolder is NotificationAdapter.NotificationViewHolder) {
            getDefaultUIUtil().clearView(viewHolder.foregroundView)
            viewHolder.deleteIconStart.alpha = 0f
            viewHolder.deleteIconEnd.alpha = 0f
        } else {
            super.clearView(recyclerView, viewHolder)
        }
    }

    // The icon on the side being revealed fades and scales in as the finger moves
    private fun updateDeleteIndicator(holder: NotificationAdapter.NotificationViewHolder, dX: Float) {
        val width = holder.itemView.width.takeIf { it > 0 } ?: return
        val progress = (abs(dX) / width).coerceIn(0f, 1f)
        val visibility = (progress / ICON_FULL_AT).coerceIn(0f, 1f)
        val scale = ICON_MIN_SCALE + (1f - ICON_MIN_SCALE) * visibility

        // Swiping right reveals the left (start) icon; swiping left reveals the right (end) icon
        holder.deleteIconStart.alpha = if (dX > 0) visibility else 0f
        holder.deleteIconEnd.alpha = if (dX < 0) visibility else 0f
        holder.deleteIconStart.scaleX = scale
        holder.deleteIconStart.scaleY = scale
        holder.deleteIconEnd.scaleX = scale
        holder.deleteIconEnd.scaleY = scale
    }

    private companion object {
        const val ICON_FULL_AT = 0.25f   // icon is fully visible after 25% of the width
        const val ICON_MIN_SCALE = 0.6f
    }
}