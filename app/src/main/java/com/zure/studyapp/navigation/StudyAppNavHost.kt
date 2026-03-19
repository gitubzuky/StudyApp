package com.zure.studyapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zure.studyapp.ui.screens.editor.EditorScreen
import com.zure.studyapp.ui.screens.editor.EditorViewModel
import com.zure.studyapp.ui.screens.library.LibraryScreen
import com.zure.studyapp.ui.screens.review.ReviewScreen
import com.zure.studyapp.ui.screens.profile.ProfileScreen // 导入个人中心
import com.zure.studyapp.ui.screens.question.QuestionDetailScreen

@Composable
fun StudyAppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = AppDestinations.Library.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // 1. 题库
        composable(route = AppDestinations.Library.route) {
            LibraryScreen(
                onQuestionClick = { id -> navController.navigate(AppDestinations.QuestionDetail.createRoute(id)) },
                onAddQuestion = { navController.navigate(AppDestinations.Editor.createRoute()) }
            )
        }

        // 2. 详情
        composable(
            route = AppDestinations.QuestionDetail.route,
            arguments = listOf(navArgument("questionId") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("questionId") ?: return@composable
            QuestionDetailScreen(
                questionId = id,
                onNavigateBack = { navController.popBackStack() },
                onEditClick = { questionId -> navController.navigate(AppDestinations.Editor.createRoute(questionId)) }
            )
        }

        // 3. 编辑（支持带参数和不带参数两种模式）
        composable(
            route = AppDestinations.Editor.route,
            arguments = listOf(navArgument("questionId") {
                type = NavType.IntType;
                defaultValue = -1 // 【修改点】去掉 nullable = true，因为 Long 类型不支持可空
            })
        ) { backStackEntry ->
            // 这里拿到的 questionId 如果没传，就会是默认值 -1
            val questionId = backStackEntry.arguments?.getInt("questionId") ?: -1
            EditorScreen(
                questionId = questionId,
                onNavigateBack = { navController.popBackStack() },
                onSaveSuccess = { navController.popBackStack() }
            )
        }

        // 4. 复习
        composable(route = AppDestinations.Review.route) {
            ReviewScreen(onNavigateBack = { navController.popBackStack() })
        }

        // 【修复点】注册个人中心路由
        composable(route = AppDestinations.Profile.route) {
            ProfileScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}