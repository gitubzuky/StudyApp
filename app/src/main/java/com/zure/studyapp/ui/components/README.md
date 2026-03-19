# UI 组件使用指南

## Markdown 渲染组件

### 基础使用

```kotlin
@Composable
fun QuestionScreen(question: String) {
    MarkdownRenderer(
        markdown = question,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    )
}
```

### 代码块支持

Markdown 渲染器自动支持代码块的水平滑动：

````kotlin
val markdown = """
# 题目

请解释以下代码：

```kotlin
fun main() {
    val list = listOf(1, 2, 3, 4, 5)
    val result = list.filter { it % 2 == 0 }.map { it * 2 }
    println(result)
}
```
""".trimIndent()

MarkdownRenderer(markdown = markdown)
````

### 性能优化

使用 `rememberParsedMarkdownTree` 缓存解析结果：

```kotlin
@Composable
fun OptimizedQuestionCard(question: String) {
    val parsedTree = rememberParsedMarkdownTree(question)
    
    // 使用缓存的解析树进行渲染
    MarkdownRenderer(
        markdown = question,
        modifier = Modifier.fillMaxWidth()
    )
}
```

## FlipCard 翻转卡片

### 基础翻转卡片

```kotlin
@Composable
fun FlashCard() {
    var isFlipped by remember { mutableStateOf(false) }
    
    FlipCard(
        isFlipped = isFlipped,
        onFlip = { isFlipped = it },
        modifier = Modifier
            .size(300.dp),
        frontContent = {
            Text("问题内容")
        },
        backContent = {
            Text("答案内容")
        }
    )
}
```

### 复习卡片（带 Markdown 支持）

```kotlin
@Composable
fun ReviewQuestion(question: String, answer: String) {
    ReviewCardWithAnswer(
        question = question,
        answer = answer,
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
    )
}
```

### 自定义翻转动画

```kotlin
FlipCard(
    isFlipped = isFlipped,
    onFlip = { isFlipped = it },
    animationDuration = 800, // 自定义动画时长
    elevation = 8.dp,
    frontContent = { /* ... */ },
    backContent = { /* ... */ }
)
```

## 组合使用示例

### 面试题卡片

```kotlin
@Composable
fun InterviewQuestionCard(
    question: String,
    answer: String,
    codeExample: String
) {
    var isFlipped by remember { mutableStateOf(false) }
    
    val fullQuestion = buildString {
        appendLine(question)
        if (codeExample.isNotEmpty()) {
            appendLine()
            appendLine("示例代码：")
            appendLine(MarkdownUtils.formatCodeBlock(codeExample, "kotlin"))
        }
    }
    
    FlipCard(
        isFlipped = isFlipped,
        onFlip = { isFlipped = it },
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp),
        frontContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "问题",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                MarkdownRenderer(
                    markdown = fullQuestion,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        backContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "解析",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                MarkdownRenderer(
                    markdown = answer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    )
}
```

## 特性说明

### Markdown 支持

- ✅ 标题（H1-H6）
- ✅ 段落
- ✅ 粗体、斜体、删除线
- ✅ 代码块（带语法高亮指示）
- ✅ 行内代码
- ✅ 无序列表
- ✅ 有序列表
- ✅ 引用块
- ✅ 链接（可点击）
- ✅ 表格（基础支持）

### FlipCard 特性

- ✅ 3D 翻转动画
- ✅ 拖拽翻转支持
- ✅ 点击翻转支持
- ✅ 可自定义动画时长
- ✅ 可控制阴影效果
- ✅ 正面/背面独立内容

### 性能优化

1. **解析缓存**: 使用 `MarkdownCache` 缓存已解析的 Markdown 树
2. **Remember 优化**: 使用 `rememberParsedMarkdownTree` 避免重复解析
3. **懒加载**: Markdown 渲染器内部使用 `LazyColumn`
4. **异步解析**: 支持 `rememberAsyncParsedMarkdownTree` 用于长文本

## 注意事项

1. 代码块会自动支持水平滑动，防止长代码换行混乱
2. 图片暂时不支持显示，会显示为占位文本
3. 建议使用 `rememberParsedMarkdownTree` 来获得最佳性能
4. FlipCard 默认启用手势拖拽和点击翻转
