# EditorScreen 使用指南

## 功能概述

EditorScreen 是一个用于添加和编辑面试题目的编辑器界面，支持 Markdown 格式输入。

## 主要功能

### 1. 输入体验
- **无边框标题输入框**: 顶部带有半透明背景的标题输入区域
- **多行文本框**: 支持 Markdown 格式的题目内容输入
- **智能分类选择**: 横向滚动的分类选择器

### 2. 快捷符号工具栏

在键盘上方提供了常用 Markdown 符号工具栏：

| 符号 | 说明 | 用途 |
|------|------|------|
| `#` | 标题 | 创建一级标题 |
| `*` | 斜体 | 创建斜体文本 |
| `**` | 粗体 | 创建粗体文本 |
| ` ``` ` | 代码块 | 创建代码块 |
| `-` | 列表 | 创建无序列表 |
| `1.` | 有序列表 | 创建有序列表 |
| `>` | 引用 | 创建引用块 |
| `[]()` | 链接 | 创建超链接 |

### 3. 自动处理功能

#### 粘贴自动提取标题

当粘贴文本时，如果首行符合以下格式，会自动提取为标题：

- **Q: 格式**: 
  ```
  Q: Kotlin 协程是什么？
  这里是内容...
  ```
  自动提取 "Kotlin 协程是什么？" 作为标题

- **Markdown 标题格式**:
  ```markdown
  # Kotlin 协程详解
  这里是内容...
  ```
  自动提取 "Kotlin 协程详解" 作为标题

### 4. 保存逻辑

点击保存按钮时：
1. 验证标题和内容不能为空
2. 调用 `SaveQuestionUseCase` 将数据写入 Room 数据库
3. 保存成功后自动返回并刷新列表
4. 保存失败显示错误提示

## 使用示例

### 基本使用

```kotlin
@Composable
fun MyApp() {
    EditorScreen(
        onNavigateBack = {
            // 返回上一级
            navController.popBackStack()
        },
        onSaveSuccess = {
            // 保存成功后的处理
            navController.popBackStack()
            // 可以显示 Snackbar 提示
        }
    )
}
```

### 添加题目示例

#### 示例 1：Kotlin 协程题目

**标题**: Kotlin 协程是什么？

**内容**:
```markdown
## Kotlin 协程

协程是一种轻量级的线程，允许以顺序的方式编写异步代码。

### 主要特点

1. **轻量级**: 可以在一个线程上运行多个协程
2. **非阻塞**: 不会阻塞主线程
3. **结构化并发**: 有明确的生命周期管理

### 使用示例

```kotlin
lifecycleScope.launch {
    val result = withContext(Dispatchers.IO) {
        repository.getData()
    }
    updateUI(result)
}
```

### 常见用法

- 网络请求
- 数据库操作
- 文件读写
```

#### 示例 2：粘贴自动提取

从其他地方复制以下内容：

```
Q: Jetpack Compose 的状态管理
Compose 使用声明式 UI 范式...
```

粘贴后会自动：
- 标题框填充："Jetpack Compose 的状态管理"
- 内容框填充："Compose 使用声明式 UI 范式..."

## 技术实现

### 架构组件

- **EditorViewModel**: 管理编辑器状态和业务逻辑
- **SaveQuestionUseCase**: 处理保存题目的领域逻辑
- **EditorUiState**: 封装 UI 状态数据

### 状态管理

```kotlin
data class EditorUiState(
    val title: String = "",              // 标题
    val content: String = "",            // Markdown 内容
    val categories: List<Category> = emptyList(),  // 分类列表
    val selectedCategoryId: Int = 1,     // 选中的分类 ID
    val saveState: UiState<Long> = UiState.Idle,  // 保存状态
    val isProcessing: Boolean = false,   // 是否正在处理
    val errorMessage: String? = null     // 错误信息
)
```

### 自动标题提取逻辑

```kotlin
private fun autoFillTitleFromText(text: String) {
    if (_uiState.value.title.isBlank()) {
        val firstLine = text.split("\n").firstOrNull()?.trim() ?: ""
        
        if (firstLine.startsWith("Q:")) {
            // 提取 Q: 后的内容
            val title = firstLine.substring(2).trim()
            updateTitle(title)
        } else if (firstLine.startsWith("#")) {
            // 提取 Markdown 标题
            val title = firstLine.replaceFirst("#+", "").trim()
            updateTitle(title)
        }
    }
}
```

## 注意事项

1. **标题验证**: 保存时会验证标题不能为空
2. **内容验证**: 内容不能为空（支持纯 Markdown）
3. **分类选择**: 默认为第一个分类，可点击切换
4. **自动保存**: 目前需要手动点击保存按钮
5. **粘贴检测**: 仅在进入页面时检测剪贴板内容

## 文件结构

```
app/src/main/java/com/zure/studyapp/ui/screens/editor/
├── EditorScreen.kt          # UI 层
├── EditorViewModel.kt       # ViewModel 层
└── README.md               # 使用文档（本文件）

app/src/main/java/com/zure/studyapp/domain/usecases/
└── SaveQuestionUseCase.kt   # 保存用例
```

## 依赖关系

```
EditorScreen
    ├── EditorViewModel
    │   ├── SaveQuestionUseCase
    │   │   └── QuestionDao
    │   └── BaseViewModel
    └── Compose UI Components
```

## 扩展建议

1. **草稿功能**: 支持自动保存草稿
2. **图片上传**: 支持在 Markdown 中插入图片
3. **预览功能**: 添加 Markdown 实时预览
4. **模板功能**: 提供题目模板快速插入
5. **语法高亮**: Markdown 语法高亮显示
