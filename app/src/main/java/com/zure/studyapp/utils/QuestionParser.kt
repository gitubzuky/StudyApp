package com.zure.studyapp.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class RawQuestion(
    val title: String,
    val categoryName: String,
    val content: String
)

object QuestionParser {
    private const val START_TAG = "[QUESTION_START]"
    private const val END_TAG = "[QUESTION_END]"
    private const val TITLE_TAG = "@title:"
    private const val CATEGORY_TAG = "@category:"
    private const val CONTENT_TAG = "@content:"

    suspend fun parseUri(
        context: Context,
        uri: Uri,
        onProgress: (Int) -> Unit
    ): List<RawQuestion> = withContext(Dispatchers.IO) {
        val questions = mutableListOf<RawQuestion>()
        val contentString = context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input)).readText()
        } ?: return@withContext emptyList()

        // 按照开始标签拆分块
        val blocks = contentString.split(START_TAG).drop(1) // 丢弃第一个前缀
        val total = blocks.size

        blocks.forEachIndexed { index, block ->
            val cleanBlock = block.substringBefore(END_TAG)
            val lines = cleanBlock.lines()

            var title = ""
            var category = ""
            val contentBuilder = StringBuilder()
            var isReadingContent = false

            lines.forEach { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith(TITLE_TAG) -> title = trimmed.removePrefix(TITLE_TAG).trim()
                    trimmed.startsWith(CATEGORY_TAG) -> category = trimmed.removePrefix(CATEGORY_TAG).trim()
                    trimmed.startsWith(CONTENT_TAG) -> isReadingContent = true
                    isReadingContent -> contentBuilder.appendLine(line)
                }
            }

            if (title.isNotBlank() && category.isNotBlank()) {
                questions.add(RawQuestion(title, category, contentBuilder.toString().trim()))
            }
            onProgress(((index + 1) * 100 / total))
        }
        questions
    }
}