package com.zure.studyapp.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel // 确保此导入正确
import com.zure.studyapp.base.UiState
import com.zure.studyapp.data.models.Category
import com.zure.studyapp.domain.entities.QuestionEntity
import com.zure.studyapp.ui.components.markdown.rememberParsedMarkdownTree
import com.vladsch.flexmark.util.ast.Node

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onQuestionClick: (Int) -> Unit,
    onAddQuestion: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel() // 使用 Hilt 注入 ViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val questionsState by viewModel.questionsState.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var questionToDelete by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            LibraryTopAppBar(
                searchQuery = uiState.searchQuery,
                onSearchQueryChange = { viewModel.updateSearchQuery(it) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddQuestion,
                icon = {
                    Icon(Icons.Filled.Add, contentDescription = "添加题目")
                },
                text = {
                    Text("添加题目")
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = questionsState) {
                is UiState.Loading -> {
                    LoadingState()
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyState()
                    } else {
                        LibraryContent(
                            questions = state.data,
                            categories = uiState.categories,
                            selectedCategory = uiState.selectedCategory,
                            onCategorySelect = { viewModel.selectCategory(it) },
                            onQuestionClick = onQuestionClick,
                            onQuestionLongClick = { questionId ->
                                questionToDelete = questionId
                                showDeleteDialog = true
                            }
                        )
                    }
                }
                is UiState.Error -> {
                    ErrorState(message = state.message)
                }
                is UiState.Idle -> {
                    EmptyState()
                }
            }
        }
    }

    // 删除确认对话框
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("确认删除") },
            text = { Text("确定要删除这道题目吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        questionToDelete?.let { viewModel.deleteQuestion(it) }
                        showDeleteDialog = false
                    }
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTopAppBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    TopAppBar(
        title = {
            Text("题库")
        },
        actions = {
            // 搜索框修复：移除重复的 modifier 参数，合并到一个 modifier 中
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text("搜索题目...")
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "搜索")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "清除")
                        }
                    }
                },
                modifier = Modifier
                    .width(200.dp)
                    .padding(end = 8.dp)
                    .fillMaxWidth(0.6f), // 合并后的 modifier
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }
    )
}

@Composable
private fun LibraryContent(
    questions: List<QuestionEntity>,
    categories: List<Category>,
    selectedCategory: Category?,
    onCategorySelect: (Category?) -> Unit,
    onQuestionClick: (Int) -> Unit,
    onQuestionLongClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize()
    ) {
        // 左侧分类筛选
        CategoryFilter(
            categories = categories,
            selectedCategory = selectedCategory,
            onCategorySelect = onCategorySelect,
            modifier = Modifier.width(150.dp)
        )

        // 分隔线
        VerticalDivider(
            modifier = Modifier.fillMaxHeight()
        )

        // 右侧题目列表
        QuestionList(
            questions = questions,
            onQuestionClick = onQuestionClick,
            onQuestionLongClick = onQuestionLongClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CategoryFilter(
    categories: List<Category>,
    selectedCategory: Category?,
    onCategorySelect: (Category?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(8.dp)
    ) {
        Text(
            text = "分类筛选",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // 全部选项
        FilterChip(
            selected = selectedCategory == null,
            onClick = { onCategorySelect(null) },
            label = { Text("全部分类") },
            modifier = Modifier.padding(vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 分类列表
        categories.forEach { category ->
            FilterChip(
                selected = selectedCategory?.id == category.id,
                onClick = { onCategorySelect(category) },
                label = {
                    Text(
                        category.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun QuestionList(
    questions: List<QuestionEntity>,
    onQuestionClick: (Int) -> Unit,
    onQuestionLongClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = questions,
            key = { it.id }
        ) { question ->
            QuestionCard(
                question = question,
                onClick = { onQuestionClick(question.id) },
                onLongClick = { onQuestionLongClick(question.id) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuestionCard(
    question: QuestionEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    // 使用缓存的 Markdown 解析树，避免重复解析
    val parsedTree = rememberParsedMarkdownTree(question.contentMd)
    val previewText = remember(parsedTree) {
        extractTextFromNode(parsedTree).take(100) + if (question.contentMd.length > 100) "..." else ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            // 修复：使用 combinedClickable 处理长按，避免重复定义 clickable
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 标题
            Text(
                text = question.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 内容预览
            Text(
                text = previewText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 记忆等级标签
                MemoryLevelBadge(easinessFactor = question.easinessFactor)

                // 下次复习时间
                Text(
                    text = formatReviewDate(question.nextReviewDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MemoryLevelBadge(easinessFactor: Float) {
    val (backgroundColor, textColor, levelText) = getLevelInfo(easinessFactor)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = levelText,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "加载中...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "暂无题目",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "点击右下角按钮添加题目",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 修复：Icons.Filled.Error 并不存在于所有 Material 图标包中，改为 Warning
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = "加载失败",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 辅助函数保持不变...
private fun extractTextFromNode(node: Node): String {
    val text = StringBuilder()
    fun traverse(currentNode: Node) {
        if (currentNode is com.vladsch.flexmark.ast.Text) {
            text.append(currentNode.chars.toString())
        }
        currentNode.children.forEach { traverse(it) }
    }
    traverse(node)
    return text.toString().trim()
}

private fun formatReviewDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = timestamp - now
    return when {
        diff <= 0 -> "已到期"
        diff < 86400000 -> "今天"
        diff < 172800000 -> "明天"
        diff < 604800000 -> "${diff / 86400000} 天后"
        else -> "${diff / 604800000} 周后"
    }
}

private fun getLevelInfo(easinessFactor: Float): Triple<Color, Color, String> {
    return when {
        easinessFactor >= 2.5 -> Triple(Color(0xFF4CAF50), Color.White, "熟练")
        easinessFactor >= 2.0 -> Triple(Color(0xFF2196F3), Color.White, "熟悉")
        easinessFactor >= 1.5 -> Triple(Color(0xFFFF9800), Color.White, "了解")
        else -> Triple(Color(0xFFF44336), Color.White, "生疏")
    }
}