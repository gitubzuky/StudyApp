package com.zure.studyapp.ui.screens.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
// 修复点 1: 导入 AutoMirrored 图标以消除警告
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
// 修复点 2: 导入新的 LocalClipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zure.studyapp.R
import com.zure.studyapp.base.UiState
import com.zure.studyapp.data.models.Category

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    questionId: Int? = null,
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboard.current

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(questionId) {
        questionId?.let {
            viewModel.setQuestionId(it)
            viewModel.loadQuestion(it)
        }
    }

    LaunchedEffect(uiState.saveState) {
        when (val state = uiState.saveState) {
            is UiState.Success -> {
                onSaveSuccess()
                viewModel.resetState()
            }
            is UiState.Error -> {
                // 保存失败时弹出 Snackbar
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    // 监听并显示 ViewModel 抛出的错误消息
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearErrorMessage() // 显示后清除错误，防止重复弹出
        }
    }

    // --- 新增：添加分类对话框 ---
    if (uiState.showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onDismissCategoryDialog() },
            title = { Text("新建分类") },
            text = {
                OutlinedTextField(
                    value = uiState.newCategoryName,
                    onValueChange = { viewModel.onNewCategoryNameChange(it) },
                    placeholder = { Text("例如：算法、Android...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.saveNewCategory() }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDismissCategoryDialog() }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        // 新增：配置 SnackbarHost 否则无法弹出提示
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (questionId != null) "编辑题目" else "添加题目") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.saveQuestion()
                        },
                        // 正在处理时禁用点击
                        enabled = !uiState.isProcessing
                    ) {
                        if (uiState.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("保存", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        //  Icon(Icons.Default.Check, contentDescription = "保存")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TitleInputField(
                title = uiState.title,
                onTitleChange = viewModel::updateTitle,
                modifier = Modifier.fillMaxWidth()
            )

            CategorySelector(
                categories = uiState.categories,
                selectedCategoryId = uiState.selectedCategoryId,
                onCategorySelected = viewModel::updateSelectedCategory,
                onAddCategoryClick = { viewModel.onAddCategoryClick() }, // 新增回调
                modifier = Modifier.fillMaxWidth()
            )

            SymbolToolbar(
                onSymbolClick = viewModel::insertSymbol,
                modifier = Modifier.fillMaxWidth()
            )

            MarkdownInputField(
                content = uiState.content,
                onContentChange = viewModel::updateContent,
                modifier = Modifier.weight(1f)
            )

            LaunchedEffect(Unit) {
                val clipEntry = clipboard.getClipEntry()
                val clipboardText = clipEntry?.clipData?.getItemAt(0)?.text?.toString() ?: ""
                if (clipboardText.isNotEmpty()) {
                    viewModel.updateClipboardText(clipboardText)
                }
            }
        }
    }
}

@Composable
private fun TitleInputField(
    title: String,
    onTitleChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text("请输入题目标题") },
        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
        maxLines = 2,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    )
}

@Composable
private fun CategorySelector(
    categories: List<Category>,
    selectedCategoryId: Int,
    onCategorySelected: (Int) -> Unit,
    onAddCategoryClick: () -> Unit, // 新增：点击添加的回调
    modifier: Modifier = Modifier,
) {

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!categories.isEmpty()) {
            categories.forEach { category ->
                val isSelected = category.id == selectedCategoryId

                AssistChip(
                    onClick = { onCategorySelected(category.id) },
                    label = { Text(category.name) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    border = if (isSelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    }
                )
            }
        }
        // 1. 新增：添加分类按钮
        InputChip(
            selected = false,
            onClick = onAddCategoryClick,
            label = { Text("新增分类") },
            leadingIcon = { Icon(painter = painterResource(id = R.drawable.add_24dp), contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = InputChipDefaults.inputChipColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            )
        )
    }
}

@Composable
private fun SymbolToolbar(
    onSymbolClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SymbolButton("#", "标题") { onSymbolClick("#") }
            SymbolButton("*", "斜体") { onSymbolClick("*") }
            SymbolButton("**", "粗体") { onSymbolClick("**") }
            SymbolButton("```", "代码") { onSymbolClick("```") }
            SymbolButton("-", "列表") { onSymbolClick("-") }
            SymbolButton("1.", "序号") { onSymbolClick("1.") }
            SymbolButton("> ", "引用") { onSymbolClick("> ") }
            SymbolButton("[]", "链接") { onSymbolClick("[]()") }
        }
    }
}

@Composable
private fun SymbolButton(
    symbol: String,
    description: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = description,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun MarkdownInputField(
    content: String,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = content,
        onValueChange = onContentChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        placeholder = {
            Column {
                Text("请输入题目内容（支持 Markdown）")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "提示：粘贴首行以 Q: 或 # 开头将自动提取标题",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        textStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
        minLines = 10,
        maxLines = Int.MAX_VALUE,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Default
        ),
        shape = RoundedCornerShape(12.dp)
    )
}