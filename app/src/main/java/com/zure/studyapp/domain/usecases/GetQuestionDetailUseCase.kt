package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.repositories.QuestionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetQuestionDetailUseCase @Inject constructor(
    private val questionRepository: QuestionRepository
) {
    operator fun invoke(questionId: Int): Flow<QuestionEntity?> {
        return questionRepository.getQuestionByIdFlow(questionId)
    }
}
