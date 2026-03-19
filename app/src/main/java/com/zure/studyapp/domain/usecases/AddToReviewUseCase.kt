package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.repositories.QuestionRepository
import javax.inject.Inject

class AddToReviewUseCase @Inject constructor(
    private val questionRepository: QuestionRepository
) {
    suspend operator fun invoke(questionId: Int): Result<QuestionEntity> {
        val question = questionRepository.getQuestionById(questionId)
            ?: return Result.failure(Exception("题目不存在"))

        val updatedQuestion = initializeReviewSchedule(question)
        questionRepository.updateQuestion(updatedQuestion)

        return Result.success(updatedQuestion)
    }

    private fun initializeReviewSchedule(question: QuestionEntity): QuestionEntity {
        val currentTime = System.currentTimeMillis()
        
        return question.copy(
            nextReviewDate = currentTime,
            interval = 0,
            easinessFactor = 2.5f
        )
    }
}
