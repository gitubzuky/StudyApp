package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.repositories.QuestionRepository
import javax.inject.Inject

class ResetReviewListUseCase @Inject constructor(
    private val questionRepository: QuestionRepository
) {
    suspend operator fun invoke(questionIds: List<Int>): Result<Unit> {
        return try {
            val currentTime = System.currentTimeMillis()
            questionIds.forEach { id ->
                val question = questionRepository.getQuestionById(id)
                question?.let {
                    // 将下一次复习时间重置为现在，使其立即可见
                    // 同时保留 easinessFactor 或根据需求重置为 2.5f
                    val resetQuestion = it.copy(
                        nextReviewDate = currentTime,
                        interval = 0
                    )
                    questionRepository.updateQuestion(resetQuestion)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}