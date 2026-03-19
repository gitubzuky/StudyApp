package com.zure.studyapp.ui.screens.question

import androidx.lifecycle.viewModelScope
import com.zure.studyapp.base.BaseViewModel
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.usecases.AddToReviewUseCase
import com.zure.studyapp.domain.usecases.GetQuestionDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuestionDetailUiState(
    val question: QuestionEntity? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAddingToReview: Boolean = false,
    val addToReviewSuccess: Boolean = false
)

@HiltViewModel
class QuestionDetailViewModel @Inject constructor(
    private val getQuestionDetailUseCase: GetQuestionDetailUseCase,
    private val addToReviewUseCase: AddToReviewUseCase
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(QuestionDetailUiState())
    val uiState: StateFlow<QuestionDetailUiState> = _uiState.asStateFlow()

    fun loadQuestion(questionId: Int) {
        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.update { it.copy(isLoading = true, error = null) }

            getQuestionDetailUseCase(questionId)
                .onEach { question ->
                    _uiState.update { 
                        it.copy(
                            question = question,
                            isLoading = false
                        ) 
                    }
                }
                .launchIn(viewModelScope)
        }
    }

    fun addToReview() {
        val currentState = _uiState.value
        val question = currentState.question ?: return

        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.update { it.copy(isAddingToReview = true, addToReviewSuccess = false) }

            val result = addToReviewUseCase(question.id)

            _uiState.update { 
                it.copy(
                    isAddingToReview = false,
                    addToReviewSuccess = result.isSuccess,
                    error = result.exceptionOrNull()?.message
                ) 
            }
        }
    }

    fun clearSuccessState() {
        _uiState.update { it.copy(addToReviewSuccess = false) }
    }
}
