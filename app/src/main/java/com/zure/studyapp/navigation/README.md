# Navigation 系统使用指南

## 概述

StudyApp 使用 Jetpack Compose Navigation 进行页面导航，采用 Hilt 依赖注入和参数传递功能。

## 文件结构

```
app/src/main/java/com/zure/studyapp/
├── navigation/
│   ├── AppDestinations.kt     # 导航目的地密封类
│   └── StudyAppNavHost.kt     # 导航主机组件
├── ui/
│   └── screens/
│       ├── library/
│       │   ├── LibraryScreen.kt
│       │   └── LibraryViewModel.kt
│       ├── editor/
│       │   ├── EditorScreen.kt
│       │   └── EditorViewModel.kt
│       ├── review/
│       │   ├── ReviewScreen.kt
│       │   └── ReviewViewModel.kt
│       └── question/
│           └── QuestionDetailScreen.kt
└── MainActivity.kt           # 主活动，集成导航
```

## 导航目的地

### AppDestinations 密封类

使用密封类定义所有导航目的地：

```kotlin
sealed class AppDestinations(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    object Home : AppDestinations("home", "首页", Icons.Default.Home)
    object Library : AppDestinations("library", "题库", Icons.Default.MenuBook)
    object Review : AppDestinations("review", "复习", Icons.Default.Review)
    object Editor : AppDestinations("editor", "编辑", Icons.Default.Edit)
    object Profile : AppDestinations("profile", "个人中心", Icons.Default.Person)
    
    // 带参数的路由
    object QuestionDetail : AppDestinations("question/{questionId}", "题目详情") {
        fun createRoute(questionId: Int) = "question/$questionId"
    }
}
```

## 导航主机

### StudyAppNavHost

`StudyAppNavHost.kt` 定义了所有导航路径：

```kotlin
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
        // 题库页面
        composable(route = AppDestinations.Library.route) {
            val viewModel: LibraryViewModel = hiltViewModel()
            LibraryScreen(
                onQuestionClick = { questionId ->
                    navController.navigate(AppDestinations.QuestionDetail.createRoute(questionId))
                },
                onAddQuestion = {
                    navController.navigate(AppDestinations.Editor.route)
                },
                viewModel = viewModel
            )
        }
        
        // 题目详情页（带参数）
        composable(
            route = "question/{questionId}",
            arguments = listOf(
                navArgument("questionId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val questionId = backStackEntry.arguments?.getInt("questionId") ?: return@composable
            
            QuestionDetailScreen(
                questionId = questionId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onEditClick = {
                    navController.navigate(AppDestinations.Editor.route)
                }
            )
        }
        
        // 编辑页面
        composable(route = AppDestinations.Editor.route) {
            val viewModel: EditorViewModel = hiltViewModel()
            EditorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }
        
        // 复习页面
        composable(route = AppDestinations.Review.route) {
            val viewModel: ReviewViewModel = hiltViewModel()
            ReviewScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }
    }
}
```

## Hilt 导航集成

### ViewModel 注入

在每个导航目的地中使用 `hiltViewModel()` 注入 ViewModel：

```kotlin
// 在 LibraryScreen 中
composable(route = AppDestinations.Library.route) {
    val viewModel: LibraryViewModel = hiltViewModel()
    LibraryScreen(viewModel = viewModel)
}

// 在 EditorScreen 中
composable(route = AppDestinations.Editor.route) {
    val viewModel: EditorViewModel = hiltViewModel()
    EditorScreen(viewModel = viewModel)
}
```

## 参数传递

### 从题库列表跳转到详情页

1. **定义带参数的路由**:

```kotlin
object QuestionDetail : AppDestinations("question/{questionId}", "题目详情") {
    fun createRoute(questionId: Int) = "question/$questionId"
}
```

2. **在 NavHost 中定义参数**:

