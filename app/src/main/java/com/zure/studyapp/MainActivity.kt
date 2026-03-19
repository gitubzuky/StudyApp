package com.zure.studyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.navigationsuite.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zure.studyapp.navigation.AppDestinations
import com.zure.studyapp.navigation.StudyAppNavHost
import com.zure.studyapp.ui.theme.StudyAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyAppTheme {
                // 使用 Surface 确保背景色正确
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    StudyAppApp()
                }
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun StudyAppApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // 定义底部/侧边导航项列表，方便维护
    val navItems = listOf(
        AppDestinations.Library,
        AppDestinations.Review,
        AppDestinations.Profile
    )

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            navItems.forEach { screen ->
                item(
                    icon = { Icon(screen.icon, contentDescription = screen.label) },
                    label = { Text(screen.label) },
                    selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                    onClick = {
                        navController.navigate(screen.route) {
                            // 弹出到根目的地，避免堆栈无限堆积
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            // 避免在同一目的地重复点击产生多个实例
                            launchSingleTop = true
                            // 恢复之前的状态
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) {
        // 导航主体内容
        StudyAppNavHost(
            navController = navController,
            modifier = Modifier.fillMaxSize()
        )
    }
}