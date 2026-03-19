package com.zure.studyapp.ui.screens.review

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.zure.studyapp.base.BaseViewModel
import com.zure.studyapp.data.sources.QuestionDao
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.entities.ReviewQuality
import com.zure.studyapp.domain.usecases.ResetReviewListUseCase
import com.zure.studyapp.domain.usecases.UpdateReviewStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "ReviewViewModel"
/**
 * 界面状态实体 (UI State)
 * 使用 data class 确保状态的不可变性，通过 copy 机制触发 UI 刷新
 * * @property questions 待复习的问题列表
 * @property currentIndex 当前正在显示的题目索引（从 0 开始）
 * @property completedCount 已完成复习的数量
 * @property isFlipped 卡片是否处于翻转状态（显示答案面）
 * @property isLoading 初始数据加载状态
 * @property isSubmitting 提交复习结果时的状态，用于禁用按钮防止重复提交
 * @property error 错误信息提示
 * @property isComplete 是否已完成本次所有题目的复习
 */
data class ReviewUiState(
    val questions: List<QuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val completedCount: Int = 0,
    val isFlipped: Boolean = false,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val isComplete: Boolean = false
) {
    // 派生属性：获取题目总数，方便 UI 直接调用
    val totalCount: Int get() = questions.size
    // 派生属性：根据索引安全获取当前题目实体
    val currentQuestion: QuestionEntity? get() = questions.getOrNull(currentIndex)
    // 优化后的进度：
    // 逻辑是：(总数 - 剩余需要复习的题目数) / 总数
    // 只要题目在 questions 列表里，且没有被跳过，它就是“待复习”
    val logicalProgress: Float get() {
        if (questions.isEmpty()) return 0f
        // 只有点击“掌握/模糊”后 currentIndex 才会增加。
        // 所以 (当前索引 / 总数) 依然是相对稳健的，
        // 但我们需要确保在“忘了”重排时，UI 不会有剧烈的跳动感。
        return (currentIndex.toFloat() / totalCount).coerceIn(0f, 1f)
    }
}

/**
 * 复习模块的 ViewModel
 * 采用 Hilt 进行依赖注入，继承自 BaseViewModel 以利用通用的异常处理机制
 */
