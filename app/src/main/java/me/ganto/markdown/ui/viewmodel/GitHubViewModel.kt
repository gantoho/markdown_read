package me.ganto.markdown.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.ganto.markdown.data.GitHubRepository
import me.ganto.markdown.data.local.ConfigStore
import me.ganto.markdown.data.local.GitHubConfig
import me.ganto.markdown.data.model.GitHubCommit
import me.ganto.markdown.data.model.GitHubContent

sealed class GitHubUiState {
    object Loading : GitHubUiState()
    data class Success(val files: List<GitHubContent>) : GitHubUiState()
    data class Error(val message: String) : GitHubUiState()
    object ConfigMissing : GitHubUiState()
}

sealed class CommitsUiState {
    object Loading : CommitsUiState()
    data class Success(val commits: List<GitHubCommit>, val hasMore: Boolean = true, val isLoadingMore: Boolean = false) : CommitsUiState()
    data class Error(val message: String) : CommitsUiState()
}

class GitHubViewModel(application: Application) : AndroidViewModel(application) {
    private val configStore = ConfigStore(application)
    private val repository = GitHubRepository()

    private val _uiState = MutableStateFlow<GitHubUiState>(GitHubUiState.Loading)
    val uiState: StateFlow<GitHubUiState> = _uiState.asStateFlow()

    private val _commitsState = MutableStateFlow<CommitsUiState>(CommitsUiState.Loading)
    val commitsState: StateFlow<CommitsUiState> = _commitsState.asStateFlow()

    private val _config = MutableStateFlow<GitHubConfig?>(null)
    val config: StateFlow<GitHubConfig?> = _config.asStateFlow()

    private val _currentPath = MutableStateFlow("")
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    private val _selectedFilePath = MutableStateFlow<String?>(null)
    val selectedFilePath: StateFlow<String?> = _selectedFilePath.asStateFlow()

    private var currentCommitPage = 1
    private val allCommits = mutableListOf<GitHubCommit>()

    init {
        viewModelScope.launch {
            configStore.configFlow.collect { config ->
                _config.value = config
                if (config.owner.isNotBlank() && config.repo.isNotBlank()) {
                    // 重新加载时重置状态
                    currentCommitPage = 1
                    allCommits.clear()
                    loadFiles(config, _currentPath.value)
                    loadCommits(config)
                } else {
                    _uiState.value = GitHubUiState.ConfigMissing
                    _commitsState.value = CommitsUiState.Error("Config missing")
                }
            }
        }
    }

    fun setPath(path: String) {
        _currentPath.value = path
        config.value?.let { loadFiles(it, path) }
    }

    fun setSelectedFile(path: String?) {
        _selectedFilePath.value = path
    }

    fun navigateBack() {
        val path = _currentPath.value
        val parentPath = if (path.contains("/")) {
            path.substringBeforeLast("/")
        } else {
            ""
        }
        setPath(parentPath)
    }

    fun loadFiles(config: GitHubConfig, path: String) {
        viewModelScope.launch {
            _uiState.value = GitHubUiState.Loading
            try {
                val files = repository.getMarkdownFiles(config, path)
                _uiState.value = GitHubUiState.Success(files)
            } catch (e: Exception) {
                _uiState.value = GitHubUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun loadCommits(config: GitHubConfig, isLoadMore: Boolean = false) {
        viewModelScope.launch {
            if (isLoadMore) {
                val currentState = _commitsState.value
                if (currentState is CommitsUiState.Success) {
                    _commitsState.value = currentState.copy(isLoadingMore = true)
                }
                currentCommitPage++
            } else {
                _commitsState.value = CommitsUiState.Loading
                currentCommitPage = 1
                allCommits.clear()
            }

            try {
                val newCommits = repository.getCommits(config, page = currentCommitPage)
                allCommits.addAll(newCommits)
                _commitsState.value = CommitsUiState.Success(
                    commits = allCommits.toList(),
                    hasMore = newCommits.size >= 30,
                    isLoadingMore = false
                )
            } catch (e: Exception) {
                if (isLoadMore) {
                    val currentState = _commitsState.value
                    if (currentState is CommitsUiState.Success) {
                        _commitsState.value = currentState.copy(isLoadingMore = false)
                    }
                } else {
                    _commitsState.value = CommitsUiState.Error(e.message ?: "Unknown error")
                }
            }
        }
    }

    fun refreshCommits() {
        config.value?.let { loadCommits(it) }
    }

    fun loadMoreCommits() {
        val state = _commitsState.value
        if (state is CommitsUiState.Success && state.hasMore && !state.isLoadingMore) {
            config.value?.let { loadCommits(it, isLoadMore = true) }
        }
    }

    fun saveConfig(owner: String, repo: String, branch: String, token: String) {
        viewModelScope.launch {
            val newConfig = GitHubConfig(owner, repo, token, branch)
            configStore.saveConfig(newConfig)
        }
    }

    suspend fun getFileContent(path: String): String {
        val currentConfig = config.value ?: return "Config missing"
        return repository.getFileContent(currentConfig, path)
    }

    suspend fun getCommitDetail(sha: String): GitHubCommit? {
        val currentConfig = config.value ?: return null
        return try {
            repository.getCommitDetail(currentConfig, sha)
        } catch (e: Exception) {
            null
        }
    }
}
