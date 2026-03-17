package me.ganto.markdown.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.ganto.markdown.data.local.GitHubConfig
import me.ganto.markdown.data.model.GitHubCommit
import me.ganto.markdown.data.model.GitHubContent
import me.ganto.markdown.data.model.GitHubLinks
import me.ganto.markdown.data.remote.GitHubService
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

class GitHubRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val contentType = "application/json".toMediaType()

    // 缓存树结构，避免频繁请求
    private var cachedTree: List<String>? = null
    private var cachedConfig: GitHubConfig? = null

    private fun createService(token: String?): GitHubService {
        val client = OkHttpClient.Builder().apply {
            addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("User-Agent", "MarkdownReader-App")
                    .apply {
                        if (!token.isNullOrBlank()) {
                            // GitHub 推荐对于 PAT (特别是细粒度 Token) 使用 Bearer 方式
                            addHeader("Authorization", "Bearer $token")
                        }
                    }
                    .build()
                chain.proceed(request)
            }
        }.build()

        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(GitHubService::class.java)
    }

    suspend fun getMarkdownFiles(config: GitHubConfig, path: String = ""): List<GitHubContent> = withContext(Dispatchers.IO) {
        val service = createService(config.token)
        
        // 如果配置变化或缓存为空，拉取完整的递归树
        if (cachedConfig != config || cachedTree == null) {
            try {
                val branch = if (config.branch.isBlank()) "HEAD" else config.branch
                val treeResponse = service.getTree(config.owner, config.repo, branch, recursive = 1)
                cachedTree = treeResponse.tree.map { it.path }
                cachedConfig = config
            } catch (e: Exception) {
                // 如果递归树拉取失败，回退到普通 contents API
                val branch = if (config.branch.isBlank()) null else config.branch
                return@withContext service.getContents(config.owner, config.repo, path, branch)
                    .filter { it.type == "dir" || it.name.endsWith(".md", ignoreCase = true) }
            }
        }

        val allPaths = cachedTree ?: emptyList()
        val branch = if (config.branch.isBlank()) null else config.branch
        
        // 获取当前目录的直接子节点
        val contents = service.getContents(config.owner, config.repo, path, branch)
        
        // 过滤逻辑：
        // 1. 文件必须是 .md
        // 2. 目录必须在整个仓库中包含至少一个 .md 文件
        contents.filter { item ->
            if (item.type == "file") {
                item.name.endsWith(".md", ignoreCase = true)
            } else if (item.type == "dir") {
                // 检查该目录下是否有任何 .md 文件（递归检查）
                val dirPath = if (path.isEmpty()) item.name else "$path/${item.name}"
                allPaths.any { it.startsWith("$dirPath/") && it.endsWith(".md", ignoreCase = true) }
            } else {
                false
            }
        }
    }

    suspend fun getFileContent(config: GitHubConfig, path: String): String = withContext(Dispatchers.IO) {
        val service = createService(config.token)
        val branch = if (config.branch.isBlank()) null else config.branch
        val response = service.getFileContent(config.owner, config.repo, path, branch)
        response.downloadUrl?.let { url ->
            // 对于私有仓库，下载 URL 可能也需要验证头
            val client = OkHttpClient.Builder().apply {
                if (!config.token.isNullOrBlank()) {
                    addInterceptor { chain ->
                        val request = chain.request().newBuilder()
                            .addHeader("Authorization", "Bearer ${config.token}")
                            .addHeader("User-Agent", "MarkdownReader-App")
                            .build()
                        chain.proceed(request)
                    }
                }
            }.build()
            
            val request = okhttp3.Request.Builder().url(url).build()
            client.newCall(request).execute().use { res ->
                res.body?.string() ?: ""
            }
        } ?: ""
    }

    suspend fun getCommits(config: GitHubConfig, page: Int = 1): List<GitHubCommit> = withContext(Dispatchers.IO) {
        val service = createService(config.token)
        val branch = if (config.branch.isBlank()) null else config.branch
        service.getCommits(config.owner, config.repo, branch, page = page)
    }

    suspend fun getCommitDetail(config: GitHubConfig, sha: String): GitHubCommit = withContext(Dispatchers.IO) {
        val service = createService(config.token)
        service.getCommitDetail(config.owner, config.repo, sha)
    }
}
