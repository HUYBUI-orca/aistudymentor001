package com.assignment.aistudymentor.ui.ask

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.assignment.aistudymentor.databinding.ItemChatAiBinding
import com.assignment.aistudymentor.databinding.ItemChatUserBinding
import java.text.DateFormat
import java.util.Date

class ChatAdapter : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF) {

    companion object {
        private const val TYPE_USER = 1
        private const val TYPE_AI = 2

        private val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(a: ChatMessage, b: ChatMessage) = a.id == b.id
            override fun areContentsTheSame(a: ChatMessage, b: ChatMessage) = a == b
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).isUser) TYPE_USER else TYPE_AI
    }

    class UserVH(val b: ItemChatUserBinding) : RecyclerView.ViewHolder(b.root)
    class AiVH(val b: ItemChatAiBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_USER) {
            UserVH(ItemChatUserBinding.inflate(inflater, parent, false))
        } else {
            AiVH(ItemChatAiBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = getItem(position)
        val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(msg.timestamp))

        if (holder is UserVH) {
            holder.b.txtUserMessage.text = msg.text
            holder.b.txtUserTime.text = timeStr

            if (msg.imageUri != null) {
                holder.b.imgAttached.setImageURI(msg.imageUri)
                holder.b.imgAttached.isVisible = true
            } else {
                holder.b.imgAttached.isVisible = false
            }
        } else if (holder is AiVH) {
            if (msg.isLoading) {
                holder.b.progressAi.isVisible = true
                holder.b.txtAiMessage.text = "AI đang suy nghĩ…"
                holder.b.txtSubjectBadge.isVisible = false
                holder.b.txtStatusInfo.isVisible = false
            } else {
                holder.b.progressAi.isVisible = false
                holder.b.txtAiMessage.text = msg.text

                if (!msg.subject.isNullOrBlank()) {
                    holder.b.txtSubjectBadge.text = "Môn: " + msg.subject
                    holder.b.txtSubjectBadge.isVisible = true
                } else {
                    holder.b.txtSubjectBadge.isVisible = false
                }

                if (!msg.statusMessage.isNullOrBlank()) {
                    holder.b.txtStatusInfo.text = msg.statusMessage
                    holder.b.txtStatusInfo.isVisible = true
                } else {
                    holder.b.txtStatusInfo.text = timeStr
                    holder.b.txtStatusInfo.isVisible = true
                }
            }
        }
    }
}