package com.zure.studyapp.domain.usecases

import com.zure.studyapp.domain.entities.StudyStatistics
import com.zure.studyapp.domain.repositories.QuestionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetStudyStatisticsUseCase @Inject constructor(
    private val questionRepository: QuestionRepository
) {
    operator fun invoke(currentTime: Long = System.currentTimeMillis()): Flow<StudyStatistics> {
        return questionRepository.getStudyStatistics(currentTime)
    }
}
