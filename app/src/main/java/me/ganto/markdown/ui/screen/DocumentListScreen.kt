package me.ganto.markdown.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.ganto.markdown.data.model.GitHubContent
import me.ganto.markdown.ui.viewmodel.GitHubUiState
import me.ganto.markdown.ui.viewmodel.GitHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentListScreen(
    viewModel: GitHubViewModel,
    onFileClick: (GitHubContent) -> Unit,
    onPathChange: (String) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val uiState by viewModel.uiState.collectAsState()
    val config by viewModel.config.collectAsState()
    
    var currentPath by remember { mutableStateOf("") }

    // 处理系统返回键：如果当前在子目录，返回上一级
    BackHandler(enabled = currentPath.isNotEmpty()) {
        val parentPath = if (currentPath.contains("/")) {
            currentPath.substringBeforeLast("/")
        } else {
            ""
        }
        currentPath = parentPath
        config?.let { viewModel.loadFiles(it, currentPath) }
        onPathChange(currentPath)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(if (currentPath.isEmpty()) "文档列表" else currentPath.substringAfterLast("/"))
                        if (currentPath.isNotEmpty()) {
                            Text(
                                text = currentPath,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (currentPath.isNotEmpty()) {
                        IconButton(onClick = {
                            val parentPath = if (currentPath.contains("/")) {
                                currentPath.substringBeforeLast("/")
                            } else {
                                ""
                            }
                            currentPath = parentPath
                            config?.let { viewModel.loadFiles(it, currentPath) }
                            onPathChange(currentPath)
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回到: ${if (currentPath.contains("/")) currentPath.substringBeforeLast("/") else "根目录"}")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { config?.let { viewModel.loadFiles(it, currentPath) } }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = bottomPadding)
        ) {
            when (uiState) {
                is GitHubUiState.Loading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("正在加载...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is GitHubUiState.Success -> {
                    val files = (uiState as GitHubUiState.Success).files
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        // 快捷返回上一级
                        if (currentPath.isNotEmpty()) {
                            val parentPath = if (currentPath.contains("/")) {
                                currentPath.substringBeforeLast("/")
                            } else {
                                ""
                            }
                            item {
                                ListItem(
                                    headlineContent = { 
                                        Text(
                                            "返回到: ${if (parentPath.isEmpty()) "根目录" else parentPath}",
                                            color = MaterialTheme.colorScheme.primary
                                        ) 
                                    },
                                    leadingContent = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        currentPath = parentPath
                                        config?.let { viewModel.loadFiles(it, currentPath) }
                                        onPathChange(currentPath)
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                        
                        if (files.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(bottom = 100.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("当前目录下没有 Markdown 文档", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "请检查仓库配置或路径是否正确",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(files) { file ->
                                ListItem(
                                    headlineContent = { Text(file.name) },
                                    supportingContent = { 
                                        if (file.type == "file") {
                                            Text("${(file.size / 1024.0).format(2)} KB")
                                        }
                                    },
                                    leadingContent = {
                                        Icon(
                                            if (file.type == "dir") Icons.Filled.Folder else Icons.Filled.Description,
                                            contentDescription = null,
                                            tint = if (file.type == "dir") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        if (file.type == "dir") {
                                            currentPath = file.path
                                            config?.let { viewModel.loadFiles(it, currentPath) }
                                            onPathChange(currentPath)
                                        } else {
                                            onFileClick(file)
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
                is GitHubUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "加载失败",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = (uiState as GitHubUiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                        Button(onClick = { config?.let { viewModel.loadFiles(it, currentPath) } }) {
                            Text("重试")
                        }
                    }
                }
                is GitHubUiState.ConfigMissing -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("配置缺失", style = MaterialTheme.typography.titleMedium)
                        Text("请先在配置页面设置 GitHub 仓库信息", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun Double.format(digits: Int) = "%.${digits}f".format(this)
