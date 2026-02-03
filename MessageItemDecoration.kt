package com.yourcompany.mymessenger.presentation.chat.adapter

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.mymessenger.presentation.chat.adapter.MessageAdapter.Companion.VIEW_TYPE_DATE_SEPARATOR
import com.yourcompany.mymessenger.presentation.chat.adapter.MessageAdapter.Companion.VIEW_TYPE_MY_MESSAGE
import com.yourcompany.mymessenger.presentation.chat.adapter.MessageAdapter.Companion.VIEW_TYPE_OTHER_MESSAGE
import com.yourcompany.mymessenger.presentation.chat.adapter.MessageAdapter.Companion.VIEW_TYPE_SYSTEM_MESSAGE

class MessageItemDecoration : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        super.getItemOffsets(outRect, view, parent, state)

        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val adapter = parent.adapter as? MessageAdapter ?: return
        val viewType = adapter.getItemViewType(position)

        when (viewType) {
            VIEW_TYPE_MY_MESSAGE, VIEW_TYPE_OTHER_MESSAGE -> {
                outRect.top = 4.dpToPx(view.context)
                outRect.bottom = 4.dpToPx(view.context)
                outRect.left = 8.dpToPx(view.context)
                outRect.right = 8.dpToPx(view.context)
            }
            VIEW_TYPE_DATE_SEPARATOR -> {
                outRect.top = 16.dpToPx(view.context)
                outRect.bottom = 16.dpToPx(view.context)
            }
            VIEW_TYPE_SYSTEM_MESSAGE -> {
                outRect.top = 8.dpToPx(view.context)
                outRect.bottom = 8.dpToPx(view.context)
            }
        }
    }

    private fun Int.dpToPx(context: android.content.Context): Int {
        return (this * context.resources.displayMetrics.density).toInt()
    }
}