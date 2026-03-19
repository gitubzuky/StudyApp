package com.zure.studyapp.ui.components.markdown

import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension
// 修复：删除了错误的 StrikethroughSubscriptRenderer 导入
import com.vladsch.flexmark.ext.tables.TablesExtension
import com.vladsch.flexmark.parser.Parser
import com.vladsch.flexmark.util.ast.Node
import com.vladsch.flexmark.util.data.MutableDataSet

/**
 * Markdown 解析器单例
 * 负责将 Markdown 文本转换为 flexmark 的抽象语法树 (AST)
 */
object MarkdownParser {
    // 配置解析器选项，启用表格和删除线扩展
    private val options = MutableDataSet().apply {
        set(Parser.EXTENSIONS, listOf(
            TablesExtension.create(),
            StrikethroughExtension.create()
        ))
    }

    private val parser = Parser.builder(options).build()

    /**
     * 将 Markdown 字符串解析为 Node 树
     * @param markdown 原始文本
     * @return AST 根节点
     */
    fun parse(markdown: String): Node {
        return parser.parse(markdown)
    }
}