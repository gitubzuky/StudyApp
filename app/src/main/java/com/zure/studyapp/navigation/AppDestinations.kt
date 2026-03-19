package com.zure.studyapp.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppDestinations(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    object Home : AppDestinations("home", "首页", Icons.Default.Home)
    object Library : AppDestinations("library", "题库", Icons.Default.Menu)
    object Review : AppDestinations("review", "复习", Icons.Default.DateRange)
    // 修改前：object Editor : AppDestinations("editor/{questionId}?", ...)
    // 修改后：
    object Editor : AppDestinations("editor?questionId={questionId}", "编辑", Icons.Default.Edit) {
        fun createRoute(questionId: Int? = null) = if (questionId != null) "editor?questionId=$questionId" else "editor"
    }
    object Profile : AppDestinations("profile", "个人中心", Icons.Default.Person)
    
    object QuestionDetail : AppDestinations("question/{questionId}", "题目详情", icon = Icons.Default.Create) {
        fun createRoute(questionId: Int) = "question/$questionId"
    }
}
