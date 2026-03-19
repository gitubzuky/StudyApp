package com.zure.studyapp.domain.usecases

import com.zure.studyapp.data.models.Question
import com.zure.studyapp.data.sources.QuestionDao
import javax.inject.Inject

/**
 * 保存新题目的用例
 */
class SaveQuestionUseCase @Inject constructor(
    private val questionDao: QuestionDao
) {
    suspend operator fun invoke(
        title: String,
        contentMd: String,
        categoryId: Int
    ): Result<Long> {
        // 验证输入
        if (title.isBlank()) {
            return Result.failure(Exception("标题不能为空"))
        }
        
        if (contentMd.isBlank()) {
            return Result.failure(Exception("题目内容不能为空"))
        }
        
        try {
            val question = Question(
                id = 0, // 0 表示新题目，Room 会自动生成 ID
                title = title.trim(),
                contentMd = contentMd.trim(),
                categoryId = categoryId,
                easinessFactor = 2.5f, // 初始记忆系数
                nextReviewDate = 0L, // 新题目暂不安排复习
                interval = 0
            )
            
            val questionId = questionDao.insert(question)
            return Result.success(questionId)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
