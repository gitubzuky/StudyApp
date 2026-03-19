package com.zure.studyapp.data.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoryId")]
)
data class Question(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val contentMd: String,
    val categoryId: Int,
    val easinessFactor: Float = 2.5f,
    val nextReviewDate: Long = 0L,
    val interval: Int = 0
)
