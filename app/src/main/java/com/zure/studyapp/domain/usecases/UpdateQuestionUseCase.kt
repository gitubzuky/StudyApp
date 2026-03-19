package com.zure.studyapp.domain.usecases

import com.zure.studyapp.data.models.Question
import com.zure.studyapp.data.sources.QuestionDao
import javax.inject.Inject

class UpdateQuestionUseCase @Inject constructor(
    private val questionDao: QuestionDao
) {
    suspend operator fun invoke(
        questionId: Int,
        title: String,
        contentMd: String,
        categoryId: Int
    ): Result<Long> {// 改为 Long
        if (title.isBlank()) {
            return Result.failure(Exception("标题不能为空"))
        }
        
        if (contentMd.isBlank()) {
            return Result.failure(Exception("题目内容不能为空"))
        }
        
        try {
            val existingQuestion = questionDao.getById(questionId)
                ?: return Result.failure(Exception("题目不存在"))
            
            val updatedQuestion = existingQuestion.copy(
                title = title.trim(),
                contentMd = contentMd.trim(),
                categoryId = categoryId
            )
            
            questionDao.update(updatedQuestion)
            return Result.success(questionId.toLong())
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
