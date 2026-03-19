package com.zure.studyapp.ui.screens.library

import androidx.lifecycle.viewModelScope
import com.zure.studyapp.base.BaseViewModel
import com.zure.studyapp.base.UiState
import com.zure.studyapp.data.models.Category
import com.zure.studyapp.data.sources.CategoryDao
import com.zure.studyapp.data.sources.QuestionDao
import com.zure.studyapp.domain.entities.QuestionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val questions: List<QuestionEntity> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategory: Category? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val questionDao: QuestionDao,
    private val categoryDao: CategoryDao
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val _questionsState = MutableStateFlow<UiState<List<QuestionEntity>>>(UiState.Loading)
    val questionsState: StateFlow<UiState<List<QuestionEntity>>> = _questionsState.asStateFlow()

    private val _allQuestions = MutableStateFlow<List<com.zure.studyapp.data.models.Question>>(emptyList())
    
    init {
        loadCategories()
        loadQuestions()
    }

    fun loadQuestions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            _questionsState.value = UiState.Loading

            try {
                // 使用 Flow 持续观察数据库变化
                questionDao.getAll()
                    .onEach { allQuestions ->
                        _allQuestions.value = allQuestions
                        updateFilteredQuestions()
                        _uiState.value = _uiState.value.copy(isLoading = false)
                    }
                    .launchIn(viewModelScope)
            } catch (e: Exception) {
                _questionsState.value = UiState.Error(e.message ?: "加载失败")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }
    
    private fun updateFilteredQuestions() {
        val currentState = _uiState.value
        val allDomainQuestions = _allQuestions.value.map { it.toDomainEntity() }
        
        val filteredQuestions = allDomainQuestions.filter { question ->
            val matchesSearch = currentState.searchQuery.isEmpty() ||
                    question.title.contains(currentState.searchQuery, ignoreCase = true) ||
                    question.contentMd.contains(currentState.searchQuery, ignoreCase = true)

            val matchesCategory = currentState.selectedCategory == null ||
                    question.categoryId == currentState.selectedCategory?.id

            matchesSearch && matchesCategory
        }

        _questionsState.value = UiState.Success(filteredQuestions)
        _uiState.value = _uiState.value.copy(questions = filteredQuestions)
    }

    fun loadCategories() {
        viewModelScope.launch {
            try {
                categoryDao.getAll().onEach { categories ->
                    _uiState.value = _uiState.value.copy(categories = categories)
                }.launchIn(viewModelScope)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        updateFilteredQuestions()
    }

    fun selectCategory(category: Category?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        updateFilteredQuestions()
    }

    fun deleteQuestion(questionId: Int) {
        viewModelScope.launch {
            try {
                questionDao.deleteById(questionId)
                // 删除后，Flow 会自动触发 updateFilteredQuestions
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    private fun com.zure.studyapp.data.models.Question.toDomainEntity(): QuestionEntity {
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
}