package me.ganto.markdown.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ganto.markdown.data.model.GitHubCommit
import me.ganto.markdown.ui.viewmodel.CommitsUiState
import me.ganto.markdown.ui.viewmodel.GitHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitListScreen(
    viewModel: GitHubViewModel,
    onCommitClick: (GitHubCommit) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val commitsState by viewModel.commitsState.collectAsState()
    val config by viewModel.config.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("更新日志") },
                actions = {
                    IconButton(onClick = { config?.let { viewModel.loadCommits(it) } }) {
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
            when (commitsState) {
                is CommitsUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is CommitsUiState.Success -> {
                    val state = commitsState as CommitsUiState.Success
                    val commits = state.commits
                    if (commits.isEmpty()) {
                        Text("没有提交记录", modifier = Modifier.align(Alignment.Center))
                    } else {
                        if (state.hasMore) {
                        LaunchedEffect(commits.size) {
                            viewModel.loadMoreCommits()
                        }
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(commits) { commit ->
                            CommitItem(commit = commit, onClick = { onCommitClick(commit) })
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        
                        if (state.hasMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    } else {
                                        TextButton(
                                            onClick = { viewModel.loadMoreCommits() }
                                        ) {
                                            Text("加载更多")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                is CommitsUiState.Error -> {
                    Text(
                        text = "加载失败: ${(commitsState as CommitsUiState.Error).message}",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun CommitItem(commit: GitHubCommit, onClick: () -> Unit) {
    ListItem(
        headlineContent = { 
            Text(
                commit.commit.message, 
                maxLines = 1, 
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium
            ) 
        },
        supportingContent = {
            Column {
                Text(
                    "${commit.commit.author.name} 提交于 ${commit.commit.author.date.substringBefore("T")}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "SHA: ${commit.sha.take(7)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        leadingContent = {
            Icon(Icons.Filled.History, contentDescription = null)
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
