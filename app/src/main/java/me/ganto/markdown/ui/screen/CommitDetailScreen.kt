package me.ganto.markdown.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ganto.markdown.data.model.GitHubCommit
import me.ganto.markdown.data.model.GitHubFileChange
import me.ganto.markdown.ui.viewmodel.GitHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitDetailScreen(
    viewModel: GitHubViewModel,
    sha: String,
    onBack: () -> Unit
) {
    var commitDetail by remember { mutableStateOf<GitHubCommit?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(sha) {
        isLoading = true
        commitDetail = viewModel.getCommitDetail(sha)
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("提交详情: ${sha.take(7)}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                commitDetail?.let { detail ->
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            CommitHeader(detail)
                        }
                        detail.files?.let { files ->
                            items(files) { file ->
                                FileDiffView(file)
                            }
                        }
                    }
                } ?: Text("无法加载提交详情", modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
fun CommitHeader(commit: GitHubCommit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                commit.commit.message,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "作者: ${commit.commit.author.name}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "时间: ${commit.commit.author.date.replace("T", " ").replace("Z", "")}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun FileDiffView(file: GitHubFileChange) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = file.filename,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            tonalElevation = 2.dp,
            color = Color(0xFF1E1E1E) // VS Code-like dark background
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                file.patch?.split("\n")?.forEach { line ->
                    DiffLine(line)
                } ?: Text("二进制文件或无内容变化", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun DiffLine(line: String) {
    val backgroundColor = when {
        line.startsWith("+") -> Color(0xFF2D472F) // Addition green
        line.startsWith("-") -> Color(0xFF4B2527) // Deletion red
        line.startsWith("@@") -> Color(0xFF264F78) // Range blue
        else -> Color.Transparent
    }
    
    val textColor = when {
        line.startsWith("+") -> Color(0xFFB4E1B4)
        line.startsWith("-") -> Color(0xFFE1B4B4)
        line.startsWith("@@") -> Color(0xFF85C1E9)
        else -> Color.LightGray
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = backgroundColor
    ) {
        Text(
            text = line,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
