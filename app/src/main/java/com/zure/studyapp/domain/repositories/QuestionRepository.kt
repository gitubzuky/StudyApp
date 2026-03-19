package com.zure.studyapp.domain.repositories

import android.net.Uri
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.entities.StudyStatistics
import kotlinx.coroutines.flow.Flow

interface QuestionRepository {
    suspend fun getQuestionById(id: Int): QuestionEntity?
    fun getQuestionByIdFlow(id: Int): Flow<QuestionEntity?>
    suspend fun updateQuestion(question: QuestionEntity)
    
    fun getStudyStatistics(currentTime: Long): Flow<StudyStatistics>

    suspend fun importQuestions(uri: Uri, onProgress: (Int) -> Unit): Result<Int>
}
