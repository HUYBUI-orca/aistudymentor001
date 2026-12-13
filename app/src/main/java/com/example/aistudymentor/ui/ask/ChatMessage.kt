package com.assignment.aistudymentor.ui.ask

import android.net.Uri
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val imageUri: Uri? = null,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val subject: String? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)