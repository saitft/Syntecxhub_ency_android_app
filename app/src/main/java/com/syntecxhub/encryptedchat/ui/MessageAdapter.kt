package com.syntecxhub.encryptedchat.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.syntecxhub.encryptedchat.databinding.ItemMessageBinding
import com.syntecxhub.encryptedchat.model.Message

class MessageAdapter(
    private val onDeleteClick: (Message) -> Unit,
    private val getFormattedTime: (Long) -> String
) : ListAdapter<Message, MessageAdapter.MessageViewHolder>(MessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MessageViewHolder(binding, onDeleteClick, getFormattedTime)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class MessageViewHolder(
        private val binding: ItemMessageBinding,
        private val onDeleteClick: (Message) -> Unit,
        private val getFormattedTime: (Long) -> String
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(message: Message) {
            binding.apply {
                senderTextView.text = message.sender
                contentTextView.text = message.decryptedContent
                timeTextView.text = getFormattedTime(message.timestamp)

                // Visual distinction for sent vs received messages
                if (message.isFromMe) {
                    contentTextView.setTextColor(0xFF0066CC.toInt())
                } else {
                    contentTextView.setTextColor(0xFF333333.toInt())
                }

                deleteButton.setOnClickListener {
                    onDeleteClick(message)
                }
            }
        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<Message>() {
        override fun areItemsTheSame(oldItem: Message, newItem: Message) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Message, newItem: Message) = oldItem == newItem
    }
}
