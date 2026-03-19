package com.zure.studyapp.data.repositories

import android.net.Uri
import com.zure.studyapp.data.models.Question
import com.zure.studyapp.data.sources.CategoryDao
import com.zure.studyapp.data.sources.QuestionDao
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.entities.StudyStatistics
import com.zure.studyapp.domain.repositories.QuestionRepository
import com.zure.studyapp.utils.QuestionParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class QuestionRepositoryImpl @Inject constructor(
    private val questionDao: QuestionDao,
    private val categoryDao: CategoryDao,
    @ApplicationContext private val context: android.content.Context
) : QuestionRepository {

    override suspend fun getQuestionById(id: Int): QuestionEntity? {
        return questionDao.getById(id)?.toDomainEntity()
    }

    override fun getQuestionByIdFlow(id: Int): Flow<QuestionEntity?> {
        return questionDao.getByIdFlow(id).map { it?.toDomainEntity() }
    }

    override suspend fun updateQuestion(question: QuestionEntity) {
        questionDao.update(question.toDataModel())
    }

    override fun getStudyStatistics(currentTime: Long): Flow<StudyStatistics> {
        return combine(
            questionDao.getTotalCount(),
            questionDao.getMasteredCount(),
            questionDao.getTodayTaskCount(currentTime),
            questionDao.getTodayCompletedCount(currentTime)
        ) { totalCount, masteredCount, todayTaskCount, todayCompletedCount ->
            val progressPercentage = if (todayTaskCount > 0) {
                (todayCompletedCount.toFloat() / todayTaskCount) * 100
            } else {
                0f
            }
            StudyStatistics(
                totalCount = totalCount,
                masteredCount = masteredCount,
                todayTaskCount = todayTaskCount,
                todayCompletedCount = todayCompletedCount,
                progressPercentage = progressPercentage
            )
        }
    }

    private fun Question.toDomainEntity(): QuestionEntity {
        return QuestionEntity(
            id = id,
            title = title,
            contentMd = contentMd,
            categoryId = categoryId,
            easinessFactor = easinessFactor,
            nextReviewDate = nextReviewDate,
            interval = interval
        )
    }

    private fun QuestionEntity.toDataModel(): Question {
        return Question(
            id = id,
            title = title,
            contentMd = contentMd,
            categoryId = categoryId,
            easinessFactor = easinessFactor,
            nextReviewDate = nextReviewDate,
            interval = interval
        )
    }

    override suspend fun importQuestions(uri: Uri, onProgress: (Int) -> Unit): Result<Int> = withContext(
        Dispatchers.IO) {
        try {
            val rawList = QuestionParser.parseUri(context, uri, onProgress)
            if (rawList.isEmpty()) return@withContext Result.failure(Exception("未发现有效题目数据"))

            val questions = rawList.map {
                Question(
                    id = 0,
                    title = it.title,
                    contentMd = it.content,
                    categoryId = 0, // 事务中动态分配
                    easinessFactor = 2.5f,
                    nextReviewDate = 0L,
                    interval = 0
                )
            }

            questionDao.insertQuestionsWithCategories(questions, categoryDao, rawList)
            Result.success(rawList.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
