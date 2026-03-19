package com.zure.studyapp.ui.screens.editor

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.zure.studyapp.base.BaseViewModel
import com.zure.studyapp.base.UiState
import com.zure.studyapp.data.models.Category
import com.zure.studyapp.data.sources.CategoryDao
import com.zure.studyapp.data.sources.QuestionDao
import com.zure.studyapp.domain.usecases.SaveQuestionUseCase
import com.zure.studyapp.domain.usecases.UpdateQuestionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val questionId: Int = -1, // -1 表示新建题目，其他值表示编辑模式
    val title: String = "",
    val content: String = "",
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Int = -1,
    val saveState: UiState<Long> = UiState.Idle,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val showAddCategoryDialog: Boolean = false,
    val newCategoryName: String = "",
    val isLoading: Boolean = false
)

private const val TAG = "EditorViewModel"

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val saveQuestionUseCase: SaveQuestionUseCase,
    private val updateQuestionUseCase: UpdateQuestionUseCase,
    private val categoryDao: CategoryDao,
    private val questionDao: QuestionDao
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    var clipboardText by mutableStateOf("")
        private set

    init {
        loadCategories()
    }

    fun loadQuestion(questionId: Int) {
        // 如果是新建模式 (-1)，直接重置状态，不读数据库
        if (questionId == -1) {
            _uiState.value = _uiState.value.copy(
                questionId = -1,
                title = "",
                content = "",
                isLoading = false,
                saveState = UiState.Idle
            )
            return
        }
        // 编辑模式：从数据库获取数据
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                
                val question = questionDao.getById(questionId)
                if (question != null) {
                    _uiState.value = _uiState.value.copy(
                        questionId = questionId,
                        title = question.title,
                        content = question.contentMd,
                        selectedCategoryId = question.categoryId,
                        isLoading = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "题目不存在",
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "加载题目失败：${e.message}",
                    isLoading = false
                )
            }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                categoryDao.getAll().onEach { categories ->
                    // 仅当当前未选择分类（-1）且列表不为空时，才默认选中第一个
                    val currentSelectedId = _uiState.value.selectedCategoryId
                    val nextSelectedId = if (currentSelectedId == -1) {
                        categories.firstOrNull()?.id ?: -1
                    } else {
                        currentSelectedId
                    }

                    _uiState.value = _uiState.value.copy(
                        categories = categories,
                        selectedCategoryId = nextSelectedId
                    )
                }.launchIn(viewModelScope)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "加载分类失败: ${e.message}")
            }
        }
    }

    // --- 分类相关新增逻辑 ---

    fun onAddCategoryClick() {
        _uiState.value = _uiState.value.copy(showAddCategoryDialog = true, newCategoryName = "")
    }

    fun onDismissCategoryDialog() {
        _uiState.value = _uiState.value.copy(showAddCategoryDialog = false)
    }

    fun onNewCategoryNameChange(newName: String) {
        _uiState.value = _uiState.value.copy(newCategoryName = newName)
    }

    /** 核心新增：保存新分类到数据库 */
    fun saveNewCategory() {
        val name = _uiState.value.newCategoryName.trim()
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "分类名称不能为空")
            return
        }

        viewModelScope.launch {
            try {
                val newId = categoryDao.insert(Category(name = name))
                // 成功后自动选中新创建的分类，并关闭弹窗
                _uiState.value = _uiState.value.copy(
                    selectedCategoryId = newId.toInt(),
                    showAddCategoryDialog = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "添加分类失败")
            }
        }
    }

    // --- 原有逻辑调整 ---

    fun updateTitle(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun updateContent(content: String) {
        _uiState.value = _uiState.value.copy(content = content)
    }

    fun updateSelectedCategory(categoryId: Int) {
        _uiState.value = _uiState.value.copy(selectedCategoryId = categoryId)
    }

    fun updateClipboardText(text: String) {
        clipboardText = text
        autoFillTitleFromText(text)
    }

    private fun autoFillTitleFromText(text: String) {
        if (_uiState.value.title.isBlank()) {
            val lines = text.split("\n")
            val firstLine = lines.firstOrNull()?.trim() ?: ""
            if (firstLine.startsWith("Q:") || firstLine.startsWith("#")) {
                val extractedTitle = if (firstLine.startsWith("Q:")) {
                    firstLine.substring(2).trim()
                } else {
                    firstLine.replaceFirst("#+", "").trim()
                }
                if (extractedTitle.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(title = extractedTitle)
                }
            }
        }
    }

    fun insertSymbol(symbol: String) {
        val currentContent = _uiState.value.content
        val newContent = when (symbol) {
            "#" -> if (currentContent.endsWith("\n") || currentContent.isEmpty()) "$currentContent# " else "$currentContent\n# "
            "*" -> "$currentContent *"
            "**" -> "$currentContent ****"
            "```" -> if (currentContent.endsWith("\n") || currentContent.isEmpty()) "${currentContent}```\n\n```" else "$currentContent\n```\n\n```"
            "-" -> if (currentContent.endsWith("\n") || currentContent.isEmpty()) "$currentContent- " else "$currentContent\n- "
            "1." -> if (currentContent.endsWith("\n") || currentContent.isEmpty()) "${currentContent}1. " else "${currentContent}\n1. "
            "> " -> if (currentContent.endsWith("\n") || currentContent.isEmpty()) "$currentContent> " else "$currentContent\n> "
            "[]()" -> "$currentContent[]()"
            else -> currentContent
        }
        _uiState.value = _uiState.value.copy(content = newContent)
    }

    /** 核心逻辑：保存问题 */
    fun saveQuestion() {
        val currentState = _uiState.value

        if (currentState.title.trim().isBlank()) {
            _uiState.value = currentState.copy(errorMessage = "请输入题目标题")
            return
        }

        if (currentState.selectedCategoryId == -1) {
            _uiState.value = currentState.copy(errorMessage = "请先选择或添加一个分类")
            return
        }

        if (currentState.isProcessing) return

        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.value = _uiState.value.copy(
                isProcessing = true,
                saveState = UiState.Loading,
                errorMessage = null
            )

            val result = if (currentState.questionId != -1) {
                updateQuestionUseCase(
                    questionId = currentState.questionId,
                    title = currentState.title.trim(),
                    contentMd = currentState.content.trim(),
                    categoryId = currentState.selectedCategoryId
                )
            } else {
                saveQuestionUseCase(
                    title = currentState.title.trim(),
                    contentMd = currentState.content.trim(),
                    categoryId = currentState.selectedCategoryId
                )
            }

            _uiState.value = _uiState.value.copy(
                isProcessing = false,
                saveState = if (result.isSuccess) {
                    UiState.Success(result.getOrThrow())
                } else {
                    Log.e(TAG, result.exceptionOrNull()?.message ?: "保存失败")
                    UiState.Error(result.exceptionOrNull()?.message ?: "保存失败，请稍后重试")
                }
            )
        }
    }

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun resetState() {
        _uiState.value = EditorUiState(
            categories = _uiState.value.categories,
            selectedCategoryId = _uiState.value.selectedCategoryId
        )
    }

    fun setQuestionId(questionId: Int) {
        val currentState = _uiState.value
        if (currentState.questionId != questionId) {
            _uiState.value = currentState.copy(questionId = questionId)
        }
    }
}