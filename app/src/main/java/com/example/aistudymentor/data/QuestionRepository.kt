package com.assignment.aistudymentor.data

import com.assignment.aistudymentor.model.Question
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class QuestionRepository(private val uid: String) {

    private val col = FirebaseFirestore.getInstance()
        .collection("users").document(uid)
        .collection("questions")

    suspend fun save(q: Question): String {
        val doc = col.document()              // Firestore tự sinh id
        doc.set(q.copy(id = doc.id)).await()
        return doc.id
    }

    // Giới hạn 100 là có chủ ý: Firestore tính tiền theo số document đọc.
    // Bản sau nên phân trang — ghi điều này vào phần đề xuất cải tiến.
    suspend fun recent(limit: Long = 100): List<Question> =
        col.orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit).get().await()
            .toObjects(Question::class.java)

    suspend fun setBookmark(id: String, value: Boolean) {
        col.document(id).update("bookmarked", value).await()
    }

    // Dùng cho bộ nhớ đệm ở bước 39
    suspend fun findByHash(hash: String): Question? =
        col.whereEqualTo("hash", hash).limit(1).get().await()
            .toObjects(Question::class.java).firstOrNull()
}