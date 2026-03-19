package com.zure.studyapp.ui.components.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.vladsch.flexmark.ast.*
import com.vladsch.flexmark.ext.gfm.strikethrough.Strikethrough
import com.vladsch.flexmark.util.ast.Node

/**
 * 主 Markdown 渲染组件
 */
@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier
) {
    // 假设 MarkdownParser 是你定义的解析器类
    val parsedTree = remember(markdown) {
        MarkdownParser.parse(markdown)
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
//        contentPadding = PaddingValues(6.dp)
    ) {
        // 递归解析所有节点
        parseNodes(parsedTree.children)
    }
}

/**
 * 递归处理 Markdown 节点并映射到 LazyList 条目
 */
fun LazyListScope.parseNodes(nodes: Iterable<Node>) {
    nodes.forEach { node ->
        when (node) {
            is Heading -> headingItem(node)
            is Paragraph -> paragraphItem(node)
            is FencedCodeBlock -> codeBlockItem(node)
            is BulletList -> bulletListItem(node)
            is OrderedList -> orderedListItem(node)
            is BlockQuote -> blockquoteItem(node)
            is ThematicBreak -> item { Spacer(modifier = Modifier.height(16.dp)) }
            else -> {
                if (node.hasChildren()) {
                    parseNodes(node.children)
                }
            }
        }
    }
}

fun LazyListScope.headingItem(heading: Heading) {
    item {
        val textStyle = when (heading.level) {
            1 -> MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            2 -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
            3 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
            4 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
            5 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
            else -> MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
        }

        Text(
            text = extractTextFromNode(heading),
            style = textStyle,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )
    }
}

fun LazyListScope.paragraphItem(paragraph: Paragraph) {
    item {
        MarkdownText(node = paragraph)
    }
}

fun LazyListScope.codeBlockItem(codeBlock: FencedCodeBlock) {
    item {
        val codeContent = codeBlock.contentChars.toString().trim()
        val language = codeBlock.info.toString().trim()

        HorizontalScrollableCodeBlock(
            code = codeContent,
            language = language,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun LazyListScope.bulletListItem(bulletList: BulletList) {
    bulletList.children.forEach { listItem ->
        if (listItem is ListItem) {
            item {
                Row(modifier = Modifier.padding(start = 8.dp)) {
                    Text(text = "• ", style = MaterialTheme.typography.bodyLarge)
                    MarkdownText(node = listItem.firstChild ?: listItem)
                }
            }
        }
    }
}

fun LazyListScope.orderedListItem(orderedList: OrderedList) {
    var index = orderedList.startNumber
    orderedList.children.forEach { listItem ->
        if (listItem is ListItem) {
            val currentIndex = index
            item {
                Row(modifier = Modifier.padding(start = 8.dp)) {
                    Text(text = "$currentIndex. ", style = MaterialTheme.typography.bodyLarge)
                    MarkdownText(node = listItem.firstChild ?: listItem)
                }
            }
            index++
        }
    }
}

fun LazyListScope.blockquoteItem(blockQuote: BlockQuote) {
    item {
        val color = MaterialTheme.colorScheme.primary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .border(width = 2.dp, color = color, shape = MaterialTheme.shapes.small)
                .padding(12.dp)
        ) {
            blockQuote.children.forEach { child ->
                if (child is Paragraph) {
                    MarkdownText(node = child, isItalic = true)
                }
            }
        }
    }
}

/**
 * 修复后的富文本显示组件
 * 移除了废弃的 ClickableText，改用标准的 Text + LinkAnnotation
 */
@Composable
fun MarkdownText(
    node: Node,
    isItalic: Boolean = false,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    // 构建带有链接点击逻辑的富文本
    val annotatedString = buildAnnotatedString {
        appendInlineContent(node, surfaceVariant, primaryColor) { url ->
            // 这里定义点击链接后的具体行为
            uriHandler.openUri(url)
        }
    }

    val baseStyle = MaterialTheme.typography.bodyLarge.copy(
        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal
    )

    // 新版本中，Text 组件会自动处理 AnnotatedString 中的 LinkAnnotation
    Text(
        text = annotatedString,
        style = baseStyle,
        modifier = modifier
    )
}

/**
 * 修复后的富文本构建函数
 * @param onUrlClick 传入点击回调，用于 LinkAnnotation.Url
 */
private fun AnnotatedString.Builder.appendInlineContent(
    node: Node?,
    codeBackground: Color,
    linkColor: Color,
    onUrlClick: (String) -> Unit
) {
    if (node == null) return

    when (node) {
        is Text -> append(node.chars.toString())

        is Emphasis -> {
            pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
            node.children.forEach { appendInlineContent(it, codeBackground, linkColor, onUrlClick) }
            pop()
        }

        is StrongEmphasis -> {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            node.children.forEach { appendInlineContent(it, codeBackground, linkColor, onUrlClick) }
            pop()
        }

        is Code -> {
            pushStyle(SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = codeBackground
            ))
            append(node.chars.toString())
            pop()
        }

        is Link -> {
            val urlString = node.url.toString()

            // 使用新版 LinkAnnotation.Url
            // 它会自动处理点击并在语义树中正确呈现
            pushLink(
                LinkAnnotation.Url(
                    url = urlString,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    ),
                    linkInteractionListener = { annotation ->
                        val url = (annotation as LinkAnnotation.Url).url
                        onUrlClick(url)
                    }
                )
            )
            node.children.forEach { appendInlineContent(it, codeBackground, linkColor, onUrlClick) }
            pop()
        }

        is Strikethrough -> {
            pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            node.children.forEach { appendInlineContent(it, codeBackground, linkColor, onUrlClick) }
            pop()
        }

        else -> {
            node.children.forEach { appendInlineContent(it, codeBackground, linkColor, onUrlClick) }
        }
    }
}

@Composable
private fun HorizontalScrollableCodeBlock(
    code: String,
    language: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (language.isNotEmpty()) {
            Text(
                text = language,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(Color.Black)
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                ),
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

private fun extractTextFromNode(node: Node): String {
    val text = StringBuilder()
    fun traverse(currentNode: Node) {
        if (currentNode is Text) {
            text.append(currentNode.chars.toString())
        }
        currentNode.children.forEach { traverse(it) }
    }
    traverse(node)
    return text.toString()
}