# ReviewScreen 使用指南

## 功能概述

ReviewScreen 是一个基于间隔重复算法的复习界面，使用 FlipCard 展示题目和答案，支持手势操作和反馈评分。

## 主要功能

### 1. 进度显示 ✅

顶部线性进度条显示：
- **今日已完成 / 总任务量**
- 百分比显示
- 动态进度条动画

```
┌─────────────────────────────┐
│  今日已完成：2/5    40%    │
│  ████░░░░░░░░░░░░░░░░░░   │
└─────────────────────────────┘
```

### 2. 核心交互 ✅

**FlipCard 翻转卡片**：
- **正面**：显示题目标题和内容（Markdown 渲染）
- **背面**：显示答案（Markdown 渲染）
- **点击翻转**：支持 3D 翻转动画
- **自定义动画时长**：400ms 流畅过渡

### 3. 反馈按钮 ✅

卡片翻转后底部显示三个反馈按钮：

| 按钮 | 颜色 | 评分 | 说明 |
|------|------|------|------|
| **忘了** | 红色 | 0 | 完全忘记，需要重新学习 |
| **模糊** | 黄色 | 3 | 记忆模糊，需要加强复习 |
| **掌握** | 绿色 | 5 | 完全掌握，延长复习间隔 |

### 4. 手势扩展 ✅

支持左右滑动快捷操作：
- **左划** (< -100px)：代表"忘了" (评分 0)
- **右划** (> 100px)：代表"掌握" (评分 5)
- **拖动距离检测**：需要超过 100px 才触发

## 使用示例

### 基本使用

```kotlin
@Composable
fun StudyAppNavGraph() {
    NavHost(navController, startDestination = "library") {
        composable("review") {
            ReviewScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
```

### 复习流程

1. **进入复习页面**
   - 自动加载今日需要复习的题目
   - 显示进度条和第一道题目

2. **查看题目**
   - 题目正面显示问题和描述
   - 点击卡片或"点击翻转"提示

3. **查看答案**
   - 卡片翻转到背面
   - 显示详细答案（Markdown 格式）
   - 底部显示反馈按钮

4. **提交反馈**
   - 点击反馈按钮（忘了/模糊/掌握）
   - 或使用手势（左划/右划）
   - 自动计算下次复习时间
   - 进入下一道题目

5. **完成复习**
   - 所有题目完成后显示完成界面
   - 可选择重新开始或返回

## 技术实现

### 架构组件

```
ReviewScreen (UI 层)
    ↓
ReviewViewModel (状态管理)
    ↓
UpdateReviewStatusUseCase (业务逻辑)
    ↓
QuestionRepository (数据层)
    ↓
Room Database (本地数据库)
```

### 状态管理

[`ReviewUiState`](file:///d:/work/study/app_project/StudyApp/app/src/main/java/com/zure/studyapp/ui/screens/review/ReviewViewModel.kt#L17-L26) 包含：

```kotlin
data class ReviewUiState(
    val questions: List<QuestionEntity> = emptyList(),  // 题目列表
    val currentIndex: Int = 0,                           // 当前索引
    val completedCount: Int = 0,                         // 已完成数量
    val totalCount: Int = 0,                             // 总数量
    val isFlipped: Boolean = false,                      // 是否翻转
    val isLoading: Boolean = false,                      // 加载中
    val error: String? = null,                           // 错误信息
    val isComplete: Boolean = false                      // 是否完成
)
```

### 间隔重复算法

使用 **SuperMemo 2** 算法计算下次复习时间：

```kotlin
// 在 UpdateReviewStatusUseCase 中
easinessFactor = easinessFactor + (0.1f - (5 - quality) * (0.08f + (5 - quality) * 0.02f))
easinessFactor = easinessFactor.coerceAtLeast(1.3f)

if (quality >= 2) {
    if (interval == 0) {
        interval = 1
        nextReviewDate = System.currentTimeMillis() + DAYS_IN_MILLIS
    } else if (interval == 1) {
        interval = 6
        nextReviewDate = System.currentTimeMillis() + 6 * DAYS_IN_MILLIS
    } else {
        interval = (interval * easinessFactor).toInt()
        nextReviewDate = System.currentTimeMillis() + interval * DAYS_IN_MILLIS
    }
} else {
    interval = 1
    nextReviewDate = System.currentTimeMillis() + DAYS_IN_MILLIS
}
```

### 手势检测

```kotlin
var offsetX by remember { mutableStateOf(0f) }

Box(
    modifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDrag = { change, dragAmount ->
                offsetX += dragAmount.x
            },
            onDragEnd = {
                if (offsetX > 100) {
                    // 右划：掌握
                    onSubmitReview(ReviewQuality.MASTERED)
                } else if (offsetX < -100) {
                    // 左划：忘了
                    onSubmitReview(ReviewQuality.FORGOT)
                }
                offsetX = 0f
            }
        )
    }
)
```

## UI 组件说明

### ProgressHeader

进度条组件，显示：
- 已完成/总数 文本
- 百分比
- 线性进度条

### ReviewFlipCard

包装 FlipCard，添加：
- 手势检测
- 题目和答案渲染
- Markdown 支持

### FeedbackButtons

三个反馈按钮：
- 忘了（红色）
- 模糊（黄色）
- 掌握（绿色）

### ReviewCompleteScreen

复习完成界面：
- 完成图标
- 统计信息
- 重新开始/返回按钮

## 质量评分映射

```kotlin
enum class ReviewQuality {
    FORGOT,     // 忘了 - 评分 0
    VAGUE,      // 模糊 - 评分 3
    MASTERED    // 掌握 - 评分 5
}
```

## 复习效果

根据用户反馈，系统会自动调整：

1. **忘了 (评分 0)**
   - 间隔重置为 1 天
   - 易度系数降低

2. **模糊 (评分 3)**
   - 间隔适度增加
   - 易度系数微调

3. **掌握 (评分 5)**
   - 间隔大幅增加（按易度系数倍数）
   - 易度系数提高

## 注意事项

1. **题目加载**: 实际项目中应从 Repository 获取今日需要复习的题目
2. **网络同步**: 可考虑添加云端同步功能
3. **复习统计**: 可添加复习历史记录和统计分析
4. **提醒功能**: 可添加每日复习提醒
5. **离线支持**: 已实现完全离线复习

## 文件结构

```
app/src/main/java/com/zure/studyapp/ui/screens/review/
├── ReviewScreen.kt          # UI 层
├── ReviewViewModel.kt       # ViewModel 层
└── README.md               # 使用文档（本文件）
```

## 扩展建议

1. **复习统计**: 显示复习曲线和记忆保持率
2. **错题本**: 自动收集"忘了"的题目
3. **自定义算法**: 允许用户调整复习间隔
4. **批量操作**: 支持批量标记已掌握题目
5. **导出功能**: 导出复习记录和统计报告
