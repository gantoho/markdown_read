package me.ganto.markdown.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import dev.jeziellago.compose.markdowntext.MarkdownText
import me.ganto.markdown.data.local.GitHubConfig
import me.ganto.markdown.ui.viewmodel.GitHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    viewModel: GitHubViewModel,
    onBack: () -> Unit
) {
    var content by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val config by viewModel.config.collectAsState()
    val filePath by viewModel.selectedFilePath.collectAsState()

    LaunchedEffect(filePath, config) {
        val currentPath = filePath ?: return@LaunchedEffect
        isLoading = true
        val rawContent = viewModel.getFileContent(currentPath)
        
        // 预处理 Markdown 内容，将相对路径图片转换为 GitHub Raw URL
        content = if (config != null && rawContent.isNotEmpty()) {
            transformImageUrls(rawContent, config!!, currentPath)
        } else {
            rawContent
        }
        
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(filePath?.substringAfterLast("/") ?: "") },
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
                content?.let {
                    MarkdownText(
                        markdown = it,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodyMedium,
                        fontResource = null, // Using default font
                        maxLines = Int.MAX_VALUE
                    )
                }
            }
        }
    }
}

/**
 * 将 Markdown 中的相对路径图片链接转换为 GitHub Raw 绝对地址
 */
private fun transformImageUrls(markdown: String, config: GitHubConfig, currentFilePath: String): String {
    val branch = config.branch.ifBlank { "HEAD" }
    val baseUrl = "https://raw.githubusercontent.com/${config.owner}/${config.repo}/$branch"
    val parentDir = currentFilePath.substringBeforeLast("/", "")

    // 匹配 Markdown 图片语法: ![alt](url)
    val markdownImageRegex = Regex("""(!\[.*?\]\()([^)]+)(\))""")
    // 匹配 HTML 图片语法: <img ... src="url" ...>
    val htmlImageRegex = Regex("""(<img\s+[^>]*src=["'])([^"']*)(["'][^>]*>)""")

    fun resolveUrl(url: String): String {
        // 如果是绝对路径或已经是网络地址，不处理
        if (url.startsWith("http") || url.startsWith("/") || url.startsWith("data:")) {
            return url
        }

        // 处理相对路径
        var finalPath = if (parentDir.isEmpty()) url else "$parentDir/$url"
        
        // 处理 ../ 和 ./
        val parts = finalPath.split("/")
        val resolvedParts = mutableListOf<String>()
        for (part in parts) {
            when (part) {
                "." -> continue
                ".." -> if (resolvedParts.isNotEmpty()) resolvedParts.removeAt(resolvedParts.size - 1)
                else -> if (part.isNotEmpty()) resolvedParts.add(part)
            }
        }
        
        return "$baseUrl/${resolvedParts.joinToString("/")}"
    }

    var result = markdownImageRegex.replace(markdown) { match ->
        val prefix = match.groupValues[1]
        val url = match.groupValues[2]
        val suffix = match.groupValues[3]
        prefix + resolveUrl(url) + suffix
    }

    result = htmlImageRegex.replace(result) { match ->
        val prefix = match.groupValues[1]
        val url = match.groupValues[2]
        val suffix = match.groupValues[3]
        prefix + resolveUrl(url) + suffix
    }

    return result
}
