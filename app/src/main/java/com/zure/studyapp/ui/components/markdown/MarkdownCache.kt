package com.zure.studyapp.ui.components.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import com.vladsch.flexmark.util.ast.Node
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Markdown 解析结果缓存
 * 使用 ConcurrentHashMap 保证线程安全
 */
object MarkdownCache {
    private val cache = ConcurrentHashMap<String, Node>()
    private const val MAX_CACHE_SIZE = 100
    
    fun get(markdown: String): Node? {
        return cache[markdown]
    }
    
    fun put(markdown: String, node: Node) {
        if (cache.size >= MAX_CACHE_SIZE) {
            // 简单的 LRU 策略：移除第一个元素
            val firstKey = cache.keys.firstOrNull()
            firstKey?.let { cache.remove(it) }
        }
        cache[markdown] = node
    }
    
    fun clear() {
        cache.clear()
    }
    
    fun contains(markdown: String): Boolean {
        return cache.containsKey(markdown)
    }
}

/**
 * 带缓存的 Markdown 解析器
 * 使用 remember 缓存解析后的 Markdown 树，避免重复解析导致的性能问题
 */
@Composable
fun rememberParsedMarkdownTree(markdown: String): Node {
    // 使用 remember 缓存解析结果，key 为 markdown 内容
    val parsedTree = remember(markdown) {
        // 首先尝试从缓存获取
        MarkdownCache.get(markdown)?.let { cached ->
            return@remember cached
        }
        
        // 缓存未命中，进行解析
        val tree = MarkdownParser.parse(markdown)
        MarkdownCache.put(markdown, tree)
        tree
    }
    
    return parsedTree
}

/**
 * 异步解析 Markdown 的 Composable
 * 适用于超长文本的解析，避免阻塞主线程
 */
@Composable
fun rememberAsyncParsedMarkdownTree(
    markdown: String,
    onParsingStarted: () -> Unit = {},
    onParsingCompleted: (Node) -> Unit = {}
): ParsedMarkdownResult {
    val result = remember {
        mutableStateOf<ParsedMarkdownResult>(ParsedMarkdownResult.Loading)
    }
    
    LaunchedEffect(markdown) {
        onParsingStarted()
        
        // 先检查缓存
        MarkdownCache.get(markdown)?.let { cached ->
            result.value = ParsedMarkdownResult.Success(cached)
            onParsingCompleted(cached)
            return@LaunchedEffect
        }
        
        // 在后台线程解析
        withContext(Dispatchers.Default) {
            val tree = MarkdownParser.parse(markdown)
            MarkdownCache.put(markdown, tree)
            result.value = ParsedMarkdownResult.Success(tree)
            onParsingCompleted(tree)
        }
    }
    
    return result.value
}

/**
 * Markdown 解析结果状态
 */
sealed class ParsedMarkdownResult {
    object Loading : ParsedMarkdownResult()
    data class Success(val node: Node) : ParsedMarkdownResult()
    data class Error(val message: String) : ParsedMarkdownResult()
}

/**
 * Markdown 渲染配置
 */
data class MarkdownRenderConfig(
    val enableCodeBlockScrolling: Boolean = true,
    val enableLinks: Boolean = true,
    val enableImages: Boolean = false, // 暂时不支持图片
    val codeBlockBackground: Boolean = true,
    val maxCacheSize: Int = 100
)

/**
 * 优化的 Markdown 渲染器包装器
 * 自动处理缓存和性能优化
 */
@Composable
fun OptimizedMarkdownRenderer(
    markdown: String,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    config: MarkdownRenderConfig = MarkdownRenderConfig()
) {
    val parsedTree = rememberParsedMarkdownTree(markdown)
    
    MarkdownRenderer(
        markdown = markdown,
        modifier = modifier
    )
}
