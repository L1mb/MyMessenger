package com.yourcompany.mymessenger.presentation.chat.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourcompany.mymessenger.R
import com.yourcompany.mymessenger.data.model.LocalMessage
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(
    private val listener: OnMessageClickListener
) : ListAdapter<LocalMessage, RecyclerView.ViewHolder>(MessageDiffCallback()) {

    interface OnMessageClickListener {
        fun onMessageClick(message: LocalMessage)
        fun onMessageLongClick(message: LocalMessage): Boolean
    }

    companion object {
        private const val VIEW_TYPE_MY_MESSAGE = 1
        private const val VIEW_TYPE_OTHER_MESSAGE = 2
        private const val VIEW_TYPE_DATE_SEPARATOR = 3
        private const val VIEW_TYPE_SYSTEM_MESSAGE = 4
    }

    override fun getItemViewType(position: Int): Int {
        val message = getItem(position)

        return when {
            message.isSystemMessage -> VIEW_TYPE_SYSTEM_MESSAGE
            message.isDateSeparator -> VIEW_TYPE_DATE_SEPARATOR
            message.isMine -> VIEW_TYPE_MY_MESSAGE
            else -> VIEW_TYPE_OTHER_MESSAGE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_MY_MESSAGE -> MyMessageViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_me, parent, false)
            )
            VIEW_TYPE_OTHER_MESSAGE -> OtherMessageViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_other, parent, false)
            )
            VIEW_TYPE_DATE_SEPARATOR -> DateSeparatorViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_date_separator, parent, false)
            )
            VIEW_TYPE_SYSTEM_MESSAGE -> SystemMessageViewHolder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_system_message, parent, false)
            )
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)

        when (holder) {
            is MyMessageViewHolder -> holder.bind(message)
            is OtherMessageViewHolder -> holder.bind(message)
            is DateSeparatorViewHolder -> holder.bind(message)
            is SystemMessageViewHolder -> holder.bind(message)
        }

        holder.itemView.setOnClickListener {
            listener.onMessageClick(message)
        }

        holder.itemView.setOnLongClickListener {
            listener.onMessageLongClick(message)
        }
    }

    inner class MyMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMessage: TextView = itemView.findViewById(R.id.tvMessageText)
        private val tvTime: TextView = itemView.findViewById(R.id.tvMessageTime)
        private val ivStatus: ImageView = itemView.findViewById(R.id.ivMessageStatus)

        fun bind(message: LocalMessage) {
            tvMessage.text = message.text
            tvTime.text = formatTime(message.timestamp)

            // Установка статуса сообщения
            when (message.status) {
                "sent" -> ivStatus.setImageResource(R.drawable.ic_check)
                "delivered" -> ivStatus.setImageResource(R.drawable.ic_check_double)
                "read" -> ivStatus.setImageResource(R.drawable.ic_check_read)
                else -> ivStatus.setImageResource(R.drawable.ic_clock)
            }

            // Подсветка непрочитанных сообщений
            if (message.isUnread) {
                itemView.setBackgroundResource(R.drawable.unread_message_bg)
            } else {
                itemView.background = null
            }

            // Показываем время редактирования если сообщение было отредактировано
            if (message.isEdited) {
                tvTime.text = "${formatTime(message.timestamp)} ${itemView.context.getString(R.string.edited_time)}"
            }
        }
    }

    inner class OtherMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvSender: TextView = itemView.findViewById(R.id.tvSenderName)
        private val tvMessage: TextView = itemView.findViewById(R.id.tvMessageText)
        private val tvTime: TextView = itemView.findViewById(R.id.tvMessageTime)
        private val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatar)

        fun bind(message: LocalMessage) {
            tvSender.text = message.senderName
            tvMessage.text = message.text
            tvTime.text = formatTime(message.timestamp)

            // Здесь можно загрузить аватар пользователя
            // Glide.with(itemView.context).load(message.senderAvatar).into(ivAvatar)

            // Показываем "you" если это сообщение от текущего пользователя
            if (message.isMine) {
                tvSender.text = itemView.context.getString(R.string.you)
            }
        }
    }

    inner class DateSeparatorViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)

        fun bind(message: LocalMessage) {
            tvDate.text = formatDate(message.timestamp)
        }
    }

    inner class SystemMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvSystemText: TextView = itemView.findViewById(R.id.tvSystemMessage)

        fun bind(message: LocalMessage) {
            tvSystemText.text = message.text
        }
    }

    private fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    private fun formatDate(timestamp: Long): String {
        val today = Calendar.getInstance()
        val messageDate = Calendar.getInstance().apply { time = Date(timestamp) }

        return when {
            today.get(Calendar.YEAR) == messageDate.get(Calendar.YEAR) &&
                    today.get(Calendar.DAY_OF_YEAR) == messageDate.get(Calendar.DAY_OF_YEAR) -> {
                "Today"
            }
            today.get(Calendar.YEAR) == messageDate.get(Calendar.YEAR) &&
                    today.get(Calendar.DAY_OF_YEAR) == messageDate.get(Calendar.DAY_OF_YEAR) + 1 -> {
                "Yesterday"
            }
            else -> {
                val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                sdf.format(Date(timestamp))
            }
        }
    }
}

class MessageDiffCallback : DiffUtil.ItemCallback<LocalMessage>() {
    override fun areItemsTheSame(oldItem: LocalMessage, newItem: LocalMessage): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: LocalMessage, newItem: LocalMessage): Boolean {
        return oldItem == newItem
    }
}