package com.assignment.aistudymentor.data

import com.assignment.aistudymentor.model.NotificationItem
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class NotificationRepository(private val uid: String) {

    private val db = FirebaseFirestore.getInstance()
    private val ref = db.collection("users").document(uid).collection("notifications")

    suspend fun getNotifications(): List<NotificationItem> = try {
        ref.orderBy("createdAt").get().await().toObjects(NotificationItem::class.java)
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun markCategoryAsRead(category: Int) {
        try {
            val unread = ref.whereEqualTo("category", category)
                .whereEqualTo("isRead", false)
                .get().await()
            for (doc in unread.documents) {
                doc.reference.update("isRead", true).await()
            }
        } catch (e: Exception) {
            // Ignore error
        }
    }
}