package com.zure.studyapp.domain.entities

data class QuestionEntity(
    val id: Int,
    val title: String,
    val contentMd: String,
    val categoryId: Int,
    val easinessFactor: Float,
    val nextReviewDate: Long,
    val interval: Int
)
