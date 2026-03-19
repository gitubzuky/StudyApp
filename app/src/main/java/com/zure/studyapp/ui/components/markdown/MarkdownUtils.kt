package com.zure.studyapp.ui.components.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Markdown 渲染工具类
 * 提供常用的 Markdown 格式化功能
 */
object MarkdownUtils {
    
    /**
     * 将代码块包装在 Markdown 代码块语法中
     */
    fun formatCodeBlock(code: String, language: String = ""): String {
        return buildString {
            append("```")
            if (language.isNotEmpty()) {
                append(language)
            }
            appendLine()
            append(code)
            appendLine()
            append("```")
        }
    }
    
    /**
     * 将文本格式化为 Markdown 标题
     */
    fun formatHeading(text: String, level: Int = 1): String {
        val hashes = "#".repeat(level.coerceIn(1, 6))
        return "$hashes $text"
    }
    
    /**
     * 将文本格式化为 Markdown 粗体
     */
    fun formatBold(text: String): String {
        return "**$text**"
    }
    
    /**
     * 将文本格式化为 Markdown 斜体
     */
    fun formatItalic(text: String): String {
        return "*$text*"
    }
    
    /**
     * 将文本格式化为 Markdown 行内代码
     */
    fun formatInlineCode(code: String): String {
        return "`$code`"
    }
    
    /**
     * 将文本格式化为 Markdown 引用块
     */
    fun formatBlockquote(text: String): String {
        return text.split("\n").joinToString("\n") { "> $it" }
    }
    
    /**
     * 将文本格式化为 Markdown 无序列表
     */
    fun formatBulletList(items: List<String>): String {
        return items.joinToString("\n") { "- $it" }
    }
    
    /**
     * 将文本格式化为 Markdown 有序列表
     */
    fun formatOrderedList(items: List<String>): String {
        return items.mapIndexed { index, item -> "${index + 1}. $item" }.joinToString("\n")
    }
    
    /**
     * 创建 Markdown 链接
     */
    fun formatLink(text: String, url: String): String {
        return "[$text]($url)"
    }
    
    /**
     * 格式化面试题（包含题目和答案）
     */
    fun formatQuestion(title: String, answer: String): String {
        return buildString {
            appendLine(formatHeading(title, 2))
            appendLine()
            appendLine(formatHeading("答案", 3))
            appendLine(answer)
        }
    }
}

/**
 * 代码块展示组件（独立使用）
 */
@Composable
fun CodeBlockDisplay(
    code: String,
    language: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFF1E1E1E),
                shape = MaterialTheme.shapes.small
            )
            .padding(12.dp)
    ) {
        if (language.isNotEmpty()) {
            Text(
                text = language,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        Text(
            text = code,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = Color.White
            ),
            modifier = Modifier
        )
    }
}

/**
 * 简单的 Markdown 预览组件（用于快速预览）
 */
@Composable
fun MarkdownPreview(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val parsedTree = rememberParsedMarkdownTree(markdown)
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        MarkdownRenderer(
            markdown = markdown,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
