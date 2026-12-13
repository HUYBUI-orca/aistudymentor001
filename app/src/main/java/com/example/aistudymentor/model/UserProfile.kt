package com.assignment.aistudymentor.model

class UserProfile (
    val uid: String = "",
    val email: String = "",
    val fullName: String = "",
    val phone: String = "",
    val age: Int = 0,
    val level: String = "Trung học phổ thông",
    val subjects: List<String> = emptyList(),
    val style: String = "Từng bước",
    val xp: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)