```kotlin
composable(
    route = "question/{questionId}",
    arguments = listOf(
        navArgument("questionId") {
            type = NavType.IntType
        }
    )
) { backStackEntry ->
    val questionId = backStackEntry.arguments?.getInt("questionId") ?: return@composable
    
    QuestionDetailScreen(
        questionId = questionId,
        onNavigateBack = {
            navController.popBackStack()
        }
    )
}
```

3. **在题库列表中跳转**:

```kotlin
LibraryScreen(
    onQuestionClick = { questionId ->
        // 传递 questionId 参数
        navController.navigate(AppDestinations.QuestionDetail.createRoute(questionId))
    }
)
```

## MainActivity 集成

### 底部导航栏

`MainActivity.kt` 集成了底部导航栏和导航主机：

```kotlin
@Composable
fun StudyAppApp() {
    val navController = rememberNavController()
    
    var currentDestination by remember { mutableStateOf<AppDestinations>(AppDestinations.Library) }
    
    // 监听导航事件，更新当前目的地
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            when (destination.route) {
                AppDestinations.Library.route -> currentDestination = AppDestinations.Library
                AppDestinations.Review.route -> currentDestination = AppDestinations.Review
                AppDestinations.Profile.route -> currentDestination = AppDestinations.Profile
                else -> {}
            }
        }
        
        navController.addOnDestinationChangedListener(listener)
        
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }
    
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            NavigationSuiteItem(
                icon = { Icon(AppDestinations.Library.icon, contentDescription = AppDestinations.Library.label) },
                label = { Text(AppDestinations.Library.label) },
                selected = currentDestination == AppDestinations.Library,
                onClick = {
                    currentDestination = AppDestinations.Library
                    navController.navigate(AppDestinations.Library.route) {
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
            // ... 其他导航项
        }
    ) {
        StudyAppNavHost(
            navController = navController,
            modifier = Modifier.padding(it)
        )
    }
}
```

## 路由定义

### 基本路由

| 路由 | 页面 | 说明 |
|------|------|------|
| `/library` | 题库页面 | 显示所有题目列表 |
| `/review` | 复习页面 | 间隔重复复习功能 |
| `/editor` | 编辑页面 | 添加/编辑题目 |
| `/profile` | 个人中心 | 用户设置和统计 |

### 参数路由

| 路由 | 参数 | 说明 |
|------|------|------|
| `/question/{questionId}` | `questionId: Int` | 题目详情页面 |

## 导航操作

### 前进导航

```kotlin
// 简单导航
navController.navigate(AppDestinations.Editor.route)

// 带参数导航
navController.navigate(AppDestinations.QuestionDetail.createRoute(questionId))

// 防止重复导航
navController.navigate(AppDestinations.Library.route) {
    launchSingleTop = true
    restoreState = true
}
```

### 返回导航

```kotlin
// 返回上一页
navController.popBackStack()

// 返回到指定页面
navController.popBackStack(route = AppDestinations.Library.route, inclusive = false)
```

## ViewModel 作用域

每个导航目的地的 ViewModel 生命周期与导航图作用域关联：

- ViewModel 在导航到对应页面时创建
- 在离开页面时，如果该页面不再存在于返回栈中，则 ViewModel 会被清除
- 使用 `launchSingleTop = true` 可以确保 ViewModel 在返回时被保留

## 最佳实践

1. **使用密封类**: 定义所有导航目的地，避免字符串硬编码
2. **参数验证**: 在接收参数时进行空值检查
3. **Hilt 集成**: 使用 `hiltViewModel()` 进行依赖注入
4. **生命周期管理**: 理解 ViewModel 与导航生命周期的关系
5. **路由命名**: 使用有意义的路由名称
6. **参数类型**: 明确指定参数类型（String, Int, Bool 等）

## 扩展建议

1. **深层链接**: 添加对深层链接的支持
2. **动画过渡**: 自定义页面切换动画
3. **导航图分离**: 将复杂的导航图拆分为多个子图
4. **权限检查**: 在导航前进行权限验证
5. **状态保存**: 确保导航状态在配置更改时得到保存
