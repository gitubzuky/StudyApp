package com.zure.studyapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zure.studyapp.ui.components.markdown.MarkdownRenderer

/**
 * 基础复习卡片组件
 * * 这是一个受控组件，翻转状态由外部 [isFlipped] 参数控制。
 * 适用于在列表或翻页器中统一管理多张卡片状态的场景。
 *
 * @param question 问题文本（支持 Markdown 格式）
 * @param answer 答案解析文本（支持 Markdown 格式）
 * @param isFlipped 当前是否处于翻转（背面）状态
 * @param onFlip 翻转状态改变时的回调函数
 * @param modifier 外部修饰符，用于设置边距、高度等
 */
@Composable
fun ReviewCard(
    question: String,
    answer: String,
    isFlipped: Boolean,
    onFlip: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    FlipCard(
        isFlipped = isFlipped,
        onFlip = onFlip,
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp),
        elevation = 8.dp,
        // --- 正面槽位 ---
        frontContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "问题",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                // 渲染 Markdown 格式的问题内容
                MarkdownRenderer(
                    markdown = question,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp)
                )

                Text(
                    text = "点击查看解析",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        // --- 背面槽位 ---
        backContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "解析",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                MarkdownRenderer(
                    markdown = answer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp)
                )
            }
        }
    )
}

/**
 * 带有内置状态管理的复习卡片
 * * 这是一个自管理状态的组件，内部处理点击翻转逻辑。
 * 适合简单的单张卡片展示场景。
 */
@Composable
fun ReviewCardWithAnswer(
    question: String,
    answer: String,
    modifier: Modifier = Modifier
) {
    // 内部持久化翻转状态
    var isFlipped by remember { mutableStateOf(false) }

    FlipCard(
        isFlipped = isFlipped,
        onFlip = { isFlipped = it },
        modifier = modifier
            .fillMaxWidth()
            .height(350.dp),
        elevation = 8.dp,
        // --- 定义正面 UI ---
        frontContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "💡 问题",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                MarkdownRenderer(
                    markdown = question,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Text(
                    text = "👆 点击翻转查看解析",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        // --- 定义背面 UI ---
        backContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "✅ 解析",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                MarkdownRenderer(
                    markdown = answer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp)
                )

                Text(
                    text = "👆 点击返回问题",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    )
}

/**
 * 代码题目卡片示例
 * * 展示如何将文字描述与代码块结合，生成一张完整的复习卡片。
 */
@Composable
fun CodeQuestionCard(
    question: String,
    codeExample: String,
    answer: String,
    modifier: Modifier = Modifier
) {
    // 拼接 Markdown 字符串，将代码包装在 ``` 块中
    val fullQuestion = buildString {
        appendLine(question)
        appendLine()
        appendLine("示例代码：")
        appendLine("```kotlin")
        appendLine(codeExample)
        appendLine("```")
    }

    ReviewCardWithAnswer(
        question = fullQuestion,
        answer = answer,
        modifier = modifier
    )
}