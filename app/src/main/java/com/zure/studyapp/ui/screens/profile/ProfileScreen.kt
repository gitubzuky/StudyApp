package com.zure.studyapp.ui.screens.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zure.studyapp.R
import com.zure.studyapp.utils.BackupConstants
import com.zure.studyapp.utils.BackupManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }


    // 1. 在 ProfileScreen 顶部定义 Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importFileData(it) }
    }

    // 【修复点】在 Composable 顶层使用 rememberLauncherForActivityResult 注册 Launcher
    // 备份 Launcher：创建文档
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupConstants.BACKUP_MIME_TYPE)
    ) { uri ->
        uri?.let {
            // 授予持久化权限，确保后续可以读写该文件
            val takeFlags = Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(it, takeFlags)
            viewModel.backupData(it)
        }
    }

    // 恢复 Launcher：打开文档
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            // 授予读取持久化权限
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(it, takeFlags)
            viewModel.restoreData(it)
        }
    }

    // 监听 UI 状态中的消息
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbarMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("个人中心") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(painter = painterResource(id = R.drawable.arrow_back_24dp), contentDescription = "返回")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { StatisticsCard(statistics = uiState.statistics) }
            item {
                SettingsList(
                    onBackupClick = { showBackupDialog = true },
                    onRestoreClick = { showRestoreDialog = true },
                    onImportClick = { showImportDialog = true },
                    onAboutClick = { /* 处理关于逻辑 */ }
                )
            }
        }
    }

    // 备份对话框
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("备份数据") },
            text = { Text("将备份当前的题库数据到本地。") },
            confirmButton = {
                TextButton(onClick = {
                    showBackupDialog = false
                    val fileName = BackupManager.getInstance(context).generateBackupFileName()
                    backupLauncher.launch(fileName) // 启动备份选择
                }) { Text("开始备份") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("取消") } }
        )
    }

    // 恢复对话框
    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("恢复数据") },
            text = { Text("注意：这将覆盖当前的所有数据。") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreDialog = false
                    // 启动文件选择，指定 MIME 类型
                    restoreLauncher.launch(arrayOf(BackupConstants.BACKUP_MIME_TYPE, "application/octet-stream"))
                }) { Text("选择文件") }
            },
            dismissButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("取消") } }
        )
    }

    // 2. 模板字符串
    val importTemplate = """
[QUESTION_START]
@title: Kotlin 协程是什么？
@category: Android面试
@content:
协程是一种轻量级的线程，由编程语言控制而非操作系统。
[QUESTION_END]
""".trimIndent()
    // 4. 批量导入对话框逻辑
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isImporting) showImportDialog = false },
            title = { Text("批量导入题目") },
            text = {
                Column {
                    Text("请上传符合以下格式的文件：", style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
                    ) {
                        Text(importTemplate, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
                    }
                    if (uiState.isImporting) {
                        LinearProgressIndicator(
                            progress = { uiState.importProgress / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                        Text("正在解析: ${uiState.importProgress}%", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isImporting,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("template", importTemplate))
                        // 提示已复制 (可选)
                        viewModel.showSnackbarMessage("复制成功")
                    }
                ) { Text("复制模板") }

                Button(
                    enabled = !uiState.isImporting,
                    onClick = { importLauncher.launch(arrayOf("text/plain", "text/markdown")) }
                ) { Text("选择文件") }
            }
        )
    }
}

// 辅助组件：StatisticsCard, StatItem, SettingsList, SettingsItem 保持原样即可
@Composable
private fun StatisticsCard(statistics: com.zure.studyapp.domain.entities.StudyStatistics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("学习统计", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(title = "总题目", value = "${statistics.totalCount}", modifier = Modifier.weight(1f))
                StatItem(title = "已掌握", value = "${statistics.masteredCount}", modifier = Modifier.weight(1f))
                StatItem(title = "今日任务", value = "${statistics.todayTaskCount}", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatItem(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(title, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SettingsList(onBackupClick: () -> Unit, onRestoreClick: () -> Unit, onImportClick:()->Unit, onAboutClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsItem(painter = painterResource(R.drawable.folder_24dp), title = "数据备份", subtitle = "导出当前数据", onClick = onBackupClick)
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp), thickness = 0.5.dp)
            SettingsItem(painter = painterResource(R.drawable.refresh_24dp), title = "数据恢复", subtitle = "从备份文件恢复", onClick = onRestoreClick)
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp), thickness = 0.5.dp)
            SettingsItem(painter = painterResource(R.drawable.add_24dp), title = "批量导入", subtitle = "批量导入习题", onClick = onImportClick)
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp), thickness = 0.5.dp)
            SettingsItem(painter = painterResource(R.drawable.info_24dp), title = "关于项目", subtitle = "查看项目信息", onClick = onAboutClick)
        }
    }
}

@Composable
private fun SettingsItem(painter: Painter, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable { onClick() },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        leadingContent = { Icon(painter, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)) }
    )
}

