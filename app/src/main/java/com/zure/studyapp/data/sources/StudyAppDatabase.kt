package com.zure.studyapp.data.sources

import androidx.room.Database
import androidx.room.RoomDatabase
import com.zure.studyapp.data.models.Category
import com.zure.studyapp.data.models.Question

@Database(
    entities = [Category::class, Question::class],
    version = 1,
    exportSchema = false
)
abstract class StudyAppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun questionDao(): QuestionDao
}
