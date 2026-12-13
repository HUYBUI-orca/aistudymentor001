package com.assignment.aistudymentor.model

class NotificationItem(
    val id: String = "",
    val category: Int = 0,
    val title: String = "",
    val message: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)