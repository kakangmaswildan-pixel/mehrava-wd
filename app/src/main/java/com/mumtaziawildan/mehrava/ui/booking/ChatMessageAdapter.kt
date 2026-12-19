package com.mumtaziawildan.mehrava.ui.booking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.data.model.ChatMessage
import com.mumtaziawildan.mehrava.databinding.ItemChatBubbleMeBinding
import com.mumtaziawildan.mehrava.databinding.ItemChatBubbleOtherBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatMessageAdapter(private val currentUserId: String) :
    ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF_CALLBACK) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).senderId == currentUserId) VIEW_TYPE_ME else VIEW_TYPE_OTHER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_ME) {
            val binding = ItemChatBubbleMeBinding.inflate(inflater, parent, false)
            MeViewHolder(binding)
        } else {
            val binding = ItemChatBubbleOtherBinding.inflate(inflater, parent, false)
            OtherViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)
        val timeStr = message.createdAt?.toLongOrNull()?.let { timeFormat.format(Date(it)) }.orEmpty()
        if (holder is MeViewHolder) {
            holder.binding.tvMessage.text = message.messageText
            holder.binding.tvTime.text = timeStr
        } else if (holder is OtherViewHolder) {
            holder.binding.tvMessage.text = message.messageText
            holder.binding.tvTime.text = timeStr
        }
    }

    class MeViewHolder(val binding: ItemChatBubbleMeBinding) : RecyclerView.ViewHolder(binding.root)
    class OtherViewHolder(val binding: ItemChatBubbleOtherBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private const val VIEW_TYPE_ME = 1
        private const val VIEW_TYPE_OTHER = 2

        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
                return oldItem == newItem
            }
        }
    }
}
