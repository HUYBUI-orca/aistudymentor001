package com.assignment.aistudymentor.data

import com.assignment.aistudymentor.model.QuizResult
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class QuizRepository(private val uid: String) {

    private val col = FirebaseFirestore.getInstance()
        .collection("users").document(uid)
        .collection("quizzes")

    suspend fun saveResult(r: QuizResult) {
        val doc = col.document()
        doc.set(r.copy(id = doc.id)).await()
    }

    suspend fun all(): List<QuizResult> =
        col.get().await().toObjects(QuizResult::class.java)
}