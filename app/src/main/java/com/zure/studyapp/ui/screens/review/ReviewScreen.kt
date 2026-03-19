package com.zure.studyapp.ui.screens.review

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zure.studyapp.R
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.domain.entities.ReviewQuality
import com.zure.studyapp.ui.components.markdown.MarkdownRenderer
import com.zure.studyapp.ui.components.FlipCard2
import com.zure.studyapp.ui.components.animations.AnimationDirection
import com.zure.studyapp.ui.components.animations.SwitchAnimatedContainer
import com.zure.studyapp.ui.components.animations.SwitchAnimationType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // 最新推荐写法：当 Lifecycle 达到 RESUMED 状态时执行
    // 效果等同于之前的 ON_RESUME 监听，但更加声明式
    LifecycleResumeEffect(Unit) {
        // 只要页面变为可见（初次进入、从后台回来、从详情页返回），就执行刷新
        viewModel.loadQuestions()

        onPauseOrDispose {
            // 这里可以处理页面不可见时的清理逻辑，如果不需要则留空
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("复习模式") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(painterResource(R.drawable.arrow_back_24dp), "返回")
                    }
                }
            )
        }
    ) { paddingValues ->
        // 改动点 1：最外层使用 Box 容器。这样可以让按钮“悬浮”在内容层之上，
        // 不再参与 Column 的空间分配，从而避免内容抖动。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // --- 底部内容层：包含进度条和卡片 ---
            Column(modifier = Modifier.fillMaxSize()) {
//                // 1. 进度条 (使用 remember 优化进度计算)
//                val progress by remember(uiState.completedCount, uiState.totalCount) {
//                    derivedStateOf {
//                        if (uiState.totalCount > 0) uiState.completedCount.toFloat() / uiState.totalCount else 0f
//                    }
//                }
                // 直接从 uiState 获取派生好的逻辑进度
                val progress by remember(uiState.logicalProgress) {
                    derivedStateOf { uiState.logicalProgress }
                }
                if(!uiState.questions.isEmpty()){
                    ProgressHeader(
                        completedCount = uiState.completedCount,
                        totalCount = uiState.totalCount,
                        progress = progress
                    )
                }

                // 2. 主体内容区
                // 改动点 2：此 Box 占据除了 Header 之外的全部剩余空间。
                // 无论底部的反馈按钮是否显示，这个区域的大小都是恒定的。
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ReviewContent(
                        uiState = uiState,
                        onFlip = viewModel::setFlipped,
                        onSubmit = viewModel::submitReview,
                        onRestart = viewModel::restartReview,
                        onBack = onNavigateBack
                    )
                }

                // 改动点 3：占位空间。
                // 因为反馈按钮现在是悬浮的，我们需要在 Column 底部留出等高的空白，
                // 确保卡片在完全展开时不会被底部的按钮遮挡住内容。
                Spacer(modifier = Modifier.height(100.dp))
            }

            // --- 顶部悬浮层：反馈按钮 ---
            // 改动点 4：将 FeedbackActions 移出 Column，放到这里进行绝对定位。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    // 可选：添加背景色或渐变，防止背景卡片文字干扰按钮视觉
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            ) {
                // 3. 底部反馈按钮 (仅在翻转后显示)
                AnimatedVisibility(
                    visible = uiState.isFlipped && !uiState.isComplete && uiState.questions.isNotEmpty(),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    FeedbackActions(
                        onSelectQuality = viewModel::submitReview,
                        enabled = !uiState.isSubmitting
                    )
                }
            }

            // 全局加载遮罩 (提交时)
            if (uiState.isSubmitting) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black.copy(alpha = 0.1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewContent(
    uiState: ReviewUiState,
    onFlip: (Boolean) -> Unit,
    onSubmit: (ReviewQuality) -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    when {
        uiState.isLoading -> {
            // 明确让容器填满并居中
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.isComplete -> ReviewCompleteScreen(
            completedCount = uiState.completedCount,
            totalCount = uiState.totalCount,
            onRestart = onRestart,
            onBack = onBack,
            isRestarting = uiState.isSubmitting
        )

        uiState.questions.isEmpty() -> EmptyReviewState()

        else -> {
            // 使用封装的动画容器
            SwitchAnimatedContainer(
                targetState = uiState.currentQuestion, // 监听索引变化触发动画，之前用currentIndex不仅麻烦而且重学状态下会不触发切换动画
                direction = AnimationDirection.Forward,
                animationType = SwitchAnimationType.Slide, // 动画类型
                modifier = Modifier.fillMaxSize()
            ) { question ->
                // 这里的 question 是 AnimatedContent 内部维护的状态快照
                if (question != null)  {
                    ReviewFlipCard(
                        question = question,
                        isFlipped = uiState.isFlipped,
                        onFlip = onFlip,
                        onSwipeSubmit = onSubmit
                    )
                }
            }
//            // 使用 currentIndex 作为 targetState，确保索引变化时触发切换动画
//            AnimatedContent(
//                targetState = uiState.currentIndex,
//                transitionSpec = {
//                    // 进场：从 0.8 倍大小放大到 1 倍
//                    (scaleIn(initialScale = 0.8f) + fadeIn(animationSpec = tween(400)))
//                        .togetherWith(scaleOut(targetScale = 1.2f) + fadeOut(animationSpec = tween(400)))
//                },
//                label = "DepthScale"
//            ) { targetIndex ->
//                val question = uiState.questions.getOrNull(targetIndex)
//                question?.let {
//                    ReviewFlipCard(
//                        question = it,
//                        isFlipped = uiState.isFlipped,
//                        onFlip = onFlip,
//                        onSwipeSubmit = onSubmit
//                    )
//                }
//            }
        }
    }
}

@Composable
private fun ProgressHeader(
    completedCount: Int,
    totalCount: Int,
    progress: Float
) {
    // 使用动画过度，即使进度因为重排发生微调，视觉上也会很丝滑
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "ProgressAnimation"
    )

    Column(modifier = Modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "当前进度",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // 显示具体的数字：已真正移出复习队列的个数 / 总数
            Text(
                text = "$completedCount / $totalCount",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { animatedProgress }, // 使用动画后的值
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ReviewFlipCard(
    question: QuestionEntity,
    isFlipped: Boolean,
    onFlip: (Boolean) -> Unit,
    onSwipeSubmit: (ReviewQuality) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp), // 略微减小垂直 padding 让卡片更大
        contentAlignment = Alignment.Center
    ) {
        FlipCard2(
            isFlipped = isFlipped,
            onFlip = onFlip,
            modifier = Modifier
                .fillMaxSize(),
//                .aspectRatio(0.85f), // 稍微调长一点比例
            frontContent = {
                CardContent(
                    question = question,
                    title = "题目(点击或翻转卡片查看答案)",
                    content = "### ${question.title}",
                    color = MaterialTheme.colorScheme.primary
                )
                // 2. 顶层：悬浮标签 (仅当 interval == 0 时显示)
                if (question.interval == 0) {
                    SuggestionChip(
                        onClick = { /* 可以在这里处理点击，比如显示解释弹窗 */ },
                        label = {
                            Text(
                                "重学中",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            labelColor = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        ),
                        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            // --- 核心 Modifier：对齐到父 Box 的右上角 ---
                            .align(Alignment.TopEnd)
                            // --- 调整偏移量：让 Chip 刚好切在卡片边缘，或稍微往里一点 ---
                            // 如果你想让它“贴在”边缘，可以使用 padding 或 offset
//                            .padding(top = 8.dp, end = 8.dp) // 不需要缩进了
                        // 或者使用 .offset(x = (-8).dp, y = 8.dp) 进行精确微调
                    )
                }
            },
            backContent = {
                CardContent(
                    question = question,
                    title = "参考解答",
                    content = question.contentMd, // 假设存在 answerMd 字段
                    color = MaterialTheme.colorScheme.primary
                )
            }
        )
    }
}

@Composable
private fun CardContent(question: QuestionEntity, title: String, content: String, color: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            thickness = 0.5.dp
        )
        // Markdown 渲染区
        MarkdownRenderer(
            markdown = content,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FeedbackActions(
    onSelectQuality: (ReviewQuality) -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val actions = listOf(
            Triple("忘了", ReviewQuality.FORGOT, Icons.Default.Close),
            Triple("模糊", ReviewQuality.VAGUE, Icons.Default.Info),
            Triple("掌握", ReviewQuality.MASTERED, Icons.Default.Check)
        )

        actions.forEach { (label, quality, icon) ->
            Button(
                onClick = { onSelectQuality(quality) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(icon, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(label)
            }
        }
    }
}

@Composable
private fun ReviewCompleteScreen(
    completedCount: Int,
    totalCount: Int,
    isRestarting: Boolean, // 仅传入需要的状态
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.CheckCircle, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("复习任务已完成", style = MaterialTheme.typography.headlineMedium)
        Text("本次共复习 $completedCount/$totalCount 条记忆", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth(0.6f),
            enabled = !isRestarting // 防止重复点击
        ) {
            if (isRestarting) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text("再来一次")
            }
        }
        TextButton(onClick = onBack) { Text("返回主页") }
    }
}

@Composable
private fun EmptyReviewState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.DateRange, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(16.dp))
        Text("轻松一下", style = MaterialTheme.typography.headlineSmall)
        Text("当前没有待复习的内容", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}