@HiltViewModel
class ReviewViewModel @Inject constructor(
    // 注入更新复习状态的业务用例
    private val updateReviewStatusUseCase: UpdateReviewStatusUseCase,
    private val resetReviewListUseCase: ResetReviewListUseCase,
    private val questionDao: QuestionDao
) : BaseViewModel() {

    // 内部私有可变状态流，负责状态更新
    private val _uiState = MutableStateFlow(ReviewUiState())
    // 暴露给外部 UI 组件的只读状态流
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    /**
     * 加载复习题目
     * 从数据库加载今日待复习的题目
     */
    fun loadQuestions() {
        // 使用 viewModelScope 启动协程，绑定生命周期
        // coroutineExceptionHandler 是 BaseViewModel 中定义的异常处理器
        viewModelScope.launch(coroutineExceptionHandler) {
            // 开始加载，重置错误信息
            _uiState.update { it.copy(isLoading = true, error = null) }

            // 模拟网络/数据库延迟，增强用户体验感知
            delay(500)

            try {
                // 1. 获取当前最新时刻（增加1秒偏移，确保刚刚在详情页点击“加入”的题能被搜到）
                val currentTime = System.currentTimeMillis() + 1000
                // 2. 使用 first() 获取当前时刻的数据库快照，不进行持续监听
                val questionList = questionDao.getTodayReviews(currentTime).first()

                val newDomainQuestions = questionList.map { question ->
                    QuestionEntity(
                        id = question.id,
                        title = question.title,
                        contentMd = question.contentMd,
                        categoryId = question.categoryId,
                        easinessFactor = question.easinessFactor,
                        nextReviewDate = question.nextReviewDate,
                        interval = question.interval
                    )
                }

                // 3. 进度保持逻辑：(用户做了一半切出去再回来，希望保持进度)
                val currentState = _uiState.value
                val currentQuestionId = currentState.currentQuestion?.id

                // 查找当前正在做的题目在重载后的列表中的新索引
                val updatedIndex = if (currentQuestionId != null) {
                    val index = newDomainQuestions.indexOfFirst { it.id == currentQuestionId }
                    if (index != -1) index else 0 // 如果当前题被移除了，则重置到0
                } else {
                    0
                }

                _uiState.update {
                    it.copy(
                        questions = newDomainQuestions,
                        currentIndex = updatedIndex, // 保持当前题目位置
                        isLoading = false,
                        error = null,
                        // 如果列表为空，确保不处于完成状态，以便显示空状态页
                        isComplete = if (newDomainQuestions.isEmpty()) false else it.isComplete
                    )
                }
//                // 废弃改动：使用 collect 持续监听数据库变化（使用collect会持续监听数据库变化，浪费资源）
//                questionDao.getTodayReviews(currentTime).collect { questionList ->
//                    val domainQuestions = questionList.map { question ->
//                        QuestionEntity(
//                            id = question.id,
//                            title = question.title,
//                            contentMd = question.contentMd,
//                            categoryId = question.categoryId,
//                            easinessFactor = question.easinessFactor,
//                            nextReviewDate = question.nextReviewDate,
//                            interval = question.interval
//                        )
//                    }
//                    _uiState.update { it.copy(
//                        questions = domainQuestions,
//                        isLoading = false
//                    ) }
//                }
            } catch (e: Exception) {
                Log.e(TAG, e.message.toString())
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
        }
    }

    /**
     * 设置卡片翻转状态
     * @param flipped true 为显示答案/背面，false 为显示问题/正面
     */
    fun setFlipped(flipped: Boolean) {
        _uiState.update { it.copy(isFlipped = flipped) }
    }

    /**
     * 提交复习结果（用户点击“认识”、“模糊”、“忘记”等反馈）
     * @param quality 复习质量枚举，对应 Anki/间隔重复算法中的评分
     */
    fun submitReview(quality: ReviewQuality) {
        // 获取当前快照，避免多线程下的竞争问题
        val currentState = _uiState.value
        val question = currentState.currentQuestion ?: return

        viewModelScope.launch(coroutineExceptionHandler) {
            // 1. 进入提交中状态：锁定 UI 交互，防止用户快速连续点击评分按钮
            _uiState.update { it.copy(isSubmitting = true) }

            // 调用领域层的 UseCase 执行具体的算法逻辑（如计算下次复习时间）
            val result = updateReviewStatusUseCase(question.id, quality.value)

            if (result.isSuccess) {
                // 给予短缓冲确保翻转动画逻辑
                delay(100)

                _uiState.update { state ->
                    val updatedQuestions = state.questions.toMutableList()
                    val isForgot = quality == ReviewQuality.FORGOT

                    if (isForgot) {
                        // --- 核心逻辑：错误重排 ---
                        // 1. 移除当前题目
                        val currentItem = updatedQuestions.removeAt(state.currentIndex)
                        // 2. 将其添加到列表末尾（标记为 interval = 0 的最新状态由 UseCase 更新）
                        updatedQuestions.add(currentItem.copy(interval = 0))

                        state.copy(
                            questions = updatedQuestions,
                            // currentIndex 不动，因为旧题移走了，原本的下一题会自动“顶”上来
                            isFlipped = false,
                            isSubmitting = false
                        )
                    } else {
                        // --- 正常逻辑：下一题 ---
                        val nextIndex = state.currentIndex + 1
                        val completed = nextIndex >= state.questions.size

                        state.copy(
                            completedCount = state.completedCount + 1,
                            currentIndex = nextIndex,
                            isFlipped = false,
                            isComplete = completed,
                            isSubmitting = false
                        )
                    }
                }
////                // 1. 先重置翻转状态（此时 UI 开始执行回正动画）
////                _uiState.update { it.copy(isFlipped = false) }
//                // 2. 给予 50-100ms 的极短缓冲，确保重置状态已分发到 FlipCard2
//                delay(100)
//                // 3. 逻辑成功：计算下一题的索引
//                val nextIndex = currentState.currentIndex + 1
//                // 检查是否已经是最后一题
//                val completed = nextIndex >= currentState.questions.size
//
//                // 更新界面：索引加一，重置翻转状态，关闭提交状态
//                _uiState.update { it.copy(
//                    completedCount = it.completedCount + 1,
//                    currentIndex = nextIndex,
//                    isFlipped = false,
//                    isComplete = completed,
//                    isSubmitting = false
//                ) }
            } else {
                // 3. 逻辑失败：捕获异常信息并反馈给用户
                _uiState.update { it.copy(
                    error = result.exceptionOrNull()?.message ?: "提交失败",
                    isSubmitting = false
                ) }
            }
        }
    }

    /**
     * 重置复习进度，通常用于全部完成后点击"再来一次"
     */
    fun restartReview() {
        val questionsToReset = _uiState.value.questions.map { it.id }

        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.update { it.copy(isSubmitting = true) } // 借用加载状态防止重复点击

            //在数据库中重置这批题目
            val result = resetReviewListUseCase(questionsToReset)

            if (result.isSuccess) {
                // 数据库更新成功后，重置 UI 状态并重新加载
                _uiState.value = ReviewUiState()

                // 但要确保内容已经开始回正，且用户已经意识到卡片正在重置。
                delay(120)

                loadQuestions()
            } else {
                _uiState.update { it.copy(
                    error = "重置失败",
                    isSubmitting = false
                ) }
            }
        }
    }
}