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
    data class Success(val commits: List<GitHubCommit>) : CommitsUiState()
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

    init {
        viewModelScope.launch {
            configStore.configFlow.collect { config ->
                _config.value = config
                if (config.owner.isNotBlank() && config.repo.isNotBlank()) {
                    loadFiles(config)
                    loadCommits(config)
                } else {
                    _uiState.value = GitHubUiState.ConfigMissing
                    _commitsState.value = CommitsUiState.Error("Config missing")
                }
            }
        }
    }

    fun loadFiles(config: GitHubConfig, path: String = "") {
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

    fun loadCommits(config: GitHubConfig) {
        viewModelScope.launch {
            _commitsState.value = CommitsUiState.Loading
            try {
                val commits = repository.getCommits(config)
                _commitsState.value = CommitsUiState.Success(commits)
            } catch (e: Exception) {
                _commitsState.value = CommitsUiState.Error(e.message ?: "Unknown error")
            }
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
