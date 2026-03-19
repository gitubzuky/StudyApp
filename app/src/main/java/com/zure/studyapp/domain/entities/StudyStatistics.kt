package com.zure.studyapp.domain.entities

data class StudyStatistics(
    val totalCount: Int,
    val masteredCount: Int,
    val todayTaskCount: Int,
    val todayCompletedCount: Int,
    val progressPercentage: Float
) {
    companion object {
        val EMPTY = StudyStatistics(
            totalCount = 0,
            masteredCount = 0,
            todayTaskCount = 0,
            todayCompletedCount = 0,
            progressPercentage = 0f
        )
    }
}
