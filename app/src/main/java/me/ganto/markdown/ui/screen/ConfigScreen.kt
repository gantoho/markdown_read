package me.ganto.markdown.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.ganto.markdown.ui.viewmodel.GitHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    viewModel: GitHubViewModel,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val config by viewModel.config.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    var owner by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }

    // Initialize with current config
    LaunchedEffect(config) {
        config?.let {
            owner = it.owner
            repo = it.repo
            branch = it.branch
            token = it.token
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GitHub 配置") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = bottomPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = owner,
                onValueChange = { owner = it },
                label = { Text("Owner (用户名/组织)") },
                placeholder = { Text("例如: xiuton") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            OutlinedTextField(
                value = repo,
                onValueChange = { repo = it },
                label = { Text("Repository (仓库名)") },
                placeholder = { Text("例如: xiuton") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = branch,
                onValueChange = { branch = it },
                label = { Text("Branch (分支, 留空使用默认分支)") },
                placeholder = { Text("例如: master") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Access Token (可选)") },
                placeholder = { Text("用于访问私有仓库或提高 API 限额") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = { 
                    viewModel.saveConfig(owner, repo, branch, token)
                    scope.launch {
                        snackbarHostState.showSnackbar("配置已保存")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("保存并刷新")
            }
            
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "如何获取 Access Token?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "1. 登录 GitHub 网页版\n" +
                        "2. Settings -> Developer settings\n" +
                        "3. Personal access tokens -> Fine-grained tokens\n" +
                        "4. 点击 Generate new token\n" +
                        "5. 仓库选择(Repository access): 必须包含该私有仓库\n" +
                        "6. 权限(Permissions)设置: Contents 设置为 Read-only\n" +
                        "7. 生成后复制粘贴到上方输入框",
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/settings/tokens?type=beta"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("去 GitHub 生成 Token")
                    }
                }
            }
        }
    }
}
