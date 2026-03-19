package com.zure.studyapp.domain.usecases

import android.net.Uri
import com.zure.studyapp.domain.repositories.QuestionRepository
import javax.inject.Inject

class ImportQuestionsUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend operator fun invoke(uri: Uri, onProgress: (Int) -> Unit): Result<Int> {
        return repository.importQuestions(uri, onProgress)
    }
}