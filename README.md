# StudyApp

一个基于 Kotlin 和 Jetpack Compose 构建的 Android 学习应用。

## 技术栈

- **语言**: Kotlin 2.0.21
- **UI 框架**: Jetpack Compose
- **架构**: MVVM + Clean Architecture
- **依赖注入**: Hilt 2.55
- **数据库**: Room 2.8.4
- **网络**: Retrofit 2.11.0 + OkHttp 4.12.0
- **异步处理**: Kotlin Coroutines 1.9.0
- **序列化**: kotlinx.serialization 1.7.3
- **导航**: Navigation Compose 2.7.7
- **Markdown 解析**: Flexmark 0.64.8

## 项目结构

```
app/src/main/java/com/zure/studyapp/
├── base/                      # 基类
│   ├── BaseViewModel.kt
│   └── UiState.kt
├── data/                      # 数据层
│   ├── mappers/              # 数据映射器
│   ├── models/               # 数据模型
│   ├── network/              # 网络模块
│   ├── repositories/         # 仓库实现
│   └── sources/              # 本地数据源 (Room)
├── domain/                    # 领域层
│   ├── entities/             # 领域实体
│   ├── repositories/         # 仓库接口
│   └── usecases/             # 用例
├── navigation/                # 导航配置
├── ui/                        # UI 层
│   ├── components/           # UI 组件
│   └── theme/                # 主题样式
├── utils/                     # 工具类
├── MainActivity.kt
└── StudyAppApplication.kt
```

## 功能特性

- 题目学习与管理
- 卡片翻转学习模式
- 复习进度跟踪
- 学习统计分析
- 题目导入/导出
- 数据备份与恢复
- Markdown 支持

## 构建要求

- Android Studio Hedgehog 或更高版本
- JDK 17
- Android SDK 24+ (最低版本)
- Android SDK 35 (编译版本)

## 测试

运行单元测试:
```bash
./gradlew test
```

运行仪器测试:
```bash
./gradlew connectedAndroidTest
```

## 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE.md](LICENSE.md) 文件了解详情。

## 项目信息

- **包名**: com.zure.studyapp
- **版本**: 1.0
- **最低 SDK**: 24
- **目标 SDK**: 35
